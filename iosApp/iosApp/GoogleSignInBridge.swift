import GoogleSignIn
import Shared
import UIKit

func configureLennyGoogleSignIn() {
    var running = false
    IosGoogleSignInBridge.shared.launch = { completion in
        DispatchQueue.main.async {
            guard !running else {
                _ = completion(nil, "sdk")
                return
            }
            running = true
            func finish(_ token: String?, _ error: String?) {
                running = false
                _ = completion(token, error)
            }
            let info = Bundle.main.infoDictionary ?? [:]
            guard let clientID = info["GIDClientID"] as? String,
                  let serverID = info["GIDServerClientID"] as? String,
                  clientID.hasSuffix(".apps.googleusercontent.com"),
                  serverID.hasSuffix(".apps.googleusercontent.com"),
                  let urlTypes = info["CFBundleURLTypes"] as? [[String: Any]],
                  urlTypes.contains(where: {
                      ($0["CFBundleURLSchemes"] as? [String])?.contains(
                          clientID.split(separator: ".").reversed().joined(separator: ".")
                      ) == true
                  }) else {
                finish(nil, "configuration")
                return
            }
            let scene = UIApplication.shared.connectedScenes
                .compactMap { $0 as? UIWindowScene }
                .first { $0.activationState == .foregroundActive }
            guard var presenter = scene?.windows.first(where: { $0.isKeyWindow })?.rootViewController else {
                finish(nil, "sdk")
                return
            }
            while let presented = presenter.presentedViewController { presenter = presented }
            GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID, serverClientID: serverID)
            GIDSignIn.sharedInstance.signIn(withPresenting: presenter) { result, error in
                DispatchQueue.main.async {
                    if let error = error as NSError? {
                        if error.domain == kGIDSignInErrorDomain && error.code == GIDSignInError.Code.canceled.rawValue{
                            finish(nil, nil)
                        } else { finish(nil, "sdk") }
                    } else if let token = result?.user.idToken?.tokenString, !token.isEmpty {
                        finish(token, nil)
                    } else { finish(nil, "missing_token") }
                }
            }
        }
//        return KotlinUnit.shared
    }
}
