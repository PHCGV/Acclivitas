import Shared
import SwiftUI
import UIKit

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        ComposeView()
            .ignoresSafeArea()
            .onAppear {
                MainViewControllerKt.updateIosMotion(reducedMotion: UIAccessibility.isReduceMotionEnabled)
                MainViewControllerKt.onIosForegroundActive()
            }
            .onChange(of: scenePhase) { _, newPhase in
                if newPhase == .active {
                    MainViewControllerKt.updateIosMotion(reducedMotion: UIAccessibility.isReduceMotionEnabled)
                    MainViewControllerKt.onIosForegroundActive()
                } else {
                    MainViewControllerKt.onIosBackgroundInactive()
                }
            }
            .onReceive(NotificationCenter.default.publisher(for: UIAccessibility.reduceMotionStatusDidChangeNotification)) { _ in
                MainViewControllerKt.updateIosMotion(reducedMotion: UIAccessibility.isReduceMotionEnabled)
            }
    }
}
