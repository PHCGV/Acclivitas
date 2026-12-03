import AcclivitasCore
import DeviceActivity
import Foundation
import OSLog

final class ActivityMonitor: DeviceActivityMonitor {
    override func intervalDidStart(for activity: DeviceActivityName) {
        super.intervalDidStart(for: activity)
        receive(activity)
    }

    override func intervalDidEnd(for activity: DeviceActivityName) {
        super.intervalDidEnd(for: activity)
        receive(activity)
    }

    override func eventDidReachThreshold(
        _ event: DeviceActivityEvent.Name,
        activity: DeviceActivityName
    ) {
        super.eventDidReachThreshold(event, activity: activity)
        receive(activity, threshold: event)
    }

    private func receive(_ activity: DeviceActivityName, threshold: DeviceActivityEvent.Name? = nil) {
        do {
            let store = try StudyStore(url: ScreenTimeRuntime.databaseURL())
            try ScreenTimeRuntime.receive(activity, threshold: threshold, in: store, now: .now)
        } catch {
            Logger(subsystem: "Acclivitas", category: "TempoDeUso").error(
                "Não foi possível atualizar o bloqueio."
            )
        }
    }
}
