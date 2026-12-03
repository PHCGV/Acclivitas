import AcclivitasCore
import AVFoundation
import SwiftUI

@MainActor
struct StudySessionView: View {
    @ObservedObject var model: AppModel
    @ObservedObject var control: ScreenTimeController
    @State private var acknowledgedCount: Int?
    @State private var confirmExit = false

    var body: some View {
        NavigationStack {
            if let attempt = model.attempt {
                ScrollViewReader { scroll in
                    ScrollView {
                        VStack(alignment: .leading, spacing: 20) {
                            if let response = feedback(for: attempt),
                               let exercise = attempt.items.first(where: { $0.id == response.itemID }) {
                                AnswerFeedback(
                                    exercise: exercise, response: response,
                                    nextTitle: attempt.isComplete ? "Ver resultado" : "Próxima atividade"
                                ) {
                                    acknowledgedCount = attempt.responses.count
                                    scroll.scrollTo("sessionTop", anchor: .top)
                                }
                                .id(response.itemID + "-feedback")
                            } else if let exercise = attempt.currentItem, !attempt.isComplete {
                                StudyQuestion(
                                    exercise: exercise,
                                    answer: attempt.draft,
                                    save: { model.saveDraft($0, itemID: exercise.id) },
                                    submit: {
                                        control.refresh()
                                        model.submit($0, itemID: exercise.id)
                                        if model.attempt?.isComplete == true { control.refresh() }
                                    }
                                )
                                .id(exercise.id)
                            } else {
                                result(attempt)
                            }
                        }
                        .id("sessionTop")
                        .padding(20)
                    }
                    .scrollDismissesKeyboard(.interactively)
                    .onChange(of: attempt.responses.count) { _, _ in
                        scroll.scrollTo("sessionTop", anchor: .top)
                    }
                }
                .safeAreaInset(edge: .top) {
                    progress(attempt)
                        .padding(.horizontal, 20)
                        .padding(.vertical, 10)
                        .background(Brand.surface)
                }
                .background(Brand.paper)
                .navigationTitle(model.title(for: attempt))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Sair") {
                            if attempt.isComplete { model.close() }
                            else { confirmExit = true }
                        }
                    }
                }
                .confirmationDialog("Sair desta sessão?", isPresented: $confirmExit, titleVisibility: .visible) {
                    Button("Salvar e sair", action: model.close)
                    Button("Descartar tentativa", role: .destructive, action: model.discard)
                    Button("Continuar estudando", role: .cancel) {}
                }
                .alert("Não foi possível salvar o progresso", isPresented: $model.showError) {
                    Button("OK", role: .cancel) {}
                } message: {
                    Text("Tente realizar a ação novamente.")
                }
            }
        }
    }

    private func feedback(for attempt: Attempt) -> Response? {
        let lastViewed = acknowledgedCount ?? (attempt.draft == nil ? 0 : attempt.responses.count)
        guard attempt.responses.count > lastViewed else { return nil }
        return attempt.responses.last
    }

    private func progress(_ attempt: Attempt) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("\(attempt.language.name) · \(attempt.level.rawValue)")
                .foregroundStyle(.secondary)
                .font(.subheadline)
            ProgressView(value: Double(attempt.responses.count), total: Double(attempt.items.count))
                .accessibilityLabel("\(attempt.responses.count) de \(attempt.items.count) atividades respondidas")
        }
    }

    private func result(_ attempt: Attempt) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(attempt.stageID == nil ? "Revisão concluída" : (attempt.score >= 4 ? "Etapa concluída" : "Tente mais uma vez"))
                .font(.title.bold())
                .accessibilityAddTraits(.isHeader)
            Text("\(attempt.score) de \(attempt.items.count) acertos")
                .font(.title3.weight(.semibold))
            if attempt.stageID != nil && attempt.score < 4 {
                Text("Acerte quatro atividades para avançar na trilha.")
            }
            if attempt.bonusMinutes > 0 {
                Label("\(attempt.bonusMinutes) minutos conquistados", systemImage: "clock.badge.checkmark")
                if control.isRestricted {
                    Text("O bloqueio continua ativo. Veja o motivo em Hoje.")
                        .foregroundStyle(.secondary)
                }
            } else {
                Text("Progresso salvo").foregroundStyle(.secondary)
            }
            Button(action: model.close) {
                Text("Concluir").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .background(Brand.surface, in: RoundedRectangle(cornerRadius: 20))
    }
}

@MainActor
private struct StudyQuestion: View {
    let exercise: Exercise
    let answer: Answer?
    let save: (Answer?) -> Void
    let submit: (Answer) -> Void
    @State private var speech = ExerciseSpeech()
    @State private var showReading = false
    @State private var showHelp = false
    @AccessibilityFocusState private var headingFocused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            Text(label)
                .font(.headline)
                .foregroundStyle(.secondary)
            Text(exercise.kind == .speak ? "Escreva a frase do exemplo." : exercise.prompt)
                .font(.title3.weight(.semibold))
                .accessibilityAddTraits(.isHeader)
                .accessibilityFocused($headingFocused)
            if exercise.kind == .listen || exercise.kind == .speak {
                listeningControls
            }
            if let help = exercise.helpPt, !help.isEmpty {
                Button(showHelp ? "Ocultar dica" : "Ver dica", systemImage: "lightbulb") {
                    showHelp.toggle()
                }
                .accessibilityIdentifier("study.hint")
                if showHelp {
                    Text(help).foregroundStyle(.secondary)
                }
            }
            if exercise.kind == .choice || exercise.kind == .listen {
                alternatives
            } else {
                typedAnswer
            }
            Button {
                if let answer, canSubmit { submit(answer) }
            } label: {
                Text("Conferir resposta").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .disabled(!canSubmit)
            .accessibilityIdentifier("study.check")
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .onAppear { headingFocused = true }
        .onDisappear { speech.stop() }
    }

    private var label: String {
        switch exercise.kind {
        case .choice: "Escolha a resposta"
        case .gap: "Complete"
        case .listen: "Escuta"
        case .speak: "Fala por escrito"
        case .text: "Resposta escrita"
        }
    }

    private var spokenText: String { exercise.speakText ?? exercise.reference }

    @ViewBuilder
    private var listeningControls: some View {
        let voice = speech.voice(locale: exercise.locale)
        if let voice {
            Button(exercise.kind == .listen ? "Ouvir trecho" : "Ouvir exemplo", systemImage: "speaker.wave.2") {
                speech.play(spokenText, voice: voice)
            }
            .buttonStyle(.bordered)
        }
        if exercise.kind == .listen && voice != nil {
            Button(showReading ? "Ocultar trecho" : "Ler em vez de ouvir") {
                if !showReading { speech.stop() }
                showReading.toggle()
            }
        }
        if exercise.kind == .speak || showReading || voice == nil {
            if exercise.kind == .listen && voice == nil {
                Text("Leia o trecho abaixo. A voz deste idioma está indisponível.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            Text(spokenText)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(16)
                .background(Brand.surface, in: RoundedRectangle(cornerRadius: 14))
        }
    }

    private var alternatives: some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(exercise.options.indices, id: \.self) { index in
                let selected = answer == .choice(index)
                Button { save(.choice(index)) } label: {
                    HStack(alignment: .firstTextBaseline, spacing: 12) {
                        Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                            .foregroundStyle(selected ? Brand.blue : Color.secondary)
                            .accessibilityHidden(true)
                        Text(exercise.options[index])
                            .foregroundStyle(.primary)
                    }
                    .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                    .padding(12)
                    .background(Brand.surface, in: RoundedRectangle(cornerRadius: 14))
                    .overlay {
                        RoundedRectangle(cornerRadius: 14)
                            .strokeBorder(selected ? Brand.blue : Color.secondary.opacity(0.35), lineWidth: selected ? 2 : 1)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(selected ? .isSelected : [])
                .accessibilityIdentifier("study.answer.\(index)")
            }
        }
    }

    private var typedAnswer: some View {
        TextField("Sua resposta", text: Binding(
            get: {
                if case let .text(value)? = answer { return value }
                return ""
            },
            set: { value in
                let draft = String(value.prefix(400))
                save(draft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : .text(draft))
            }
        ), axis: .vertical)
        .textFieldStyle(.roundedBorder)
        .textInputAutocapitalization(.never)
        .autocorrectionDisabled()
        .lineLimit(2...6)
        .accessibilityIdentifier("study.text")
    }

    private var canSubmit: Bool {
        switch answer {
        case let .choice(index)?: return exercise.options.indices.contains(index)
        case let .text(value)?: return !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case nil: return false
        }
    }
}

@MainActor
private struct AnswerFeedback: View {
    let exercise: Exercise
    let response: Response
    let nextTitle: String
    let next: () -> Void
    @AccessibilityFocusState private var headerFocused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Label(response.correct ? "Correto" : "Incorreto", systemImage: response.correct ? "checkmark.circle.fill" : "xmark.circle.fill")
                .font(.title2.weight(.bold))
                .foregroundStyle(response.correct ? Brand.success : Brand.error)
                .accessibilityAddTraits(.isHeader)
                .accessibilityFocused($headerFocused)
            if !response.correct {
                Text("Sua resposta")
                    .font(.headline)
                Text(answerText)
            }
            Text("Resposta esperada")
                .font(.headline)
            Text(exercise.accepted.first ?? exercise.reference)
            if exercise.kind == .listen, let passage = exercise.speakText {
                DisclosureGroup("Ler trecho da escuta") {
                    Text(passage).frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            Text("Explicação")
                .font(.headline)
            Text(exercise.explanation)
            Button(action: next) {
                Text(nextTitle).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .accessibilityIdentifier("study.next")
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .background(Brand.surface, in: RoundedRectangle(cornerRadius: 20))
        .onAppear { headerFocused = true }
    }

    private var answerText: String {
        switch response.answer {
        case let .choice(index): exercise.options.indices.contains(index) ? exercise.options[index] : "Alternativa indisponível"
        case let .text(value): value
        }
    }
}

@MainActor
private final class ExerciseSpeech {
    private let synthesizer = AVSpeechSynthesizer()

    func voice(locale: String) -> AVSpeechSynthesisVoice? {
        let voices = AVSpeechSynthesisVoice.speechVoices()
        let language = Locale(identifier: locale).language.languageCode
        return voices.first { $0.language.caseInsensitiveCompare(locale) == .orderedSame }
            ?? voices.first { Locale(identifier: $0.language).language.languageCode == language }
    }

    func play(_ text: String, voice: AVSpeechSynthesisVoice) {
        stop()
        let utterance = AVSpeechUtterance(string: text)
        utterance.voice = voice
        synthesizer.speak(utterance)
    }

    func stop() {
        synthesizer.stopSpeaking(at: .immediate)
    }
}
