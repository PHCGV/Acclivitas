import SwiftUI
import AVFoundation

@MainActor public final class PiperActivityAudio: NSObject, ObservableObject, AVAudioPlayerDelegate {
    public enum State: Equatable { case loading, ready, generating, playing, unavailable }
    @Published public private(set) var state: State = .loading
    private let synthesizer = PiperSynthesizer()
    private var player: AVAudioPlayer?

    public func prepare(language: String, locale: String? = nil) {
        stop(); state = .loading
        synthesizer.prepare(language: language, locale: locale) { [weak self] ready in
            self?.state = ready ? .ready : .unavailable
        }
    }

    public func play(text: String, language: String, locale: String? = nil) {
        stop(); state = .generating
        synthesizer.synthesize(text: text, language: language, locale: locale) { [weak self] result in
            guard let self else { return }
            do {
                let pcm = try result.get()
                #if os(iOS)
                try AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio)
                try AVAudioSession.sharedInstance().setActive(true)
                #endif
                let audio = try AVAudioPlayer(data: Self.wave(pcm))
                self.player = audio; audio.delegate = self
                guard audio.play() else { throw PiperError.synthesisFailed }
                self.state = .playing
            } catch { self.stop(); self.state = .unavailable }
        }
    }

    public func stop() {
        synthesizer.cancel(); player?.stop(); player = nil
        if state == .playing || state == .generating { state = .ready }
        #if os(iOS)
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
        #endif
    }

    nonisolated public func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        Task { @MainActor [weak self] in
            guard let self, self.player === player else { return }
            self.stop(); self.state = flag ? .ready : .unavailable
        }
    }
    nonisolated public func audioPlayerDecodeErrorDidOccur(_ player: AVAudioPlayer, error: Error?) {
        Task { @MainActor [weak self] in
            guard let self, self.player === player else { return }
            self.stop(); self.state = .unavailable
        }
    }

    private static func wave(_ pcm: PiperPCM) -> Data {
        var result = Data()
        func word<T: FixedWidthInteger>(_ value: T) {
            var le = value.littleEndian
            withUnsafeBytes(of: &le) { result.append(contentsOf: $0) }
        }
        func ascii(_ value: String) { result.append(contentsOf: value.utf8) }
        let size = UInt32(pcm.samples.count * 2)
        ascii("RIFF"); word(size + 36); ascii("WAVEfmt "); word(UInt32(16))
        word(UInt16(1)); word(UInt16(1)); word(UInt32(pcm.sampleRate)); word(UInt32(pcm.sampleRate * 2))
        word(UInt16(2)); word(UInt16(16)); ascii("data"); word(size)
        pcm.samples.forEach { value in word(Int16(max(-1, min(1, value.isFinite ? value : 0)) * 32767)) }
        return result
    }
}

/// Drop into a native listening/repetition activity. Never records or grades speech.
@MainActor public struct ActivityAudioButton: View {
    public let text: String, language: String
    public let locale: String?
    private let onUnavailable: () -> Void
    @StateObject private var audio = PiperActivityAudio()
    @Environment(\.scenePhase) private var scenePhase

    public init(text: String, language: String, locale: String? = nil, onUnavailable: @escaping () -> Void = {}) {
        self.text = text; self.language = language; self.locale = locale; self.onUnavailable = onUnavailable
    }

    public var body: some View {
        VStack(alignment: .leading) {
            Button(audio.state == .playing ? "Parar áudio" : "Ouvir referência offline") {
                if audio.state == .playing { audio.stop() }
                else { audio.play(text: text, language: language, locale: locale) }
            }.disabled(audio.state == .loading || audio.state == .generating || audio.state == .unavailable)
            if audio.state == .loading || audio.state == .generating { ProgressView("Preparando áudio no aparelho…") }
            if audio.state == .unavailable { Text("Áudio indisponível. Use a versão escrita."); Text(text) }
        }
        .task(id: language + (locale ?? "") + text) { audio.prepare(language: language, locale: locale) }
        .onChange(of: scenePhase) { if $0 != .active { audio.stop() } }
        .onChange(of: audio.state) { if $0 == .unavailable { onUnavailable() } }
        .onReceive(NotificationCenter.default.publisher(for: Self.interruption)) { _ in audio.stop() }
        .onDisappear { audio.stop() }
    }
    private static var interruption: Notification.Name {
        #if os(iOS)
        return AVAudioSession.interruptionNotification
        #else
        return Notification.Name("AcclivitasAudioInterruption")
        #endif
    }
}
