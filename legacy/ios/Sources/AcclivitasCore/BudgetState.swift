import Foundation

public struct FocusWindow: Codable, Equatable, Sendable {
    public let startMinute: Int
    public let endMinute: Int

    public init?(startMinute: Int, endMinute: Int) {
        guard (0..<1440).contains(startMinute), (0..<1440).contains(endMinute),
              (endMinute - startMinute + 1440) % 1440 >= 15 else { return nil }
        self.startMinute = startMinute
        self.endMinute = endMinute
    }

    public func contains(_ date: Date, calendar: Calendar = .current) -> Bool {
        let minute = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        if startMinute < endMinute { return (startMinute..<endMinute).contains(minute) }
        return minute >= startMinute || minute < endMinute
    }
}

public struct BudgetState: Codable, Equatable, Sendable {
    public var day: String?
    public var baseMinutes = 30
    public var reachedMinutes = 0
    public var credits = 0
    public var monitorID: String?
    public var selection: Data?
    public var focus: FocusWindow?

    public init() {}

    public var isActive: Bool { monitorID != nil }
    public var allowance: Int { baseMinutes + credits * 5 }
    public var isExhausted: Bool { reachedMinutes >= allowance }

    @discardableResult
    public mutating func advance(to day: String) -> Bool {
        if let previous = self.day, day <= previous { return day == previous }
        self.day = day
        reachedMinutes = 0
        credits = 0
        return true
    }

    public mutating func recordThreshold(_ minutes: Int, day: String, monitorID: String) {
        guard self.monitorID == monitorID, (baseMinutes...baseMinutes + 30).contains(minutes),
              (minutes - baseMinutes).isMultiple(of: 5), advance(to: day) else { return }
        reachedMinutes = max(reachedMinutes, minutes)
    }

    public mutating func reward(score: Int, eligibleDay: String?) -> Int {
        guard isActive, (4...5).contains(score), credits < 6, let eligibleDay, eligibleDay == day else { return 0 }
        credits += 1
        return 5
    }
}
