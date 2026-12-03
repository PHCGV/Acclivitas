import Foundation

public enum Language: String, Codable, CaseIterable, Identifiable, Sendable {
    case english = "en", spanish = "es", french = "fr", italian = "it", german = "de"

    public var id: String { rawValue }
    public var name: String {
        switch self {
        case .english: "Inglês"
        case .spanish: "Espanhol"
        case .french: "Francês"
        case .italian: "Italiano"
        case .german: "Alemão"
        }
    }
    public var endonym: String {
        switch self {
        case .english: "English"
        case .spanish: "Español"
        case .french: "Français"
        case .italian: "Italiano"
        case .german: "Deutsch"
        }
    }
    public var locale: String {
        switch self {
        case .english: "en-US"
        case .spanish: "es-ES"
        case .french: "fr-FR"
        case .italian: "it-IT"
        case .german: "de-DE"
        }
    }
    var asset: String {
        switch self {
        case .english: "english_a1_b2"
        case .spanish: "spanish_a1_b2"
        case .french: "french_a1_b2"
        case .italian: "italian_a1_b2"
        case .german: "german_a1_b2"
        }
    }
}

public enum Level: String, Codable, CaseIterable, Identifiable, Sendable {
    case a1 = "A1", a2 = "A2", b1 = "B1", b2 = "B2"
    public var id: String { rawValue }
}

public struct Catalog: Sendable {
    public let courses: [Course]
    public func course(_ language: Language) -> Course? { courses.first { $0.language == language } }

    public static func load(directory: URL) throws -> Catalog {
        var itemIDs = Set<String>()
        let courses = try Language.allCases.map { language in
            let file = directory.appendingPathComponent(language.asset + ".json")
            let input = try JSONDecoder().decode(CourseFile.self, from: Data(contentsOf: file))
            guard input.version == 1, input.language == language else {
                throw CatalogError.invalid(language.asset)
            }
            var unitIDs = Set<String>()
            let units = try input.units.map { unit in
                guard unit.language == language, unit.id.hasPrefix(language.rawValue + "-"),
                      unitIDs.insert(unit.id).inserted, unit.lessons.count == 4 else {
                    throw CatalogError.invalid(unit.id)
                }
                let lessons = unit.lessons.map(\.items) + [unit.checkpoint]
                let stages = try lessons.enumerated().map { position, items in
                    guard items.count == 5 else { throw CatalogError.invalid(unit.id) }
                    let exercises = try items.enumerated().map { offset, item in
                        let englishOrSpanish = language == .english || language == .spanish
                        let id = englishOrSpanish ? "course:\(unit.id):\(position * 5 + offset)" : item.id ?? ""
                        let options = item.options ?? []
                        guard !id.isEmpty, itemIDs.insert(id).inserted, item.locale.hasPrefix(language.rawValue + "-"),
                              !item.accepted.isEmpty, item.accepted.allSatisfy({ !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }),
                              !item.prompt.isEmpty, !item.reference.isEmpty, !item.explanation.isEmpty else {
                            throw CatalogError.invalid(unit.id)
                        }
                        if item.kind == .choice || item.kind == .listen {
                            guard options.count == 4, Set(options).count == 4,
                                  let index = item.correctIndex, options.indices.contains(index),
                                  item.accepted.contains(options[index]) else { throw CatalogError.invalid(id) }
                        } else if !options.isEmpty || item.correctIndex != nil {
                            throw CatalogError.invalid(id)
                        }
                        if item.kind == .listen || item.kind == .speak {
                            guard let speech = item.speakText, !speech.isEmpty else { throw CatalogError.invalid(id) }
                        }
                        return Exercise(id: id, kind: item.kind, prompt: item.prompt, reference: item.reference,
                                        accepted: item.accepted, options: options, correctIndex: item.correctIndex,
                                        explanation: item.explanation, speakText: item.speakText, locale: item.locale,
                                        helpPt: item.helpPt, context: item.context)
                    }
                    return Stage(id: "\(unit.id):\(position)", title: position == 4 ? "Checkpoint" : "Lição \(position + 1)",
                                 unitID: unit.id, isCheckpoint: position == 4, items: exercises)
                }
                return Unit(id: unit.id, title: unit.title, objective: unit.objective, description: unit.description,
                            level: unit.level, editorialStatus: unit.editorialStatus, steps: stages)
            }
            let course = Course(language: language, version: input.version, units: units)
            guard Level.allCases.map({ course.units(at: $0).count }) == [12, 12, 24, 24] else {
                throw CatalogError.invalid(language.asset)
            }
            return course
        }
        return Catalog(courses: courses)
    }
}

public enum CatalogError: Error {
    case invalid(String)
}

public struct Course: Sendable {
    public let language: Language
    public let version: Int
    public let units: [Unit]

    public func units(at level: Level) -> [Unit] { units.filter { $0.level == level } }
    public func stages(at level: Level) -> [Stage] { units(at: level).flatMap(\.steps) }

    public func reviewItems(at level: Level, progress: [String: ReviewProgress], today: String) -> [Exercise] {
        let stages = stages(at: level)
        let seen = stages.flatMap(\.items).filter { progress[$0.id] != nil }
        let ordered = seen.sorted { first, second in
            let a = progress[first.id]
            let b = progress[second.id]
            let dueA = a?.dueDay ?? "", dueB = b?.dueDay ?? ""
            let pendingA = a?.dueDay != nil && dueA <= today
            let pendingB = b?.dueDay != nil && dueB <= today
            if pendingA != pendingB { return pendingA }
            if pendingA && dueA != dueB { return dueA < dueB }
            let dateA = a?.lastAnswered ?? .distantPast
            let dateB = b?.lastAnswered ?? .distantPast
            return dateA == dateB ? first.id < second.id : dateA < dateB
        }
        var included = Set<String>()
        return Array((ordered + (stages.first?.items ?? [])).filter { included.insert($0.id).inserted }.prefix(5))
    }
}

public struct Unit: Identifiable, Sendable {
    public let id: String
    public let title: String
    public let objective: String
    public let description: String
    public let level: Level
    public let editorialStatus: String?
    public let steps: [Stage]
}

public struct Stage: Identifiable, Sendable {
    public let id: String
    public let title: String
    public let unitID: String
    public let isCheckpoint: Bool
    public let items: [Exercise]
}

private struct CourseFile: Decodable {
    struct Unit: Decodable {
        struct Lesson: Decodable { let items: [Item] }
        struct Item: Decodable {
            let id: String?
            let kind: ExerciseKind
            let prompt: String
            let reference: String
            let accepted: [String]
            let options: [String]?
            let correctIndex: Int?
            let explanation: String
            let speakText: String?
            let locale: String
            let helpPt: String?
            let context: String?
        }
        let id: String
        let language: Language
        let level: Level
        let title: String
        let objective: String
        let description: String
        let editorialStatus: String?
        let lessons: [Lesson]
        let checkpoint: [Item]
    }
    let version: Int
    let language: Language
    let units: [Unit]
}
