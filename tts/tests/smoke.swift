import Foundation

@main struct TTSSmoke {
    @MainActor static func render(_ synth: PiperSynthesizer, text: String, language: String, speed: Float = 1) async throws -> PiperPCM {
        try await withCheckedThrowingContinuation { continuation in
            synth.synthesize(text: text, language: language, speed: speed) { continuation.resume(with: $0) }
        }
    }
    @MainActor static func main() async throws {
        let root = URL(fileURLWithPath: CommandLine.arguments[1])
        let synth = PiperSynthesizer(resourceRoot: root)
        var cases = [[String: Any]]()
        for (lang, text, rate) in [("en", "I would like a cup of water, please.", 22050),
                                    ("es", "¿Dónde está la estación? Quiero un café, por favor.", 16000)] {
            let start = Date()
            let pcm = try await render(synth, text: text, language: lang)
            precondition(pcm.sampleRate == rate && pcm.samples.count > rate / 3 && pcm.samples.count < rate * 30)
            precondition(pcm.samples.allSatisfy(\.isFinite) && (pcm.samples.map(abs).max() ?? 0) > 0.001)
            cases.append(["case": lang, "sampleRate": rate, "samples": pcm.samples.count,
                          "durationSeconds": Double(pcm.samples.count) / Double(rate), "elapsedSeconds": Date().timeIntervalSince(start)])
        }
        for (text, lang, speed) in [("Bonjour", "fr", Float(1)), ("  ", "en", 1),
                                    (String(repeating: "a", count: 2001), "en", 1), ("Hello", "en", Float.nan)] {
            do { _ = try await render(synth, text: text, language: lang, speed: speed); fatalError("invalid request accepted") }
            catch { cases.append(["case": "rejected-\(lang)-\(text.count)-\(speed)", "passed": true]) }
        }
        let latest: PiperPCM = try await withCheckedThrowingContinuation { continuation in
            synth.synthesize(text: "Old activity", language: "en") { _ in fatalError("stale completion") }
            synth.synthesize(text: "Hola. Buenos días.", language: "es") { continuation.resume(with: $0) }
        }
        precondition(latest.sampleRate == 16000)
        cases.append(["case": "stale-completion-suppressed", "passed": true])
        synth.synthesize(text: "Cancel me", language: "en") { _ in fatalError("cancelled completion") }
        synth.cancel()
        try await Task.sleep(nanoseconds: 500_000_000)
        cases.append(["case": "cancel", "passed": true])
        let missing = PiperSynthesizer(resourceRoot: root.appendingPathComponent("missing"))
        let ready: Bool = await withCheckedContinuation { continuation in
            missing.prepare(language: "en") { continuation.resume(returning: $0) }
        }
        precondition(!ready)
        cases.append(["case": "missing-model", "passed": true])
        print(String(data: try JSONSerialization.data(withJSONObject: cases, options: [.prettyPrinted, .sortedKeys]), encoding: .utf8)!)
    }
}
