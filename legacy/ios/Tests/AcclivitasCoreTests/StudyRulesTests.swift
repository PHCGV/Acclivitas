import Foundation
import XCTest
@testable import AcclivitasCore

final class StudyRulesTests: XCTestCase {
    private var utc: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0)!
        return calendar
    }

    func testAndroidCourseAssetsPreserveAllUnitsAndKeys() throws {
        let repository = (0..<4).reduce(URL(fileURLWithPath: #filePath)) { url, _ in
            url.deletingLastPathComponent()
        }
        let directory = repository.appendingPathComponent("android/app/src/main/assets/course")
        let catalog = try Catalog.load(directory: directory)
        XCTAssertEqual(catalog.courses.count, 5)
        var allItems: [String] = []
        for course in catalog.courses {
            XCTAssertEqual(Level.allCases.map { course.units(at: $0).count }, [12, 12, 24, 24])
            for unit in course.units {
                XCTAssertEqual(unit.steps.count, 5)
                XCTAssertTrue(unit.steps[4].isCheckpoint)
                for (position, step) in unit.steps.enumerated() {
                    XCTAssertEqual(step.id, "\(unit.id):\(position)")
                    XCTAssertEqual(step.items.count, 5)
                    for item in step.items {
                        let answer = item.correctIndex.map(Answer.choice) ?? .text(item.accepted[0])
                        XCTAssertEqual(item.evaluate(answer), true, item.id)
                        allItems.append(item.id)
                    }
                }
            }
        }
        XCTAssertEqual(allItems.count, 9_000)
        XCTAssertEqual(Set(allItems).count, allItems.count)
        let english = try XCTUnwrap(catalog.course(.english))
        XCTAssertEqual(english.stages(at: .a1).first?.items.first?.id, "course:en-a1-01:0")
        XCTAssertEqual(catalog.course(.french)?.units.first?.id, "fr-a1-p01")
        XCTAssertEqual(catalog.course(.italian)?.units.first?.id, "it-a1-p01")
        let spanish = try XCTUnwrap(catalog.course(.spanish))
        let first = try XCTUnwrap(spanish.stages(at: .a1).first)
        XCTAssertEqual(spanish.reviewItems(at: .a1, progress: [:], today: "1970-01-02"), first.items)
        let next = spanish.stages(at: .a1)[1].items[0]
        var progress = ReviewProgress()
        progress.record(correct: false, now: Date(timeIntervalSince1970: 0), calendar: utc)
        let review = spanish.reviewItems(at: .a1, progress: [next.id: progress], today: "1970-01-02")
        XCTAssertEqual(review.first, next)
        XCTAssertEqual(Set(review.map(\.id)).count, 5)
    }

    func testReviewIntervalsAndCalendarDays() {
        let start = Date(timeIntervalSince1970: 0)
        var review = ReviewProgress()
        for expected in ["1970-01-02", "1970-01-04", "1970-01-08", "1970-01-08"] {
            review.record(correct: true, now: start, calendar: utc)
            XCTAssertEqual(review.dueDay, expected)
        }
        review.record(correct: false, now: start, calendar: utc)
        XCTAssertEqual(review.streak, 0)
        XCTAssertEqual(review.dueDay, "1970-01-02")
    }

    func testAllowanceUsesActiveGenerationAndCapsCredits() {
        var state = BudgetState()
        state.monitorID = "current"
        XCTAssertTrue(state.advance(to: "2026-11-19"))
        state.recordThreshold(40, day: "2026-11-19", monitorID: "old")
        XCTAssertFalse(state.isExhausted)
        state.recordThreshold(30, day: "2026-11-19", monitorID: "current")
        XCTAssertTrue(state.isExhausted)
        XCTAssertEqual(state.reward(score: 3, eligibleDay: "2026-11-19"), 0)
        for _ in 0..<6 { XCTAssertEqual(state.reward(score: 4, eligibleDay: "2026-11-19"), 5) }
        XCTAssertEqual(state.reward(score: 5, eligibleDay: "2026-11-19"), 0)
        XCTAssertFalse(state.advance(to: "2026-11-18"))
        XCTAssertEqual(state.allowance, 60)
        XCTAssertTrue(state.advance(to: "2026-11-20"))
        XCTAssertEqual(state.allowance, 30)
        XCTAssertEqual(state.reachedMinutes, 0)
        XCTAssertEqual(state.reward(score: 5, eligibleDay: "2026-11-19"), 0)
    }

    func testFocusCrossesMidnightAndRespectsMinimumDuration() throws {
        XCTAssertNil(FocusWindow(startMinute: 0, endMinute: 14))
        let focus = try XCTUnwrap(FocusWindow(startMinute: 23 * 60, endMinute: 60))
        XCTAssertTrue(focus.contains(Date(timeIntervalSince1970: 0), calendar: utc))
        XCTAssertFalse(focus.contains(Date(timeIntervalSince1970: 3_600), calendar: utc))
    }
}
