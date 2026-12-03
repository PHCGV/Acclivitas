import Foundation
import XCTest
@testable import AcclivitasCore

final class StudyStoreTests: XCTestCase {
    private let english = Language.english
    private let french = Language.french
    private let a1 = Level.a1
    private let b2 = Level.b2
    private let now = Date(timeIntervalSince1970: 1_700_000_000)
    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0)!
        return calendar
    }

    private func newDatabase() -> URL {
        FileManager.default.temporaryDirectory.appendingPathComponent("acclivitas-\(UUID().uuidString).sqlite")
    }

    private func exercises() -> [Exercise] {
        (1...5).map {
            Exercise(
                id: "fixture-\($0)", kind: .choice, prompt: "Good morning",
                reference: "Good morning", accepted: ["Good morning"],
                options: ["Good morning", "Good evening", "Hello", "Welcome"], correctIndex: 0,
                explanation: "Uma saudação de manhã.", locale: "en-US"
            )
        }
    }

    private func finish(_ attempt: Attempt, score: Int, store: StudyStore, date: Date? = nil) throws -> Attempt {
        var result = attempt
        for (index, item) in attempt.items.enumerated() {
            result = try store.answer(attemptID: attempt.id, itemID: item.id, answer: .choice(index < score ? 0 : 1),
                                      now: date ?? now, calendar: calendar)
        }
        return result
    }

    func testCompletingAnAttemptPersistsProgressAndGrantsCreditOnlyOnce() throws {
        let url = newDatabase()
        defer { try? FileManager.default.removeItem(at: url) }
        let store = try StudyStore(url: url)
        let day = StudyClock.day(now, calendar: calendar)
        _ = try store.updateBudget {
            _ = $0.advance(to: day)
            $0.monitorID = "test-monitor"
        }
        let items = exercises()
        let failed = try store.createAttempt(
            Attempt(language: english, level: a1, stageID: "en-a1:0", items: items, countsForBonus: true, bonusDay: day)
        )
        XCTAssertEqual(try finish(failed, score: 3, store: store).bonusMinutes, 0)
        XCTAssertEqual(try store.completedStages(language: english, level: a1), [])

        let passed = try store.createAttempt(
            Attempt(language: english, level: a1, stageID: "en-a1:0", items: items, countsForBonus: true, bonusDay: day)
        )
        XCTAssertEqual(try finish(passed, score: 4, store: store).bonusMinutes, 5)

        let reopened = try StudyStore(url: url)
        let repeatAnswer = try reopened.answer(attemptID: passed.id, itemID: items[4].id,
                                               answer: .choice(0), now: now, calendar: calendar)
        XCTAssertTrue(repeatAnswer.isComplete)
        XCTAssertEqual(repeatAnswer.bonusMinutes, 5)
        XCTAssertEqual(try reopened.budget().credits, 1)
        XCTAssertEqual(try reopened.completedStages(language: english, level: a1), ["en-a1:0"])
        XCTAssertNil(try reopened.latestPendingAttempt())
        XCTAssertEqual(try reopened.reviewProgress(language: english, level: a1)[items[0].id]?.streak, 2)
        XCTAssertEqual(try reopened.reviewProgress(language: english, level: a1)[items[4].id]?.streak, 0)
        XCTAssertTrue(try reopened.reviewProgress(language: french, level: a1).isEmpty)
    }

    func testPendingAttemptKeepsItsDraftAndSelectionAfterReopening() throws {
        let url = newDatabase()
        defer { try? FileManager.default.removeItem(at: url) }
        let firstStore = try StudyStore(url: url)
        try firstStore.select(language: english, level: b2)
        try firstStore.select(language: french, level: a1)
        let items = exercises()
        let attempt = try firstStore.createAttempt(
            Attempt(language: french, level: a1, stageID: nil, items: items, countsForBonus: false)
        )
        _ = try firstStore.saveDraft(attemptID: attempt.id, itemID: items[0].id, answer: .choice(1))

        let reopened = try StudyStore(url: url)
        XCTAssertEqual(try reopened.preferences().language, french)
        XCTAssertEqual(try reopened.preferences().level(for: english), b2)
        let resumed = try reopened.createAttempt(
            Attempt(language: french, level: a1, stageID: nil, items: items, countsForBonus: true)
        )
        XCTAssertEqual(resumed.id, attempt.id)
        XCTAssertEqual(resumed.draft, .choice(1))
        XCTAssertFalse(resumed.countsForBonus)
        XCTAssertThrowsError(try reopened.answer(attemptID: attempt.id, itemID: items[1].id,
                                                  answer: .choice(0), now: now, calendar: calendar))
        XCTAssertThrowsError(try reopened.answer(attemptID: attempt.id, itemID: items[0].id,
                                                  answer: .choice(9), now: now, calendar: calendar))
        _ = try reopened.answer(attemptID: attempt.id, itemID: items[0].id, answer: .choice(0), now: now, calendar: calendar)
        try reopened.discardAttempt(attempt.id)
        XCTAssertNil(try firstStore.pendingAttempt(language: french, level: a1, stageID: nil))
        XCTAssertNil(try firstStore.latestPendingAttempt())
        XCTAssertTrue(try firstStore.reviewProgress(language: french, level: a1).isEmpty)
    }

    func testBonusEligibilityExpiresAtMidnightAndFailedBudgetWritesRollBack() throws {
        let url = newDatabase()
        defer { try? FileManager.default.removeItem(at: url) }
        let store = try StudyStore(url: url)
        let day = StudyClock.day(now, calendar: calendar)
        let nextDate = try XCTUnwrap(calendar.date(byAdding: .day, value: 1, to: now))
        let nextDay = StudyClock.day(nextDate, calendar: calendar)
        _ = try store.updateBudget {
            _ = $0.advance(to: day)
            $0.monitorID = "test-monitor"
        }

        enum Failure: Error { case interrupted }
        XCTAssertThrowsError(try store.updateBudget {
            $0.baseMinutes = 60
            throw Failure.interrupted
        })
        XCTAssertThrowsError(try store.updateBudget { $0.credits = Int.max })
        XCTAssertEqual(try store.budget().baseMinutes, 30)
        XCTAssertEqual(try store.budget().credits, 0)

        let attempt = try store.createAttempt(
            Attempt(language: english, level: a1, stageID: nil, items: exercises(), countsForBonus: true, bonusDay: day)
        )
        XCTAssertEqual(try finish(attempt, score: 5, store: store, date: nextDate).bonusMinutes, 0)
        XCTAssertEqual(try store.budget().day, nextDay)
        XCTAssertEqual(try store.budget().credits, 0)
        XCTAssertThrowsError(try store.reset())
        _ = try store.updateBudget { $0.monitorID = nil }
        try store.reset()
        XCTAssertTrue(try store.reviewProgress(language: english, level: a1).isEmpty)
        XCTAssertNil(try store.budget().day)
    }

    func testConcurrentRetriesAcrossConnectionsApplyTheFinalResponseOnce() async throws {
        let url = newDatabase()
        defer { try? FileManager.default.removeItem(at: url) }
        let firstConnection = try StudyStore(url: url)
        let secondConnection = try StudyStore(url: url)
        let date = now
        let zone = calendar
        let day = StudyClock.day(date, calendar: zone)
        _ = try firstConnection.updateBudget {
            _ = $0.advance(to: day)
            $0.monitorID = "test-monitor"
        }
        let items = exercises()
        let id = try firstConnection.createAttempt(
            Attempt(language: english, level: a1, stageID: "en-a1:0", items: items, countsForBonus: true, bonusDay: day)
        ).id
        for item in items.prefix(4) {
            _ = try firstConnection.answer(attemptID: id, itemID: item.id, answer: .choice(0), now: date, calendar: zone)
        }
        let lastItemID = items[4].id
        let bonuses = try await withThrowingTaskGroup(of: Int.self, returning: [Int].self) { group in
            for connection in [firstConnection, secondConnection] {
                group.addTask {
                    try connection.answer(attemptID: id, itemID: lastItemID, answer: .choice(0), now: date, calendar: zone).bonusMinutes
                }
            }
            var bonuses: [Int] = []
            for try await bonus in group { bonuses.append(bonus) }
            return bonuses
        }
        XCTAssertEqual(bonuses, [5, 5])
        XCTAssertEqual(try secondConnection.budget().credits, 1)
        XCTAssertEqual(try firstConnection.reviewProgress(language: english, level: a1)[lastItemID]?.streak, 1)
    }
}
