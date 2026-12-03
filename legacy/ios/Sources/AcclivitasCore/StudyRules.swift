import Foundation

public enum ExerciseKind: String, Codable, Sendable {
    case choice = "CHOICE", gap = "GAP", listen = "LISTEN", speak = "SPEAK", text = "TEXT"
}

public enum Answer: Codable, Equatable, Sendable {
    case choice(Int)
    case text(String)
}

public struct Exercise: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public let kind: ExerciseKind
    public let prompt: String
    public let reference: String
    public let accepted: [String]
    public let options: [String]
    public let correctIndex: Int?
    public let explanation: String
    public let speakText: String?
    public let locale: String
    public let helpPt: String?
    public let context: String?

    public init(id: String, kind: ExerciseKind, prompt: String, reference: String, accepted: [String],
                options: [String] = [], correctIndex: Int? = nil, explanation: String, speakText: String? = nil,
                locale: String, helpPt: String? = nil, context: String? = nil) {
        self.id = id
        self.kind = kind
        self.prompt = prompt
        self.reference = reference
        self.accepted = accepted
        self.options = options
        self.correctIndex = correctIndex
        self.explanation = explanation
        self.speakText = speakText
        self.locale = locale
        self.helpPt = helpPt
        self.context = context
    }

    public func evaluate(_ answer: Answer) -> Bool? {
        switch (kind, answer) {
        case (.choice, .choice(let index)), (.listen, .choice(let index)):
            guard options.indices.contains(index), let correctIndex else { return nil }
            return index == correctIndex
        case (.text, .text(let value)), (.gap, .text(let value)), (.speak, .text(let value)):
            guard value.utf8.count <= 4_096, value.count <= 400,
                  !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return nil }
            let proposed = normalized(value)
            return accepted.contains { normalized($0) == proposed }
        default:
            return nil
        }
    }

    private func normalized(_ input: String) -> String {
        var words = input.precomposedStringWithCompatibilityMapping
            .lowercased(with: Locale(identifier: "en_US_POSIX"))
            .replacingOccurrences(of: "’", with: "'")
            .replacingOccurrences(of: "‘", with: "'")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        while let last = words.last, ".!?…。".contains(last) {
            words.removeLast()
            words = words.trimmingCharacters(in: .whitespacesAndNewlines)
        }
        if locale.hasPrefix("es-") {
            words.removeAll { "¿¡".contains($0) }
        } else if locale.hasPrefix("en-") {
            words = words.replacingOccurrences(of: "(?<![0-9]),|,(?![0-9])", with: " ", options: .regularExpression)
            words = words.split(whereSeparator: \.isWhitespace)
                .map { Self.contractions[String($0)] ?? String($0) }.joined(separator: " ")
        }
        return words.split(whereSeparator: \.isWhitespace).joined(separator: " ")
    }

    private static let contractions = [
        "i'm": "i am", "you're": "you are", "we're": "we are", "they're": "they are",
        "isn't": "is not", "aren't": "are not", "wasn't": "was not", "weren't": "were not",
        "don't": "do not", "doesn't": "does not", "didn't": "did not", "can't": "cannot",
        "couldn't": "could not", "won't": "will not", "wouldn't": "would not", "mustn't": "must not",
        "haven't": "have not", "hasn't": "has not", "hadn't": "had not"
    ]
}

public struct StudyPreferences: Codable, Sendable {
    public var language: Language = .english
    public var levels: [Language: Level] = [:]

    public init() {}
    public func level(for language: Language) -> Level { levels[language, default: .a1] }
}

public struct Response: Codable, Equatable, Sendable {
    public let itemID: String
    public let answer: Answer
    public let correct: Bool

    public init(itemID: String, answer: Answer, correct: Bool) {
        self.itemID = itemID
        self.answer = answer
        self.correct = correct
    }
}

public struct Attempt: Codable, Equatable, Identifiable, Sendable {
    public let id: UUID
    public let language: Language
    public let level: Level
    public let stageID: String?
    public let items: [Exercise]
    public let countsForBonus: Bool
    public let bonusDay: String?
    public internal(set) var responses: [Response] = []
    public internal(set) var draft: Answer?
    public internal(set) var bonusMinutes = 0

    public init(language: Language, level: Level, stageID: String?, items: [Exercise],
                countsForBonus: Bool, bonusDay: String? = nil) {
        id = UUID()
        self.language = language
        self.level = level
        self.stageID = stageID
        self.items = items
        self.countsForBonus = countsForBonus
        self.bonusDay = bonusDay
    }

    public var currentItem: Exercise? { items.indices.contains(responses.count) ? items[responses.count] : nil }
    public var isComplete: Bool { responses.count == items.count }
    public var score: Int { responses.filter(\.correct).count }
}

public enum StudyClock {
    public static func day(_ date: Date, calendar: Calendar = .current) -> String {
        var gregorian = Calendar(identifier: .gregorian)
        gregorian.timeZone = calendar.timeZone
        let parts = gregorian.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", parts.year ?? 0, parts.month ?? 0, parts.day ?? 0)
    }
}

public struct ReviewProgress: Codable, Equatable, Sendable {
    public private(set) var dueDay: String?
    public private(set) var lastAnswered: Date?
    public private(set) var streak = 0

    public init() {}

    public mutating func record(correct: Bool, now: Date, calendar: Calendar = .current) {
        streak = correct ? min(streak + 1, 3) : 0
        let delay = streak < 2 ? 1 : streak == 2 ? 3 : 7
        guard let date = calendar.date(byAdding: .day, value: delay, to: now) else { return }
        dueDay = StudyClock.day(date, calendar: calendar)
        lastAnswered = now
    }
}
