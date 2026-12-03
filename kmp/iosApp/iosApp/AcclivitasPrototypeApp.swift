import SwiftUI

@main
struct AcclivitasPrototypeApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .environment(\.locale, Locale(identifier: "pt_BR"))
        }
    }
}
