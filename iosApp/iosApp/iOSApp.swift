import SwiftUI
import GoogleSignIn

@main
struct iOSApp: App {
    init() { configureLennyGoogleSignIn() }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in _ = GIDSignIn.sharedInstance.handle(url) }
        }
    }
}