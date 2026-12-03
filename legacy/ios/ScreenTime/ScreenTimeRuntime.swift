import AcclivitasCore
import DeviceActivity
import Foundation
import ManagedSettings

enum ScreenTimeRuntime {
    private static let quotaPrefix = "acclivitas.quota."
    private static let focusPrefix = "acclivitas.focus."

    static var sharedContainerAvailable: Bool {
        (try? databaseURL()) != nil
    }

    static func databaseURL() throws -> URL {
        guard let group = Bundle.main.object(forInfoDictionaryKey: "AcclivitasAppGroup") as? String,
              let container = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group) else {
            throw SettingsError.sharedContainerUnavailable
        }
        return container.appendingPathComponent("Acclivitas.sqlite")
    }

    static func quotaActivity(_ id: String) -> DeviceActivityName {
        DeviceActivityName(quotaPrefix + id)
    }

    static func focusActivity(_ id: String) -> DeviceActivityName {
        DeviceActivityName(focusPrefix + id)
    }

    static func applications(in state: BudgetState) throws -> Set<ApplicationToken> {
        guard let selection = state.selection else { return [] }
        return try JSONDecoder().decode(Set<ApplicationToken>.self, from: selection)
    }

    static func startSchedules(
        _ state: BudgetState,
        applications: Set<ApplicationToken>,
        center: DeviceActivityCenter
    ) throws {
        guard let id = state.monitorID, !applications.isEmpty else {
            throw SettingsError.selectApplications
        }
        let daily = DeviceActivitySchedule(
            intervalStart: DateComponents(hour: 0, minute: 0, second: 0),
            intervalEnd: DateComponents(hour: 23, minute: 59, second: 59),
            repeats: true
        )
        let events = Dictionary(uniqueKeysWithValues: (0...6).map { credits in
            let minutes = state.baseMinutes + credits * 5
            return (
                DeviceActivityEvent.Name("minutes.\(minutes)"),
                DeviceActivityEvent(
                    applications: applications,
                    threshold: DateComponents(hour: minutes / 60, minute: minutes % 60),
                    includesPastActivity: true
                )
            )
        })
        try center.startMonitoring(quotaActivity(id), during: daily, events: events)
        if let focus = state.focus {
            let schedule = DeviceActivitySchedule(
                intervalStart: atMinute(focus.startMinute),
                intervalEnd: atMinute(focus.endMinute),
                repeats: true
            )
            try center.startMonitoring(focusActivity(id), during: schedule)
        }
    }

    static func schedulesExist(_ state: BudgetState, center: DeviceActivityCenter) -> Bool {
        guard let id = state.monitorID else { return false }
        let activities = center.activities
        return activities.contains(quotaActivity(id))
            && (state.focus == nil || activities.contains(focusActivity(id)))
    }

    static func stopSchedules(center: DeviceActivityCenter) {
        let names = center.activities.filter {
            $0.rawValue.hasPrefix(quotaPrefix) || $0.rawValue.hasPrefix(focusPrefix)
        }
        if !names.isEmpty {
            center.stopMonitoring(names)
        }
    }

    // The SQLite write lock orders these changes against updates from the other process.
    static func reconcile(_ state: BudgetState, now: Date, calendar: Calendar = .current) throws {
        let selected: Set<ApplicationToken>
        if state.isActive {
            selected = try applications(in: state)
        } else {
            selected = []
        }
        let quota = ManagedSettingsStore(named: .init("acclivitas.quota"))
        let focus = ManagedSettingsStore(named: .init("acclivitas.focus"))
        quota.shield.applications = !selected.isEmpty && state.isExhausted ? selected : nil
        focus.shield.applications = !selected.isEmpty
            && state.focus?.contains(now, calendar: calendar) == true ? selected : nil
    }

    static func receive(
        _ activity: DeviceActivityName,
        threshold: DeviceActivityEvent.Name? = nil,
        in store: StudyStore,
        now: Date
    ) throws {
        let calendar = Calendar.current
        let day = StudyClock.day(now, calendar: calendar)
        _ = try store.updateBudget { state in
            guard let id = state.monitorID else { return }
            let isQuota = activity == quotaActivity(id)
            guard isQuota || activity == focusActivity(id) else { return }
            let validDay = state.advance(to: day)
            if isQuota, validDay, let threshold,
               threshold.rawValue.hasPrefix("minutes."),
               let minutes = Int(threshold.rawValue.dropFirst("minutes.".count)),
               (state.baseMinutes...(state.baseMinutes + 30)).contains(minutes),
               minutes.isMultiple(of: 5),
               now.timeIntervalSince(calendar.startOfDay(for: now)) >= Double(minutes * 60) {
                // shortcut: recurring callbacks omit the event date, use dated events if device tests show callbacks leaking across days.
                state.recordThreshold(minutes, day: day, monitorID: id)
            }
            try reconcile(state, now: now, calendar: calendar)
        }
    }

    private static func atMinute(_ minute: Int) -> DateComponents {
        DateComponents(hour: minute / 60, minute: minute % 60)
    }
}

enum SettingsError: LocalizedError {
    case sharedContainerUnavailable
    case selectApplications
    case selectOnlyApplications
    case selectedAcclivitas
    case invalidFocus
    case dateRegressed
    case authorizationRequired

    var errorDescription: String? {
        switch self {
        case .sharedContainerUnavailable:
            "O Tempo de Uso precisa de uma versão assinada e instalada no iPhone."
        case .selectApplications:
            "Selecione pelo menos um aplicativo para usar o Tempo de Uso."
        case .selectOnlyApplications:
            "Selecione apenas aplicativos individuais no seletor."
        case .selectedAcclivitas:
            "Desmarque o Acclivitas para abrir o estudo quando a cota acabar."
        case .invalidFocus:
            "Escolha um intervalo de foco com pelo menos 15 minutos."
        case .dateRegressed:
            "Confira a data e a hora no iPhone antes de ativar o controle."
        case .authorizationRequired:
            "Autorize o Tempo de Uso para ativar o controle."
        }
    }
}
