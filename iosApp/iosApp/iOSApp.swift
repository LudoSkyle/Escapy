import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        // Firebase first, when its file is in the app; then Koin, which reads whether it started
        FirebaseStarterKt.startFirebase()
        KoinInitializerKt.doInitKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                // The link of a game, through the scheme of the app; otherwise the answer of the
                // sign-in of Google, which comes back through its own scheme
                .onOpenURL { url in
                    if url.scheme == "escapy" {
                        _ = OpenedGameLinksKt.openGameLink(url: url.absoluteString)
                    } else {
                        _ = GoogleSignInLauncher_iosKt.handleGoogleSignInUrl(url: url)
                    }
                }
        }
    }
}
