import SwiftUI
import UIKit
import SharedUI

/// Hosts the shared Compose Multiplatform UI (the same screens as the Android app).
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            // Compose draws its own background and handles safe areas and the keyboard.
            .ignoresSafeArea()
            // Light status bar text over the dark app.
            .preferredColorScheme(.dark)
    }
}
