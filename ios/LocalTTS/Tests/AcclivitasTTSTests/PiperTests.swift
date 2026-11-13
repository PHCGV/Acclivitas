import XCTest
@testable import AcclivitasTTS

final class PiperTests: XCTestCase {
    func render(_ text: String, language: String, speed: Float = 1) throws -> PiperPCM {
        let synthesizer = PiperSynthesizer()
        let done = expectation(description: "offline synthesis")
        var result: Result<PiperPCM, Error>?
        synthesizer.synthesize(text: text, language: language, speed: speed) { result = $0; done.fulfill() }
        wait(for: [done], timeout: 60)
        withExtendedLifetime(synthesizer) {}
        return try XCTUnwrap(result).get()
    }

    func testEnglishAndSpanishProduceRealFiniteAudiblePCM() throws {
        for (language, text, rate) in [("en", "I would like a cup of water, please.", 22050),
                                       ("es", "¿Dónde está la estación? Quiero un café, por favor.", 16000)] {
            let pcm = try render(text, language: language)
            XCTAssertEqual(pcm.sampleRate, rate)
            XCTAssertGreaterThan(pcm.samples.count, rate / 3)
            XCTAssertLessThan(pcm.samples.count, rate * 30)
            XCTAssertTrue(pcm.samples.allSatisfy(\.isFinite))
            XCTAssertGreaterThan(pcm.samples.map(abs).max() ?? 0, 0.001)
        }
    }

    func testUnsupportedLanguageDoesNotSilentlyUseEnglish() {
        XCTAssertThrowsError(try render("Bonjour", language: "fr"))
    }

    func testEmptyOversizedAndNonfiniteSpeedAreRejected() {
        XCTAssertThrowsError(try render("  ", language: "en"))
        XCTAssertThrowsError(try render(String(repeating: "a", count: 2001), language: "en"))
        XCTAssertThrowsError(try render("Hello", language: "en", speed: .nan))
    }

    func testMissingModelReportsUnavailable() {
        let synth = PiperSynthesizer(resourceRoot: URL(fileURLWithPath: "/missing-acclivitas-models"))
        let done = expectation(description: "unavailable")
        synth.prepare(language: "en") { ready in XCTAssertFalse(ready); done.fulfill() }
        wait(for: [done], timeout: 5)
        withExtendedLifetime(synth) {}
    }

    func testNewRequestSuppressesPreviousActivityCompletion() {
        let synth = PiperSynthesizer()
        let done = expectation(description: "latest activity")
        synth.synthesize(text: "Old activity", language: "en") { _ in XCTFail("stale completion") }
        synth.synthesize(text: "Hola. Buenos días.", language: "es") { result in
            XCTAssertNoThrow(try result.get()); done.fulfill()
        }
        wait(for: [done], timeout: 60)
        withExtendedLifetime(synth) {}
    }

    func testCancelSuppressesQueuedCompletion() {
        let synth = PiperSynthesizer()
        let done = expectation(description: "cancelled")
        done.isInverted = true
        synth.synthesize(text: "Cancelled activity.", language: "en") { _ in done.fulfill() }
        synth.cancel()
        wait(for: [done], timeout: 0.5)
        withExtendedLifetime(synth) {}
    }
}
