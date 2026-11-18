# Session lifecycle

Preferences DataStore remains the persistent source of truth. Existing installations keep
the `auth_session` and `auth_user` JSON values in `session.preferences_pb`; there is no
storage migration or added encryption. Android `allowBackup` is now false.

## Startup and navigation

- A stored access token, refresh token and cached user establish optimistic authentication.
  Expiry is not checked locally and restoration does not call `/me` or `/refresh`.
- The root ViewModel caches DataStore session emissions in `StateFlow<SessionState>`.
  Clearing the stored session removes authenticated navigation and returns to login.
- Local role and setup progress choose the initial destination. Backend setup checks run
  after the authenticated content is available, with a separate progress indicator and
  retry message. A backend requirement for setup can then change the destination.
- Network/setup failures retain the saved session. A storage read failure has a retry path.

## Requests and refresh

`Service` installs one Ktor `HttpSend` interceptor. Protected service requests use
`requireSession()` rather than handling Authorization headers themselves. Public catalog,
login, registration, Google exchange and refresh requests are unmarked and receive no tokens.

On a protected request's 401, the interceptor shares one refresh operation between concurrent
requests. `/api/v1/auth/refresh` returning 200 replaces the tokens and cached user, then the
original request is retried once. A second 401 is returned without another refresh or logout.
Only a 401 from refresh clears the matching session. Timeouts, offline conditions, server
errors and invalid refresh payloads preserve it and surface a recoverable request failure.

Each login/logout changes an in-memory session revision. Refresh saves/clears conditionally
against its original revision and token, preventing a late response from restoring a logged-out
session or modifying another login. Cancelling one waiting request does not cancel shared refresh.
Profile-only updates retain the latest tokens under the session lock.

Logout remains local; backend revocation is not added. Production HTTP configuration retains
its 15-second request timeout and disabled redirects. Device-level Android/iOS checks remain
necessary for offline launch, process restart, setup transitions and session rejection.

## Files changed for this work

- `auth/core/session/`: `SessionState.kt`, `SessionManager.kt`, `SessionManagerImpl.kt`,
  `SecureTokenStorage.kt`, `SecureTokenStorageImpl.kt`.
- `auth/data/remote/`: `SessionAuth.kt`, `Service.kt`.
- `auth/data/repository/AuthRepositoryImpl.kt`: local-only restoration.
- `navigation/appNavigation/`: `AppNavigation.kt`, `AppNavigationUiState.kt`,
  `AppNavigationViewModel.kt`.
- `setup/presentation/providerprofile/ProviderSetupViewModel.kt`: user-only updates.
- `shared/src/commonMain/composeResources/values/session_strings.xml`.
- `androidApp/src/main/AndroidManifest.xml`.
- Tests: `SessionLifecycleTest.kt`, `SessionDataStoreTest.kt`, and the session fake in
  `CustomerSetupApiTest.kt`.

Kotlin paths above are relative to `shared/src/commonMain/kotlin/org/lenny/project/`;
test files are in their matching `commonTest` or `androidHostTest` source sets.

## Verification

Passed on Windows:

```powershell
.\gradlew.bat :shared:compileCommonMainKotlinMetadata :shared:testAndroidHostTest :androidApp:assembleDebug --offline --console=plain
```

All 55 host tests passed, including ten session lifecycle tests and a real Preferences
DataStore persistence/restart test. Coverage includes concurrent 401s, transient failures,
cancellation of one refresh waiter, logout/account changes during refresh, user-only updates,
automatic login navigation and nonblocking setup checks.

The shared Android library task in this build is `:shared:assembleAndroidMain`, rather than
the guide's `:shared:assembleDebug`. Standalone shared-library packaging also passed:

```powershell
.\gradlew.bat :shared:assembleAndroidMain --no-configuration-cache
```

iOS compilation and device testing require macOS.
