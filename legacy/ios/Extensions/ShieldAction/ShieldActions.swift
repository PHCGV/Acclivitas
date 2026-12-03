import ManagedSettings

final class ShieldActions: ShieldActionDelegate {
    override func handle(
        action: ShieldAction,
        for application: ApplicationToken,
        completionHandler: @escaping (ShieldActionResponse) -> Void
    ) {
        if #available(iOS 26.5, *), action == .primaryButtonPressed {
            completionHandler(.openParentalControlsApp)
        } else {
            completionHandler(.close)
        }
    }
}
