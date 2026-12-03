import CSQLite
import Foundation

public enum StudyStoreError: Error {
    case database(Int32)
    case unsupportedSchema(Int)
    case invalidAttempt
    case missingAttempt
    case unavailableItem
    case invalidAnswer
    case monitorIsActive
    case invalidSavedState
}

public final class StudyStore: @unchecked Sendable {
    private var database: OpaquePointer?
    private let lock = NSLock()

    public init(url: URL) throws {
        var connection: OpaquePointer?
        let result = sqlite3_open_v2(url.path, &connection, SQLITE_OPEN_READWRITE | SQLITE_OPEN_CREATE | SQLITE_OPEN_FULLMUTEX, nil)
        guard result == SQLITE_OK, let connection else {
            if let connection { sqlite3_close(connection) }
            throw StudyStoreError.database(result)
        }
        database = connection
        sqlite3_busy_timeout(database, 2_000)
        sqlite3_limit(database, SQLITE_LIMIT_LENGTH, 2_097_152)
        do {
            try migrate()
        } catch {
            sqlite3_close(database)
            database = nil
            throw error
        }
    }

    deinit {
        if let database { sqlite3_close(database) }
    }

    public func preferences() throws -> StudyPreferences {
        try synchronized { try setting("study", fallback: StudyPreferences()) }
    }

    public func select(language: Language, level: Level) throws {
        try transaction {
            var preferences = try setting("study", fallback: StudyPreferences())
            preferences.language = language
            preferences.levels[language] = level
            try setSetting("study", to: preferences)
        }
    }

    public func completedStages(language: Language, level: Level) throws -> Set<String> {
        try synchronized {
            let stages = try rows("SELECT stage FROM completion WHERE language = ? AND level = ?",
                                 [.text(language.rawValue), .text(level.rawValue)]) { row in
                try text(row, at: 0)
            }
            return Set(stages)
        }
    }

    public func pendingAttempt(language: Language, level: Level, stageID: String?) throws -> Attempt? {
        try synchronized { try pending(language: language, level: level, stageID: stageID) }
    }

    public func latestPendingAttempt() throws -> Attempt? {
        try synchronized {
            try rows("SELECT value FROM attempt WHERE finished = 0 ORDER BY rowid DESC LIMIT 1") {
                try decodeAttempt($0)
            }.first
        }
    }

    public func reviewProgress(language: Language, level: Level) throws -> [String: ReviewProgress] {
        try synchronized {
            let entries = try rows("SELECT item, value FROM review WHERE language = ? AND level = ?",
                                  [.text(language.rawValue), .text(level.rawValue)]) { row in
                (try text(row, at: 0), try decodeReview(row, at: 1))
            }
            return Dictionary(uniqueKeysWithValues: entries)
        }
    }

    public func createAttempt(_ attempt: Attempt) throws -> Attempt {
        guard validAttemptShape(attempt), attempt.responses.isEmpty,
              attempt.draft == nil, attempt.bonusMinutes == 0 else { throw StudyStoreError.invalidAttempt }
        return try transaction {
            if let existing = try storedAttempt(attempt.id) { return existing }
            if let existing = try pending(language: attempt.language, level: attempt.level, stageID: attempt.stageID) {
                return existing
            }
            try write("""
                INSERT INTO attempt(id, language, level, stage, finished, value) VALUES (?, ?, ?, ?, 0, ?)
                """, [.text(attempt.id.uuidString), .text(attempt.language.rawValue),
                      .text(attempt.level.rawValue), .text(attempt.stageID ?? ""),
                      .blob(try JSONEncoder().encode(attempt))])
            return attempt
        }
    }

    public func saveDraft(attemptID: UUID, itemID: String, answer: Answer?) throws -> Attempt {
        try transaction {
            guard var attempt = try storedAttempt(attemptID) else { throw StudyStoreError.missingAttempt }
            if attempt.responses.contains(where: { $0.itemID == itemID }) { return attempt }
            guard let item = attempt.currentItem, item.id == itemID else { throw StudyStoreError.unavailableItem }
            if case .text(let text)? = answer, text.utf8.count <= 4_096, text.allSatisfy(\.isWhitespace) {
                attempt.draft = nil
            } else if let answer {
                guard item.evaluate(answer) != nil else { throw StudyStoreError.invalidAnswer }
                attempt.draft = answer
            } else {
                attempt.draft = nil
            }
            try saveAttempt(attempt)
            return attempt
        }
    }

    public func answer(
        attemptID: UUID, itemID: String, answer: Answer, now: Date, calendar: Calendar = .current
    ) throws -> Attempt {
        try transaction {
            guard var attempt = try storedAttempt(attemptID) else { throw StudyStoreError.missingAttempt }
            if attempt.responses.contains(where: { $0.itemID == itemID }) { return attempt }
            guard let item = attempt.currentItem, item.id == itemID else { throw StudyStoreError.unavailableItem }
            guard let correct = item.evaluate(answer) else { throw StudyStoreError.invalidAnswer }

            attempt.responses.append(Response(itemID: itemID, answer: answer, correct: correct))
            attempt.draft = nil
            if attempt.isComplete {
                try finish(&attempt, now: now, calendar: calendar)
            }
            try saveAttempt(attempt)
            return attempt
        }
    }

    public func discardAttempt(_ id: UUID) throws {
        try synchronized {
            try write("DELETE FROM attempt WHERE id = ? AND finished = 0", [.text(id.uuidString)])
        }
    }

    public func budget() throws -> BudgetState {
        try synchronized { try budgetSetting() }
    }

    public func updateBudget(_ change: (inout BudgetState) throws -> Void) throws -> BudgetState {
        try transaction {
            var budget = try budgetSetting()
            try change(&budget)
            try validateBudget(budget)
            try setSetting("budget", to: budget)
            return budget
        }
    }

    public func reset() throws {
        try transaction {
            let budget = try budgetSetting()
            guard !budget.isActive else { throw StudyStoreError.monitorIsActive }
            try execute("DELETE FROM attempt; DELETE FROM completion; DELETE FROM review; DELETE FROM settings;")
        }
    }

    private func pending(language: Language, level: Level, stageID: String?) throws -> Attempt? {
        let attempt = try rows("""
            SELECT value FROM attempt WHERE language = ? AND level = ? AND stage = ? AND finished = 0
            """, [.text(language.rawValue), .text(level.rawValue), .text(stageID ?? "")]) {
            try decodeAttempt($0)
        }.first
        if let attempt,
           attempt.language != language || attempt.level != level || attempt.stageID != stageID || attempt.isComplete {
            throw StudyStoreError.invalidSavedState
        }
        return attempt
    }

    private func storedAttempt(_ id: UUID) throws -> Attempt? {
        let attempt = try rows("SELECT value FROM attempt WHERE id = ?", [.text(id.uuidString)]) {
            try decodeAttempt($0)
        }.first
        if let attempt, attempt.id != id { throw StudyStoreError.invalidSavedState }
        return attempt
    }

    private func saveAttempt(_ attempt: Attempt) throws {
        try write("UPDATE attempt SET finished = ?, value = ? WHERE id = ?",
                  [.integer(attempt.isComplete ? 1 : 0), .blob(try JSONEncoder().encode(attempt)), .text(attempt.id.uuidString)])
    }

    private func finish(_ attempt: inout Attempt, now: Date, calendar: Calendar) throws {
        let track: [Parameter] = [.text(attempt.language.rawValue), .text(attempt.level.rawValue)]
        for response in attempt.responses {
            let key = track + [.text(response.itemID)]
            var progress = try rows("SELECT value FROM review WHERE language = ? AND level = ? AND item = ?", key) {
                try decodeReview($0)
            }.first ?? ReviewProgress()
            progress.record(correct: response.correct, now: now, calendar: calendar)
            try write("""
                INSERT INTO review(language, level, item, value) VALUES (?, ?, ?, ?)
                ON CONFLICT(language, level, item) DO UPDATE SET value = excluded.value
                """, key + [.blob(try JSONEncoder().encode(progress))])
        }

        let score = attempt.score
        if score >= 4, let stageID = attempt.stageID {
            try write("INSERT OR IGNORE INTO completion(language, level, stage) VALUES (?, ?, ?)",
                      track + [.text(stageID)])
        }

        if attempt.countsForBonus {
            var budget = try budgetSetting()
            let day = StudyClock.day(now, calendar: calendar)
            _ = budget.advance(to: day)
            attempt.bonusMinutes = budget.reward(score: score, eligibleDay: attempt.bonusDay == day ? day : nil)
            try setSetting("budget", to: budget)
        }
    }

    private func validAttemptShape(_ attempt: Attempt) -> Bool {
        let ids = attempt.items.map(\.id)
        return ids.count == 5 && Set(ids).count == 5 && ids.allSatisfy { !$0.isEmpty }
            && attempt.stageID?.isEmpty != true
            && attempt.responses.count <= ids.count
            && attempt.responses.map(\.itemID) == Array(ids.prefix(attempt.responses.count))
    }

    private func decodeAttempt(_ row: OpaquePointer) throws -> Attempt {
        let attempt = try decode(Attempt.self, row)
        guard validAttemptShape(attempt), attempt.bonusMinutes == 0 || (attempt.isComplete && attempt.bonusMinutes == 5),
              attempt.draft == nil || attempt.currentItem != nil else { throw StudyStoreError.invalidSavedState }
        return attempt
    }

    private func decodeReview(_ row: OpaquePointer, at column: Int32 = 0) throws -> ReviewProgress {
        let progress = try decode(ReviewProgress.self, row, at: column)
        guard (0...3).contains(progress.streak) else { throw StudyStoreError.invalidSavedState }
        return progress
    }

    private func budgetSetting() throws -> BudgetState {
        let budget = try setting("budget", fallback: BudgetState())
        try validateBudget(budget)
        return budget
    }

    private func validateBudget(_ budget: BudgetState) throws {
        guard [30, 60].contains(budget.baseMinutes), (0...6).contains(budget.credits),
              (0...90).contains(budget.reachedMinutes), budget.reachedMinutes.isMultiple(of: 5) else {
            throw StudyStoreError.invalidSavedState
        }
        if let focus = budget.focus, FocusWindow(startMinute: focus.startMinute, endMinute: focus.endMinute) == nil {
            throw StudyStoreError.invalidSavedState
        }
    }

    private func migrate() throws {
        try transaction {
            let version = try rows("PRAGMA user_version") { Int(sqlite3_column_int($0, 0)) }.first ?? 0
            switch version {
            case 0:
                try execute("""
                    CREATE TABLE settings (key TEXT PRIMARY KEY, value BLOB NOT NULL);
                    CREATE TABLE attempt (
                        id TEXT PRIMARY KEY,
                        language TEXT NOT NULL,
                        level TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        finished INTEGER NOT NULL CHECK(finished IN (0, 1)),
                        value BLOB NOT NULL
                    );
                    CREATE UNIQUE INDEX one_pending_attempt ON attempt(language, level, stage) WHERE finished = 0;
                    CREATE TABLE completion (
                        language TEXT NOT NULL,
                        level TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        PRIMARY KEY(language, level, stage)
                    );
                    CREATE TABLE review (
                        language TEXT NOT NULL,
                        level TEXT NOT NULL,
                        item TEXT NOT NULL,
                        value BLOB NOT NULL,
                        PRIMARY KEY(language, level, item)
                    );
                    PRAGMA user_version = 1;
                    """)
            case 1:
                break
            default:
                throw StudyStoreError.unsupportedSchema(version)
            }
        }
    }

    private enum Parameter {
        case text(String)
        case blob(Data)
        case integer(Int32)
    }

    private func synchronized<T>(_ body: () throws -> T) rethrows -> T {
        lock.lock()
        defer { lock.unlock() }
        return try body()
    }

    private func transaction<T>(_ body: () throws -> T) throws -> T {
        try synchronized {
            try execute("BEGIN IMMEDIATE")
            do {
                let value = try body()
                try execute("COMMIT")
                return value
            } catch {
                try? execute("ROLLBACK")
                throw error
            }
        }
    }

    private func execute(_ sql: String) throws {
        let result = sqlite3_exec(database, sql, nil, nil, nil)
        guard result == SQLITE_OK else { throw StudyStoreError.database(result) }
    }

    private func statement<T>(_ sql: String, _ parameters: [Parameter], _ body: (OpaquePointer) throws -> T) throws -> T {
        var handle: OpaquePointer?
        let prepared = sqlite3_prepare_v2(database, sql, -1, &handle, nil)
        guard prepared == SQLITE_OK, let handle else { throw StudyStoreError.database(prepared) }
        defer { sqlite3_finalize(handle) }
        let transient = unsafeBitCast(-1, to: sqlite3_destructor_type.self)
        for (offset, parameter) in parameters.enumerated() {
            let index = Int32(offset + 1)
            let result: Int32
            switch parameter {
            case .text(let value):
                guard let length = Int32(exactly: value.utf8.count) else { throw StudyStoreError.invalidSavedState }
                result = value.withCString { sqlite3_bind_text(handle, index, $0, length, transient) }
            case .blob(let value):
                guard let length = Int32(exactly: value.count) else { throw StudyStoreError.invalidSavedState }
                result = value.withUnsafeBytes {
                    sqlite3_bind_blob(handle, index, $0.baseAddress, length, transient)
                }
            case .integer(let value):
                result = sqlite3_bind_int(handle, index, value)
            }
            guard result == SQLITE_OK else { throw StudyStoreError.database(result) }
        }
        return try body(handle)
    }

    private func write(_ sql: String, _ parameters: [Parameter]) throws {
        try statement(sql, parameters) { handle in
            let result = sqlite3_step(handle)
            guard result == SQLITE_DONE else { throw StudyStoreError.database(result) }
        }
    }

    private func rows<T>(_ sql: String, _ parameters: [Parameter] = [], decode: (OpaquePointer) throws -> T) throws -> [T] {
        try statement(sql, parameters) { handle in
            var values: [T] = []
            var result = sqlite3_step(handle)
            while result == SQLITE_ROW {
                values.append(try decode(handle))
                result = sqlite3_step(handle)
            }
            guard result == SQLITE_DONE else { throw StudyStoreError.database(result) }
            return values
        }
    }

    private func decode<T: Decodable>(_ type: T.Type, _ row: OpaquePointer, at column: Int32 = 0) throws -> T {
        guard let bytes = sqlite3_column_blob(row, column) else { throw StudyStoreError.database(SQLITE_CORRUPT) }
        let blob = Data(bytes: bytes, count: Int(sqlite3_column_bytes(row, column)))
        return try JSONDecoder().decode(type, from: blob)
    }

    private func text(_ row: OpaquePointer, at column: Int32) throws -> String {
        guard let bytes = sqlite3_column_text(row, column),
              let value = String(bytes: UnsafeBufferPointer(start: bytes, count: Int(sqlite3_column_bytes(row, column))),
                                 encoding: .utf8) else { throw StudyStoreError.database(SQLITE_CORRUPT) }
        return value
    }

    private func setting<T: Decodable>(_ key: String, fallback: T) throws -> T {
        try rows("SELECT value FROM settings WHERE key = ?", [.text(key)]) { try decode(T.self, $0) }.first ?? fallback
    }

    private func setSetting<T: Encodable>(_ key: String, to value: T) throws {
        try write("""
            INSERT INTO settings(key, value) VALUES (?, ?)
            ON CONFLICT(key) DO UPDATE SET value = excluded.value
            """, [.text(key), .blob(try JSONEncoder().encode(value))])
    }
}
