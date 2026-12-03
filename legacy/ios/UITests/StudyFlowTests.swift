import XCTest

final class StudyFlowTests: XCTestCase {
    func testSpanishLessonKeepsAnUnsubmittedAnswerAfterRelaunch() {
        let app = XCUIApplication()
        app.launchEnvironment["ACCLIVITAS_UI_TEST_ID"] = UUID().uuidString
        app.launch()

        let languages = app.tabBars.buttons["Idiomas"]
        XCTAssertTrue(languages.waitForExistence(timeout: 15))
        languages.tap()
        app.buttons["catalog.language"].tap()
        app.buttons["Espanhol"].tap()
        app.tabBars.buttons["Hoje"].tap()
        app.buttons["study.start"].tap()
        app.buttons["Só estudar"].tap()

        let firstOption = app.buttons["study.answer.0"]
        XCTAssertTrue(firstOption.waitForExistence(timeout: 8))
        firstOption.tap()
        tap(app.buttons["study.check"], in: app)
        let next = app.buttons["study.next"]
        XCTAssertTrue(next.waitForExistence(timeout: 8))
        tap(next, in: app)
        let listeningOption = app.buttons["study.answer.1"]
        XCTAssertTrue(listeningOption.waitForExistence(timeout: 8))
        tap(listeningOption, in: app)
        XCTAssertTrue(app.buttons["study.check"].isEnabled)

        app.terminate()
        app.launch()
        let resume = app.buttons["study.resume"]
        XCTAssertTrue(resume.waitForExistence(timeout: 15))
        resume.tap()
        let check = app.buttons["study.check"]
        XCTAssertTrue(check.waitForExistence(timeout: 8))
        XCTAssertTrue(check.isEnabled)
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        for _ in 0..<4 where !element.isHittable { app.swipeUp() }
        XCTAssertTrue(element.isHittable, file: file, line: line)
        element.tap()
    }
}
