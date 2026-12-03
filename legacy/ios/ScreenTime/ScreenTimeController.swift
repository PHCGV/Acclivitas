import AcclivitasCore
import Combine
import DeviceActivity
import FamilyControls
import Foundation
import ManagedSettings

@MainActor
final class ScreenTimeController: ObservableObject {
    @Published private(set) var authorizationStatus = AuthorizationStatus.notDetermined
    @Published private var budget = BudgetState()
    @Published private var monitoringError = false
    @Published private(set) var isRequesting = false
    @Published var errorMessage: String?
    @Published var selection = FamilyActivitySelection()
    @Published var baseMinutes = 30
    @Published var focusEnabled = false
    @Published var focusStart = ScreenTimeController.date(atMinute: 9 * 60)
    @Published var focusEnd = ScreenTimeController.date(atMinute: 10 * 60)

    private let center = DeviceActivityCenter()
    private let store: StudyStore

    init(store: StudyStore) {
        self.store = store
        refresh()
        baseMinutes = budget.baseMinutes
        selection.applicationTokens = (try? ScreenTimeRuntime.applications(in: budget)) ?? []
        if let focus = budget.focus {
            focusEnabled = true
            focusStart = Self.date(atMinute: focus.startMinute)
            focusEnd = Self.date(atMinute: focus.endMinute)
        }
    }

    var isAvailable: Bool {
        #if targetEnvironment(simulator)
        false
        #else
        ScreenTimeRuntime.sharedContainerAvailable
        #endif
    }
    var isAuthorized: Bool { authorizationStatus == .approved }
    var isActive: Bool { isAvailable && isAuthorized && budget.isActive && !monitoringError }
    var allowanceMinutes: Int { budget.allowance }
    var bonusMinutes: Int { budget.credits * 5 }
    var canEarnBonus: Bool {
        isActive && budget.credits < 6 && budget.day == StudyClock.day(.now)
    }
    var isRestricted: Bool { isActive && (inFocus || budget.isExhausted) }

    var status: String {
        if !isAvailable || monitoringError { return "Controle indisponível" }
        if !isAuthorized { return "Tempo de Uso sem autorização" }
        if !isActive { return "Controle pausado" }
        if inFocus { return "Bloqueio de foco ativo" }
        if budget.isExhausted { return "Cota diária atingida" }
        return "Controle ativo"
    }

    private var inFocus: Bool { budget.focus?.contains(.now) == true }

    func refresh() {
        guard isAvailable else { return }
        authorizationStatus = AuthorizationCenter.shared.authorizationStatus
        do {
            let current = try store.budget()
            if !isAuthorized, current.isActive || current.selection != nil {
                try deactivate(clearSelection: true)
                selection = FamilyActivitySelection()
            } else if isAuthorized, current.isActive, !ScreenTimeRuntime.schedulesExist(current, center: center) {
                do {
                    try ScreenTimeRuntime.startSchedules(
                        current, applications: ScreenTimeRuntime.applications(in: current), center: center
                    )
                } catch {
                    try deactivate()
                    throw error
                }
            }
            let now = Date.now
            budget = try store.updateBudget { state in
                if state.day != nil || state.isActive {
                    _ = state.advance(to: StudyClock.day(now))
                }
                try ScreenTimeRuntime.reconcile(state, now: now)
            }
            monitoringError = false
        } catch {
            monitoringError = true
            errorMessage = "Não foi possível atualizar o controle do Tempo de Uso."
        }
    }

    func requestAuthorization() async {
        guard isAvailable, !isRequesting else { return }
        isRequesting = true
        defer { isRequesting = false }
        do {
            try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
            refresh()
        } catch {
            refresh()
            errorMessage = "O Tempo de Uso não foi autorizado. Confira a permissão nos Ajustes do iPhone."
        }
    }

    func revokeAuthorization() async {
        guard isAvailable, isAuthorized, !isRequesting else { return }
        isRequesting = true
        defer { isRequesting = false }
        let result: Result<Void, Error> = await withCheckedContinuation { continuation in
            AuthorizationCenter.shared.revokeAuthorization { result in
                continuation.resume(returning: result)
            }
        }
        refresh()
        if case .failure = result {
            errorMessage = "Não foi possível remover a autorização. Tente nos Ajustes do iPhone."
        }
    }

    func startMonitoring() {
        guard isAvailable, !isActive else { return }
        let apps = selection.applicationTokens
        do {
            authorizationStatus = AuthorizationCenter.shared.authorizationStatus
            guard isAuthorized else { throw SettingsError.authorizationRequired }
            guard selection.categoryTokens.isEmpty, selection.webDomainTokens.isEmpty else {
                throw SettingsError.selectOnlyApplications
            }
            guard !apps.isEmpty else { throw SettingsError.selectApplications }
            if let id = Bundle.main.bundleIdentifier,
               let token = Application(bundleIdentifier: id).token, apps.contains(token) {
                throw SettingsError.selectedAcclivitas
            }
            let focus: FocusWindow?
            if focusEnabled {
                focus = FocusWindow(startMinute: Self.minute(of: focusStart), endMinute: Self.minute(of: focusEnd))
                guard focus != nil else { throw SettingsError.invalidFocus }
            } else {
                focus = nil
            }
            let data = try JSONEncoder().encode(apps)
            let day = StudyClock.day(.now)
            let id = UUID().uuidString
            let configured = try store.updateBudget { state in
                guard state.advance(to: day) else { throw SettingsError.dateRegressed }
                state.baseMinutes = baseMinutes
                state.monitorID = id
                state.selection = data
                state.focus = focus
            }
            ScreenTimeRuntime.stopSchedules(center: center)
            do {
                try ScreenTimeRuntime.startSchedules(configured, applications: apps, center: center)
            } catch {
                try deactivate()
                throw error
            }
            refresh()
        } catch {
            errorMessage = (error as? SettingsError)?.errorDescription
                ?? "O iPhone não conseguiu iniciar o controle. Confira a seleção e tente novamente."
        }
    }

    func pauseMonitoring() {
        do {
            try deactivate()
            monitoringError = false
        } catch {
            errorMessage = "Não foi possível pausar o controle. Você pode remover a autorização pelos Ajustes."
        }
    }

    func eraseLocalData() -> Bool {
        do {
            if isAvailable { try deactivate() }
            try store.reset()
            budget = BudgetState()
            monitoringError = false
            selection = FamilyActivitySelection()
            baseMinutes = budget.baseMinutes
            focusEnabled = false
            focusStart = Self.date(atMinute: 9 * 60)
            focusEnd = Self.date(atMinute: 10 * 60)
            return true
        } catch {
            errorMessage = "Não foi possível apagar os dados locais. Tente novamente."
            return false
        }
    }

    private func deactivate(clearSelection: Bool = false) throws {
        budget = try store.updateBudget { state in
            state.monitorID = nil
            if clearSelection { state.selection = nil }
            try ScreenTimeRuntime.reconcile(state, now: .now)
        }
        ScreenTimeRuntime.stopSchedules(center: center)
    }

    private static func date(atMinute minute: Int) -> Date {
        Calendar.current.date(bySettingHour: minute / 60, minute: minute % 60, second: 0, of: .now) ?? .now
    }

    private static func minute(of date: Date) -> Int {
        let components = Calendar.current.dateComponents([.hour, .minute], from: date)
        return (components.hour ?? 0) * 60 + (components.minute ?? 0)
    }
}
