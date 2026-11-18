# Google Sign-In

The existing authentication-method screen launches native Google authentication. Android uses Credential Manager; iOS calls the Swift GoogleSignIn SDK through an iosMain bridge. The launcher returns only an ID token. Existing login/signup ViewModels exchange it through AuthRepository and Service for Lenny credentials. SessionManager persists the Lenny session before success is emitted. No Google token is placed in StateFlow, navigation arguments, or Lenny session storage.

## Configuration

The supplied public Web and iOS client IDs are configured in gradle.properties and Config.xcconfig. No client secret is present. Android OAuth registration ID is not used as the server audience.

Android: set `GOOGLE_WEB_CLIENT_ID=your-web-client.apps.googleusercontent.com` in your user Gradle properties (`~/.gradle/gradle.properties`), or use `-PGOOGLE_WEB_CLIENT_ID=...` at build time. The environment variable is a fallback only when no Gradle property is defined. It is packaged as application metadata and read by the Android launcher. Rebuild after changing it. No OAuth client secret is used.

Confirm the Android OAuth client package is `org.lenny.project` and includes the signing certificate used by the installed build. Debug SHA-1 from this checkout's signingReport:

`0A:0A:68:D6:53:E3:27:CE:F6:60:75:CD:B3:78:1F:B1:13:D4:56:9B`

Release signing is not configured in this checkout; register the release / Play App Signing certificate separately when available.

iOS: create the ignored `iosApp/Configuration/Google.local.xcconfig` with:

```text
GOOGLE_WEB_CLIENT_ID=your-web-client.apps.googleusercontent.com
GOOGLE_IOS_CLIENT_ID=your-ios-client.apps.googleusercontent.com
GOOGLE_IOS_REVERSED_CLIENT_ID=com.googleusercontent.apps.your-ios-client
```

Alternatively supply these build settings in CI. The Web ID must match Android and the backend's trusted audience. The iOS ID and reversed URL scheme must belong to bundle `org.lenny.project.Lenny`. Debug and Release inherit Config.xcconfig; CI can override per configuration. The bridge validates the configured URL scheme before calling the SDK.

GoogleSignIn 10.1.0 is linked through Swift Package Manager in the existing Xcode application target. Resolve packages and build `iosApp/iosApp.xcodeproj` on macOS with Xcode supporting Swift tools 6.0. Kotlin uses the existing direct Shared.framework integration. Startup registers the bridge, and SwiftUI onOpenURL forwards the redirect to Google. No Firebase Authentication is used by this feature.

## Backend contract

Verified against `https://lenny-mbqd.onrender.com/v3/api-docs` on 2026-11-17:

- POST `/api/v1/auth/google` returns AuthResponse (same fields used by LoginResponse).
- Only idToken is required. phone and requestedRole are nullable and optional.
- requestedRole supports CUSTOMER, SERVICE_PROVIDER, ADMIN. Mobile signup sends only CUSTOMER or SERVICE_PROVIDER; login omits role. Mobile never requests ADMIN.
- Phone is omitted. Google display name is not read. Existing customer setup starts with a blank name and uses the authenticated email.
- Returned backend account roles remain authoritative. Restricted accounts do not produce a saved successful Google session.

The existing customer resolver's temporary onboarding bypass was removed: backend setupComplete now determines whether profile setup is needed. After setup, CustomerSetupPreferences still decides whether the optional ID step is pending. No Google-specific destination or settings key is added.

A picker success does not prove backend authentication. If the backend rejects a real Google token, check sanitized HTTP status/error information and the backend's trusted Web client audience. This checkout has no access to backend configuration; no audience mismatch has been demonstrated. Never weaken signature, issuer, audience, or expiration validation. No token or raw response logging was added.

## Validation and remaining manual checks

Verified build commands (2026-11-17):

- `:shared:compileCommonMainKotlinMetadata` passed.
- `:androidApp:assembleDebug` passed.
- `:shared:testAndroidHostTest` passed: 42 tests, zero failures.
- `:shared:compileKotlinIosSimulatorArm64` passed: Kotlin/Native compilation only, no Swift compilation or application linking.
- `:androidApp:signingReport` passed.
- `git diff --check` passed.

Build log: `build/google-sign-in/configured-check.log` (ignored build artifact).

 GoogleAuthTest covers request omission, backend Lenny-token persistence, blank input, storage failure, cancellation, and duplicate callbacks. GoogleCustomerNavigationTest covers incomplete setup, optional pending ID upload, and completed customer routing.

The configured APK was installed successfully on the connected Samsung SM-A526U1 and MainActivity launched. The unlocked foreground app remained on "Restoring your session..."; crash-only AndroidRuntime logs showed no exception. The saved session was preserved. This blocks reaching the Google picker on that device; the cause has not been established. Native Google picker success, real backend exchange, real-device persistence/restart, and authenticated customer/provider navigation have not been verified. Public IDs are configured, but backend audience acceptance remains unverified. On iOS, resolve packages, compile Shared and Swift, verify the exported bridge signature, and test callback redirects on simulator/device. This Windows host cannot verify an Xcode build.

Existing refresh/session restoration and logout behavior are preserved. Pre-existing logout clears local Lenny credentials; it does not currently call the backend logout endpoint. Server-side refresh-token revocation is a pre-existing limitation, not a verified part of this implementation.

## Files

- `gradle.properties`: supplied public Web OAuth ID (replaceable per build).
- `gradle/libs.versions.toml`: Credential Manager 1.6.0 and Google ID 1.2.1.
- `shared/build.gradle.kts`: Android-only Credential Manager dependencies.
- `androidApp/build.gradle.kts`, `androidApp/src/main/AndroidManifest.xml`: configurable Web ID metadata.
- `auth/data/dto/GoogleAuthRequest.kt`, `auth/data/remote/Routes.kt`, `auth/data/remote/Service.kt`: shared backend request and endpoint.
- `auth/domain/repository/AuthRepository.kt`, `auth/data/repository/AuthRepositoryImpl.kt`: typed exchange and session persistence.
- `auth/presentation/google/GoogleSignInLauncher.kt`, `GoogleSignInEvent.kt`: common platform contract, errors, and events.
- Android/iosMain `auth/presentation/google/GoogleSignInLauncher.*.kt`: native launcher implementations and iOS bridge export.
- `auth/presentation/login/LoginState.kt`, `LoginViewModel.kt`, `auth/presentation/signup/SignUpState.kt`, `SignUpViewModel.kt`: existing state/events and backend exchange handling.
- `auth/presentation/method/AuthMethodScreen.kt`, `auth/components/AuthComponent.kt`, `composeResources/values/google_strings.xml`: existing button wiring, disabled interactions, progress, and localized errors.
- `navigation/authNavigation/AuthNavigation.kt`: reuse existing completion callback and selected signup role.
- `navigation/appNavigation/AppNavigationViewModel.kt`: restore authoritative customer onboarding resolution.
- `catalog/CatalogSignUpPreview.kt`: preserve preview repository compatibility; Google cannot simulate success.
- `iosApp/Configuration/Config.xcconfig`, `iosApp/iosApp/Info.plist`, `iosApp/iosApp.xcodeproj/project.pbxproj`: configurable IDs, URL scheme, exact bundle ID, and Swift package.
- `shared/src/iosMain/kotlin/org/lenny/project/MainViewController.kt`: fix existing App signature mismatch and initialize Koin with the configured backend URL.
- `iosApp/iosApp/GoogleSignInBridge.swift`, `iOSApp.swift`: native SDK presentation, cancellation, token callback, startup registration, and redirect handling.
- `.gitignore`: ignore local iOS OAuth configuration.
- `auth/GoogleAuthTest.kt`, `setup/GoogleCustomerNavigationTest.kt`: new host tests.
- `home/LogoutTest.kt`, `setup/ProviderSetupNavigationTest.kt`: update existing test doubles and customer onboarding fixture.
- `docs/google-sign-in.md`: setup instructions, verified contract, file inventory, and limitations.

Kotlin source paths above are relative to shared/src/commonMain/kotlin/org/lenny/project unless a source set or test is specified. Existing user edits in setup/components/SetUpComponents.kt and setup/document/DocumentPicker.kt were preserved.

Official references: https://developer.android.com/jetpack/androidx/releases/credentials ; https://developers.google.com/identity/android-credential-manager/releases ; https://github.com/google/GoogleSignIn-iOS/releases ; https://developers.google.com/identity/sign-in/ios/sign-in

## Troubleshooting GoogleAuth failures

`UNEXPECTED_ERROR` alone does not identify a backend audience mismatch. GoogleAuth diagnostics now emit HTTP status, a UUID-shaped backend request ID when provided, and a fixed failure stage (`backend_request`, `response_decode`, `user_mapping`, `session_save`, or `backend_error_response`) with only the exception class. No raw response bodies, exception messages, Google token claims, or account fields are logged. GoogleLogin result logging prints only the result class to prevent accidental user/session output.

Reproduce using the latest debug build and inspect only `GoogleAuth:` lines. `backend_rejected` indicates an HTTP error; correlate its request ID with backend logs. A failure at `response_decode` or `user_mapping` requires checking the response contract. `session_save` indicates local persistence failed. These diagnostics do not bypass token validation or change the authentication error UI.

Diagnostic follow-up verification: Android APK and common metadata compilation passed. All five GoogleAuthTest cases passed. Full host run: 44 tests, one failure in GoogleCustomerNavigationTest because the current local AppNavigationViewModel comments out the incomplete-profile route. That user change was preserved. Diagnostic build log: build/google-sign-in/diagnostics-check.log.
