import AcclivitasCore
import SwiftUI
import UIKit

@main
@MainActor
struct AcclivitasApp: App {
    var body: some Scene {
        WindowGroup {
            BootstrapView()
                .environment(\.locale, Locale(identifier: "pt_BR"))
                .tint(Brand.blue)
        }
    }
}

enum Brand {
    static let blue = Color(red: 32 / 255, green: 116 / 255, blue: 186 / 255)
    static let paper = Color(uiColor: .systemGroupedBackground)
    static let surface = Color(uiColor: .secondarySystemGroupedBackground)
    static let success = Color(uiColor: UIColor { traits in
        traits.userInterfaceStyle == .dark ? .systemMint : UIColor(red: 21 / 255, green: 102 / 255, blue: 71 / 255, alpha: 1)
    })
    static let error = Color(uiColor: UIColor { traits in
        traits.userInterfaceStyle == .dark ? .systemPink : UIColor(red: 166 / 255, green: 27 / 255, blue: 43 / 255, alpha: 1)
    })
}

@MainActor
private struct BootstrapView: View {
    @State private var model: AppModel?
    @State private var control: ScreenTimeController?
    @State private var failed = false

    var body: some View {
        Group {
            if let model, let control {
                MainTabs(model: model, control: control)
            } else if failed {
                ContentUnavailableView {
                    Label("Não foi possível abrir o Acclivitas", systemImage: "exclamationmark.circle")
                } description: {
                    Text("Confira a instalação da versão de teste e tente novamente.")
                } actions: {
                    Button("Tentar novamente", action: load)
                }
            } else {
                ProgressView("Abrindo os cursos…")
            }
        }
        .task { if model == nil && !failed { load() } }
    }

    private func load() {
        failed = false
        do {
            let coursesURL = Bundle.main.bundleURL.appendingPathComponent("Courses", isDirectory: true)
            let catalog = try Catalog.load(directory: coursesURL)
            let store = try StudyStore(url: databaseURL())
            let model = try AppModel(catalog: catalog, store: store)
            self.control = ScreenTimeController(store: store)
            self.model = model
        } catch {
            failed = true
        }
    }

    private func databaseURL() throws -> URL {
        #if targetEnvironment(simulator)
        #if DEBUG
        if let value = ProcessInfo.processInfo.environment["ACCLIVITAS_UI_TEST_ID"],
           let id = UUID(uuidString: value) {
            return try privateDatabaseURL(named: "Test-\(id.uuidString).sqlite")
        }
        #endif
        if let sharedURL = try? ScreenTimeRuntime.databaseURL() { return sharedURL }
        return try privateDatabaseURL(named: "Acclivitas.sqlite")
        #else
        return try ScreenTimeRuntime.databaseURL()
        #endif
    }

    #if targetEnvironment(simulator)
    private func privateDatabaseURL(named name: String) throws -> URL {
        let folder = try FileManager.default.url(
            for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true
        )
        return folder.appendingPathComponent(name)
    }
    #endif
}

@MainActor
private struct MainTabs: View {
    @ObservedObject var model: AppModel
    @ObservedObject var control: ScreenTimeController
    @Environment(\.scenePhase) private var scenePhase
    @State private var showFocusSettings = false
    @State private var launch: StudyLaunch?

    var body: some View {
        TabView {
            NavigationStack {
                TodayView(model: model, control: control, start: request, openSettings: { showFocusSettings = true })
            }
            .tabItem { Label("Hoje", systemImage: "sun.max") }

            NavigationStack {
                LanguagesView(model: model, start: request)
            }
            .tabItem { Label("Idiomas", systemImage: "globe") }

            NavigationStack {
                ReviewView(model: model, start: { request(nil) })
            }
            .tabItem { Label("Revisar", systemImage: "arrow.clockwise") }
        }
        .sheet(isPresented: $showFocusSettings) {
            FocusSettingsView(control: control, onErase: model.refresh)
        }
        .confirmationDialog(
            "Como você quer estudar?",
            isPresented: Binding(get: { launch != nil }, set: { if !$0 { launch = nil } }),
            titleVisibility: .visible,
            presenting: launch
        ) { pending in
            if control.canEarnBonus {
                Button("Contar para o saldo") { start(pending, forBonus: true) }
            }
            Button("Só estudar") { start(pending, forBonus: false) }
            Button("Cancelar", role: .cancel) {}
        } message: { _ in
            if control.canEarnBonus {
                Text("Quatro acertos liberam 5 minutos. O horário de foco continua ativo se estiver programado.")
            } else if control.bonusMinutes >= 30 {
                Text("Você já conquistou os 30 minutos de bônus de hoje.")
            } else {
                Text("Você pode continuar estudando sem acrescentar tempo ao saldo.")
            }
        }
        .fullScreenCover(
            isPresented: Binding(
                get: { model.attempt != nil },
                set: { if !$0 && model.attempt != nil { model.close() } }
            )
        ) {
            StudySessionView(model: model, control: control)
        }
        .alert(
            "Não foi possível acessar o progresso",
            isPresented: Binding(get: { model.showError && model.attempt == nil }, set: { model.showError = $0 })
        ) {
            Button("OK", role: .cancel) {}
        } message: {
            Text("Tente realizar a ação novamente.")
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            if phase == .active { refresh() }
        }
        .onReceive(NotificationCenter.default.publisher(for: UIApplication.significantTimeChangeNotification)) { _ in
            refresh()
        }
    }

    private func refresh() {
        control.refresh()
        model.refresh()
    }

    private func request(_ stage: Stage?) {
        launch = model.prepare(stage)
    }

    private func start(_ pending: StudyLaunch, forBonus: Bool) {
        control.refresh()
        model.begin(pending, forBonus: forBonus && control.canEarnBonus)
        launch = nil
    }
}

@MainActor
private struct TodayView: View {
    @ObservedObject var model: AppModel
    @ObservedObject var control: ScreenTimeController
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    let start: (Stage?) -> Void
    let openSettings: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                currentLesson
                timeCard
                Text(versionLabel)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .padding(20)
        }
        .background(Brand.paper)
        .navigationTitle("Hoje")
    }

    private var versionLabel: String {
        let version = Bundle.main.object(forInfoDictionaryKey: "AcclivitasDisplayVersion") as? String ?? "0.0.01"
        return version.hasPrefix("0.") ? "Versão de teste \(version)" : "Versão \(version)"
    }

    private var currentLesson: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack(alignment: .top, spacing: 12) {
                VStack(alignment: .leading, spacing: 8) {
                    if let pending = model.latestPending {
                        Text("Continue sua prática")
                            .font(.title2.weight(.bold))
                            .accessibilityAddTraits(.isHeader)
                        Text("\(pending.language.name) · \(pending.level.rawValue) · \(model.title(for: pending))")
                    } else {
                        Text(model.nextStage == nil ? "Nível concluído" : "Sua próxima lição")
                            .font(.title2.weight(.bold))
                            .accessibilityAddTraits(.isHeader)
                        Text("\(model.language.name) · \(model.level.rawValue)")
                        if let stage = model.nextStage,
                           let unit = model.units.first(where: { $0.id == stage.unitID }) {
                            Text("\(unit.title) · \(stage.title)")
                                .fontWeight(.semibold)
                        }
                    }
                }
                if !dynamicTypeSize.isAccessibilitySize {
                    Spacer(minLength: 0)
                    Image("Liva")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 74, height: 74)
                        .accessibilityHidden(true)
                }
            }
            if let pending = model.latestPending {
                heroAction("Retomar sessão") { model.resume(pending) }
                    .accessibilityIdentifier("study.resume")
            } else if let stage = model.nextStage {
                heroAction(stage.isCheckpoint ? "Fazer checkpoint" : "Começar lição") { start(stage) }
                    .accessibilityIdentifier("study.start")
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .foregroundStyle(.white)
        .background(Brand.blue, in: RoundedRectangle(cornerRadius: 22))
    }

    private func heroAction(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.headline)
                .foregroundStyle(Brand.blue)
                .frame(maxWidth: .infinity, minHeight: 44)
                .padding(.horizontal, 12)
                .background(.white, in: RoundedRectangle(cornerRadius: 10))
        }
        .buttonStyle(.plain)
    }

    private var timeCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Tempo de Uso")
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Label(control.status, systemImage: control.isRestricted ? "lock" : "clock")
                .font(.subheadline)
            if control.isActive {
                Text("\(control.allowanceMinutes) min de cota hoje")
                    .font(.title3.weight(.semibold))
                    .accessibilityLabel("Cota de hoje: \(control.allowanceMinutes) minutos")
                if control.bonusMinutes > 0 {
                    Text("\(control.bonusMinutes) min conquistados em atividades")
                        .foregroundStyle(.secondary)
                        .font(.subheadline)
                }
            }
            Button(control.isActive ? "Ajustar Tempo de Uso" : "Configurar Tempo de Uso", action: openSettings)
                .buttonStyle(.bordered)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .background(Brand.surface, in: RoundedRectangle(cornerRadius: 20))
    }
}

@MainActor
private struct LanguagesView: View {
    @ObservedObject var model: AppModel
    let start: (Stage?) -> Void

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 14) {
                selectors
                Text("\(model.completed.count) de \(model.stages.count) etapas concluídas")
                    .foregroundStyle(.secondary)
                    .font(.subheadline)
                if model.units.contains(where: { $0.editorialStatus != nil }) {
                    Text("Revisão humana do conteúdo pendente")
                        .foregroundStyle(.secondary)
                        .font(.subheadline)
                }
                ForEach(model.units, id: \.id) { unit in
                    DisclosureGroup {
                        VStack(alignment: .leading, spacing: 8) {
                            Text(unit.description.isEmpty ? unit.objective : unit.description)
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                                .padding(.vertical, 6)
                            ForEach(unit.steps, id: \.id) { stage in
                                stageRow(stage)
                            }
                        }
                    } label: {
                        Text(unit.title).font(.headline).foregroundStyle(.primary)
                    }
                    .padding(16)
                    .background(Brand.surface, in: RoundedRectangle(cornerRadius: 16))
                    .id(unit.id)
                }
            }
            .padding(20)
        }
        .background(Brand.paper)
        .navigationTitle("Idiomas")
    }

    private var selectors: some View {
        VStack(alignment: .leading, spacing: 10) {
            Menu {
                ForEach(Language.allCases) { language in
                    Button {
                        model.select(language)
                    } label: {
                        if language == model.language {
                            Label(language.name, systemImage: "checkmark")
                        } else {
                            Text(language.name)
                        }
                    }
                }
            } label: {
                HStack(alignment: .firstTextBaseline, spacing: 8) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(model.language.name).font(.title2.weight(.bold))
                        Text(model.language.endonym).font(.subheadline).foregroundStyle(.secondary)
                    }
                    Image(systemName: "chevron.up.chevron.down").font(.caption)
                        .accessibilityHidden(true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .accessibilityLabel("Idioma: \(model.language.name)")
            .accessibilityIdentifier("catalog.language")
            Picker("Nível", selection: Binding(get: { model.level }, set: { model.select($0) })) {
                ForEach(Level.allCases) { level in
                    Text(level.rawValue).tag(level)
                }
            }
            .pickerStyle(.segmented)
        }
        .padding(16)
        .background(Brand.surface, in: RoundedRectangle(cornerRadius: 16))
    }

    @ViewBuilder
    private func stageRow(_ stage: Stage) -> some View {
        if model.available(stage) {
            Button { start(stage) } label: {
                Label(
                    model.completed.contains(stage.id) ? "\(stage.title) · concluída" : stage.title,
                    systemImage: model.completed.contains(stage.id) ? "checkmark.circle" : "play.circle"
                )
                .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        } else {
            Label("\(stage.title) · bloqueada", systemImage: "lock")
                .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                .foregroundStyle(.secondary)
        }
    }
}

@MainActor
private struct ReviewView: View {
    @ObservedObject var model: AppModel
    let start: () -> Void

    var body: some View {
        Group {
            if model.reviewItems.count == 5 {
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        Text("\(model.language.name) · \(model.level.rawValue)")
                            .font(.headline)
                        Text("Pratique cinco atividades. As revisões vencidas aparecem primeiro.")
                        Button("Começar revisão", action: start)
                            .buttonStyle(.borderedProminent)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(20)
                    .background(Brand.surface, in: RoundedRectangle(cornerRadius: 20))
                    .padding(20)
                }
            } else {
                ContentUnavailableView(
                    "Ainda não há atividades para revisar",
                    systemImage: "arrow.clockwise",
                    description: Text("Faça uma lição de \(model.language.name) neste nível para começar.")
                )
            }
        }
        .background(Brand.paper)
        .navigationTitle("Revisar")
    }
}
