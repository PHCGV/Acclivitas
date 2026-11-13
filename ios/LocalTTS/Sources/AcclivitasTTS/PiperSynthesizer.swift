import Foundation
import CPiper

public enum PiperError: Error { case unavailable, invalidRequest, synthesisFailed }
public struct PiperPCM {
    public let samples: [Float]
    public let sampleRate: Int
}

/// Serial native access, one voice at a time; cancellation suppresses stale completions.
public final class PiperSynthesizer {
    private struct Voice: Decodable {
        let language: String, locale: String, id: String, directory: String, model: String
        let speaker: Int32
    }
    private let root: URL
    private let queue = DispatchQueue(label: "acclivitas.piper", qos: .userInitiated)
    private let lock = NSLock()
    private var generation: UInt = 0
    private var handle: OpaquePointer?
    private var voiceID: String?

    public init(resourceRoot: URL? = nil) {
        root = resourceRoot ?? Bundle.module.resourceURL!.appendingPathComponent("tts")
    }

    deinit { acclivitas_piper_destroy(handle) }

    public func cancel() {
        lock.lock(); defer { lock.unlock() }
        generation &+= 1
        acclivitas_piper_cancel(handle)
    }

    private func begin() -> UInt {
        cancel()
        lock.lock(); defer { lock.unlock() }
        return generation
    }
    private func isCurrent(_ request: UInt) -> Bool {
        lock.lock(); defer { lock.unlock() }
        return generation == request
    }

    private func load(language: String, locale: String?) throws -> Voice {
        let voices = try JSONDecoder().decode([Voice].self, from: Data(contentsOf: root.appendingPathComponent("catalog.json")))
        guard let voice = voices.first(where: { $0.language == language && $0.locale.lowercased() == locale?.lowercased() })
            ?? voices.first(where: { $0.language == language }) else { throw PiperError.unavailable }
        let dir = root.appendingPathComponent(voice.directory)
        let model = dir.appendingPathComponent(voice.model).path
        let tokens = dir.appendingPathComponent("tokens.txt").path
        let data = dir.appendingPathComponent("espeak-ng-data").path
        for file in [model, tokens, data + "/phontab"] {
            guard FileManager.default.fileExists(atPath: file) else { throw PiperError.unavailable }
        }
        if voiceID != voice.id {
            lock.lock()
            acclivitas_piper_destroy(handle); handle = nil; voiceID = nil
            lock.unlock()
            let created = acclivitas_piper_create(model, tokens, data)
            lock.lock(); handle = created; voiceID = created == nil ? nil : voice.id; lock.unlock()
            guard created != nil else { throw PiperError.unavailable }
        }
        return voice
    }

    public func prepare(language: String, locale: String? = nil, completion: @escaping (Bool) -> Void) {
        let request = begin()
        queue.async {
            guard self.isCurrent(request) else { return }
            let ready = (try? self.load(language: language, locale: locale)) != nil
            DispatchQueue.main.async { if self.isCurrent(request) { completion(ready) } }
        }
    }

    public func synthesize(text: String, language: String, locale: String? = nil, speed: Float = 1,
                           completion: @escaping (Result<PiperPCM, Error>) -> Void) {
        let request = begin()
        queue.async {
            guard self.isCurrent(request) else { return }
            let result = Result<PiperPCM, Error> {
                guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
                      text.count <= 2000, speed.isFinite, (0.5...1.5).contains(speed) else { throw PiperError.invalidRequest }
                let voice = try self.load(language: language, locale: locale)
                self.lock.lock()
                guard self.generation == request, let handle = self.handle else {
                    self.lock.unlock(); throw PiperError.unavailable
                }
                acclivitas_piper_reset(handle)
                self.lock.unlock()
                let output = acclivitas_piper_generate(handle, text, voice.speaker, speed)
                defer { acclivitas_audio_free(output) }
                guard let samples = output.samples, output.count > 0, output.sample_rate > 0 else { throw PiperError.synthesisFailed }
                return PiperPCM(samples: Array(UnsafeBufferPointer(start: samples, count: Int(output.count))), sampleRate: Int(output.sample_rate))
            }
            DispatchQueue.main.async { if self.isCurrent(request) { completion(result) } }
        }
    }
}
