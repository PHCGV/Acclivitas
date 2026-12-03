import FamilyControls
import SwiftUI

@MainActor
struct FocusSettingsView: View {
    @ObservedObject var control: ScreenTimeController
    let onErase: () -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var showsPicker = false
    @State private var confirmation: Confirmation?

    private enum Confirmation {
        case revoke, erase

        var title: String {
            switch self {
            case .revoke: "Remover a autorização do Tempo de Uso?"
            case .erase: "Apagar os dados deste iPhone?"
            }
        }
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    LabeledContent("Estado", value: control.status)
                    if !control.isAvailable {
                        Text("Disponível no iPhone com uma versão assinada do Acclivitas.")
                            .foregroundStyle(.secondary)
                    } else if !control.isAuthorized {
                        Button("Autorizar Tempo de Uso") {
                            Task { await control.requestAuthorization() }
                        }
                        .disabled(control.isRequesting)
                    }
                } footer: {
                    Text("O iPhone mede o tempo nos apps escolhidos. Seu progresso de estudo fica neste aparelho.")
                }

                if control.isAuthorized {
                    Section("Aplicativos") {
                        Button("Escolher aplicativos") { showsPicker = true }
                        LabeledContent("Selecionados", value: control.selection.applicationTokens.count.formatted())
                    }
                    .disabled(control.isActive || control.isRequesting)

                    Section {
                        Picker("Cota diária", selection: $control.baseMinutes) {
                            Text("30 minutos").tag(30)
                            Text("60 minutos").tag(60)
                        }
                    } footer: {
                        Text("A cota é compartilhada. O iPhone considera o uso de hoje nos apps selecionados.")
                    }
                    .disabled(control.isActive || control.isRequesting)

                    Section {
                        Toggle("Horário de foco", isOn: $control.focusEnabled)
                        if control.focusEnabled {
                            DatePicker("Início", selection: $control.focusStart, displayedComponents: .hourAndMinute)
                            DatePicker("Fim", selection: $control.focusEnd, displayedComponents: .hourAndMinute)
                        }
                    } footer: {
                        Text("Durante o foco, os apps ficam bloqueados mesmo com saldo. O intervalo mínimo é de 15 minutos.")
                    }
                    .disabled(control.isActive || control.isRequesting)

                    Section {
                        if control.isActive {
                            Button("Pausar controle") { control.pauseMonitoring() }
                        } else {
                            Button("Ativar controle") { control.startMonitoring() }
                                .disabled(control.selection.applicationTokens.isEmpty)
                        }
                        Button("Remover autorização", role: .destructive) { confirmation = .revoke }
                    }
                    .disabled(control.isRequesting)
                }

                Section("Dados locais") {
                    Button("Apagar dados locais", role: .destructive) { confirmation = .erase }
                        .disabled(control.isRequesting)
                }
            }
            .navigationTitle("Tempo de Uso")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Concluir") { dismiss() }
                }
            }
            .familyActivityPicker(
                headerText: "Escolha apps individuais e deixe o Acclivitas fora da seleção.",
                isPresented: $showsPicker,
                selection: $control.selection
            )
            .confirmationDialog(
                confirmation?.title ?? "",
                isPresented: Binding(get: { confirmation != nil }, set: { if !$0 { confirmation = nil } }),
                titleVisibility: .visible,
                presenting: confirmation
            ) { action in
                switch action {
                case .revoke:
                    Button("Remover autorização", role: .destructive) {
                        Task { await control.revokeAuthorization() }
                    }
                case .erase:
                    Button("Apagar dados locais", role: .destructive) {
                        if control.eraseLocalData() { onErase() }
                    }
                }
                Button("Cancelar", role: .cancel) {}
            } message: { action in
                switch action {
                case .revoke:
                    Text("O Acclivitas libera os apps escolhidos e conserva seu progresso.")
                case .erase:
                    Text("O Acclivitas vai encerrar o controle e apagar as tentativas, o progresso e os ajustes deste iPhone.")
                }
            }
            .alert("Tempo de Uso", isPresented: Binding(
                get: { control.errorMessage != nil },
                set: { if !$0 { control.errorMessage = nil } }
            )) {
                Button("OK") { control.errorMessage = nil }
            } message: {
                Text(control.errorMessage ?? "")
            }
        }
    }
}
