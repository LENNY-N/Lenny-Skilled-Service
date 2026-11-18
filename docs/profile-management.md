# Profile management

Customer and provider profile management lives in `shared/.../profile` and is independent of onboarding ViewModels, setup progress keys, and verification completion navigation.

## State and persistence

- `CustomerProfileViewModel` and `ProviderProfileViewModel` own the loaded profile and editable draft. Content composables emit draft events; screens collect state with lifecycle awareness.
- Save validates the complete draft, disables duplicate submissions, and sends a complete PUT through the existing authenticated `Service`. Read-only contacts and fields absent from the edit form are retained from the loaded profile. A confirmed response becomes the new baseline. Failed saves retain edits.
- State survives ordinary Android configuration changes through the navigation destination's ViewModel. Unsaved changes are not persisted across process termination. Reopening a destroyed destination reloads the backend.
- Home-tab, logout, and system-back navigation share a discard guard. Navigation waits while a write is running. Existing application logout/session handling remains responsible for clearing authentication.

## Responsibilities

| Operation | Endpoint |
| --- | --- |
| Customer profile | GET/PUT `/api/v1/customers/me/profile` |
| Provider profile | GET/PUT `/api/v1/providers/me/profile` |
| Customer service-area choices | GET `/api/v1/districts` |
| Provider category catalog | GET `/api/v1/categories` |
| Selected provider categories | GET/PUT `/api/v1/providers/me/categories` |
| Weekly availability | GET/PUT `/api/v1/providers/me/availability` |
| Account preferences | GET/PUT `/api/v1/me/preferences` |
| Verification status/evidence metadata | GET `/api/v1/{customers,providers}/me/verification` |
| Verification submission | POST `/api/v1/{customers,providers}/me/verification/submissions` |
| Owned evidence download | GET `/api/v1/verifications/evidence/{id}/content` |

Transport fields were checked against the live `/v3/api-docs` on 2026-11-18. Existing profile DTOs and domain models are reused without coupling editing to setup repositories. `profileModule` registers the three repository contracts and two ViewModels once in shared Koin initialization.

`ProfileAccountController` is owned by each role's ViewModel and shares its coroutine scope. Preferences, categories, availability, and verification have independent loading/error/save state. Failure in one section does not discard a different section's draft or repeat its successful write. Category selection uses IDs; working-hour validation rejects malformed times, reversed ranges, and overlapping intervals.

Customer service areas retain their IDs and display names. Email and phone remain read-only. Provider PUT preserves pricing and portfolio summaries; category IDs and working hours are never serialized into it. Projects per year has no corresponding API field and stays read-only. Ratings and job counts are not fabricated.

Preferences preserve the three notification flags independently. Account language accepts `EN`/`AM`; changing it saves the backend preference and does not change device/app locale.

Verification status is backend-owned. The client conservatively allows submissions only in `NOT_SUBMITTED`, `UNVERIFIED`, or `REJECTED`, and leaves other/unknown states read-only because OpenAPI does not enumerate allowed transitions. The backend remains authoritative. Evidence uploads accept PDF/JPEG/PNG up to 5 MB, using multipart metadata and the existing session-authenticated service. Downloaded evidence is exported through the native file saver, without putting access tokens into URLs.

## Remaining platform/API limits

- The verified contract has no profile-photo, CV, or portfolio-file upload endpoint. These existing actions retain an unavailable message.
- Confirm backend verification-state transition rules before broadening the conservative resubmission policy.
- Host tests cover draft retention, duplicate saves, complete PUT bodies, independent section failures, saved-profile reload, overlapping schedules, protected evidence downloads, and account mismatch handling.
- Live authenticated round trips, native document picker/saver behavior, discard dialogs, and configuration changes need device testing. iOS framework/build and simulator checks require macOS; this workspace runs on Windows.
- The current Android KMP plugin exposes `:shared:assembleAndroidMain`, rather than the guide's older `:shared:assembleDebug` task. Verification uses `:shared:compileCommonMainKotlinMetadata :shared:assembleAndroidMain :androidApp:assembleDebug :shared:testAndroidHostTest`.
