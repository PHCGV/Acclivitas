import AcclivitasCore
import Foundation
import SwiftUI

struct StudyLaunch {
    let language: Language
    let level: Level
    let stageID: String?
    let items: [Exercise]
}

@MainActor
final class AppModel: ObservableObject {
    private let catalog: Catalog
    private let store: StudyStore

    @Published private(set) var preferences: StudyPreferences
    @Published private(set) var completed = Set<String>()
    @Published private(set) var reviewItems = [Exercise]()
    @Published private(set) var latestPending: Attempt?
    @Published private(set) var attempt: Attempt?
    @Published var showError = false

    init(catalog: Catalog, store: StudyStore) throws {
        self.catalog = catalog
        self.store = store
        preferences = try store.preferences()
        try loadCurrentCourse()
    }

    var language: Language { preferences.language }
    var level: Level { preferences.level(for: language) }
    var units: [AcclivitasCore.Unit] { catalog.course(language)?.units(at: level) ?? [] }
    var stages: [Stage] { catalog.course(language)?.stages(at: level) ?? [] }
    var nextStage: Stage? { stages.first { !completed.contains($0.id) } }

    func select(_ language: Language) {
        select(language: language, level: preferences.level(for: language))
    }

    func select(_ level: Level) {
        select(language: language, level: level)
    }

    private func select(language: Language, level: Level) {
        update {
            try store.select(language: language, level: level)
            preferences = try store.preferences()
            try loadCurrentCourse()
        }
    }

    func refresh() {
        update {
            preferences = try store.preferences()
            try loadCurrentCourse()
        }
    }

    func available(_ stage: Stage) -> Bool {
        completed.contains(stage.id) || nextStage?.id == stage.id
    }

    func prepare(_ stage: Stage?) -> StudyLaunch? {
        if let stage, !available(stage) { return nil }
        do {
            if let pending = try store.pendingAttempt(language: language, level: level, stageID: stage?.id) {
                attempt = pending
                return nil
            }
            let items = stage?.items ?? reviewItems
            guard items.count == 5 else { return nil }
            return StudyLaunch(
                language: language, level: level, stageID: stage?.id, items: items
            )
        } catch {
            showError = true
            return nil
        }
    }

    func resume(_ pending: Attempt) {
        update {
            attempt = try store.pendingAttempt(
                language: pending.language, level: pending.level, stageID: pending.stageID
            )
        }
    }

    func begin(_ launch: StudyLaunch, forBonus: Bool, now: Date = .now) {
        update {
            let session = Attempt(
                language: launch.language, level: launch.level,
                stageID: launch.stageID, items: launch.items,
                countsForBonus: forBonus, bonusDay: forBonus ? StudyClock.day(now) : nil
            )
            attempt = try store.createAttempt(session)
            latestPending = try store.latestPendingAttempt()
        }
    }

    func saveDraft(_ answer: Answer?, itemID: String) {
        guard let attempt, attempt.currentItem?.id == itemID, attempt.draft != answer else { return }
        update { self.attempt = try store.saveDraft(attemptID: attempt.id, itemID: itemID, answer: answer) }
    }

    func submit(_ answer: Answer, itemID: String) {
        guard let attempt, attempt.currentItem?.id == itemID else { return }
        update {
            self.attempt = try store.answer(attemptID: attempt.id, itemID: itemID, answer: answer, now: .now, calendar: .current)
            try loadCurrentCourse()
        }
    }

    func close() {
        attempt = nil
        refresh()
    }

    func discard() {
        guard let attempt, !attempt.isComplete else { return }
        update {
            try store.discardAttempt(attempt.id)
            close()
        }
    }

    func title(for attempt: Attempt) -> String {
        stageTitle(attempt.stageID, in: attempt.language, level: attempt.level)
    }

    private func stageTitle(_ id: String?, in language: Language, level: Level) -> String {
        guard let id else { return "Revisão" }
        return catalog.course(language)?.stages(at: level).first { $0.id == id }?.title ?? "Lição"
    }

    private func loadCurrentCourse() throws {
        completed = try store.completedStages(language: language, level: level)
        let progress = try store.reviewProgress(language: language, level: level)
        reviewItems = catalog.course(language)?.reviewItems(at: level, progress: progress, today: StudyClock.day(.now)) ?? []
        latestPending = try store.latestPendingAttempt()
    }

    private func update(_ action: () throws -> Void) {
        do {
            try action()
        } catch {
            showError = true
        }
    }
}
