# Phone-only sign-up and login

## Current status

The shared mobile UI and login/sign-up ViewModels support a phone-only flow for
customers and service providers. **Real SMS authentication is not connected.**
`AuthRepository.requestPhoneCode` and `authenticateWithPhone` deliberately return
`UNAVAILABLE` until the backend provides public phone authentication endpoints.
The application stays on phone entry and suggests email or Google; it does not
pretend a code was sent, create a session, or navigate to setup/home.

The published API was inspected on 2026-11-18. These existing endpoints cannot
implement phone-only authentication:

- `POST /api/v1/me/contact-verification/phone/otp` requires an existing Bearer
  session and returns challenge/expiry/cooldown metadata, not credentials.
- `POST /api/v1/me/contact-verification/phone/otp/verify` also requires a Bearer
  session and returns contact verification flags, not credentials.

Their documented 202 response means gateway queue acceptance, not SMS delivery.
Their five-minute expiry, five attempts, and one-time use belong to authenticated
contact verification; the future login/signup contract must define its policies.

## Backend work needed

Supply public endpoints and their documented request/response/error schemas for:

1. Requesting an SMS challenge using an E.164 phone, login/signup intent, and a
   customer/service-provider role for signup. Login must use the existing account's
   role. Bind the verified phone, intent, and selected role to the server challenge.
2. Verifying the challenge and six-digit code, then returning the same Lenny
   `AuthResponse` used by email/Google authentication. The server creates the
   selected account on successful signup or authenticates the existing account.

Implement those calls in `AuthRepositoryImpl` through `Service`, using the actual
contract rather than guessing endpoint paths. Map challenge ID and absolute
expiry/resend timestamps into `PhoneAuthChallenge`. Map rate-limit retry times into
`PhoneCodeResult.Failed.retryAtMillis` when available. Map duplicate contact,
missing/restricted account, invalid/expired/locked code, network, gateway, and
unexpected failures into `PhoneAuthError`.

Persist the returned Lenny session through `SessionManager` before returning
`PhoneAuthenticationResult.Authenticated`; reject restricted accounts before
persistence. No Firebase login, local fake verification, new storage keys, or
client-created account roles are needed.

## Mobile behavior

- Existing typed phone navigation preserves signup/login intent and signup role.
  Phone entry and OTP share one route and ViewModel; codes/challenges/tokens are
  not passed through navigation arguments. Existing app navigation resolves setup
  or home from the authenticated backend account.
- `LoginViewModel` and `SignUpViewModel` own the same `PhoneAuthController` state
  machine, exposing immutable lifecycle-collected state and a single-use success
  channel. Email/Google requests are locked while a phone operation runs.
- Accept Ethiopian local/national/international phone input, including formatted
  paste. Overlong input is rejected rather than truncated into another number.
- Show OTP only after a successful challenge response. Disable duplicate actions
  while requesting/verifying. Use absolute backend deadlines for resend/expiry,
  retain the previous challenge after a failed resend, and clear OTP on verification
  completion/failure. Changing the number clears the challenge.
- English and Amharic resources cover loading and error states. Leaving the route
  clears its in-memory ViewModel. After process death, request a fresh challenge.

## Files changed for this work

- `auth/domain/model/PhoneAuthModels.kt`, `auth/domain/validation/PhoneNumberValidation.kt`,
  and `auth/domain/repository/AuthRepository.kt`.
- `auth/presentation/phone/PhoneAuthController.kt`, `PhoneAuthState.kt`,
  `PhoneAuthErrorMessage.kt`, `PhoneAuthenticationScreen.kt`, `PhoneNumberScreen.kt`,
  `PhoneNumberState.kt`, and `PhoneNumberViewModel.kt`.
- `auth/presentation/login/LoginState.kt`, `LoginViewModel.kt`,
  `auth/presentation/signup/SignUpState.kt`, and `SignUpViewModel.kt`.
- `auth/presentation/verification/VerifyCodeScreen.kt`, `auth/AuthScreen.kt`,
  `auth/Flow.kt`, and `navigation/authNavigation/AuthNavigation.kt`.
- `composeResources/values/phone_auth_strings.xml` and
  `composeResources/values-am/phone_auth_strings.xml`.
- `commonTest/kotlin/org/lenny/project/auth/PhoneAuthTest.kt`.
- `home/ProviderHomeScreen.kt`: one missing existing `LogoutButton` import to
  unblock compilation; no dashboard behavior changes.

Kotlin source paths above are relative to
`shared/src/commonMain/kotlin/org/lenny/project` unless otherwise indicated.

## Verification

Verified on 2026-11-18: common metadata compilation and the Android debug APK
build passed. All 105 Android host tests passed (25 suites, zero failures/errors),
including 11 `PhoneAuthTest` cases. Scoped `git diff --check`, new resource XML
parsing, and common-source platform-import checks passed. iOS device/simulator
behavior has not been tested.

The current Android KMP library plugin does not expose `:shared:assembleDebug`;
`:androidApp:assembleDebug` compiles/packages the shared Android code instead.
Use the wrapper from the repository root:

```
.\gradlew.bat :shared:compileCommonMainKotlinMetadata :androidApp:assembleDebug :shared:testAndroidHostTest
```

`PhoneAuthTest` exercises both signup roles, role-free login, normalization,
validation, unavailable delivery, absolute cooldown/expiry, rate limiting,
single-use success, restricted accounts, duplicate submission locks, cancellation,
and number changes through a test repository. These tests do not prove server
support, SMS delivery, or real account creation. Real SMS/login/signup/session
restoration and Android/iOS device checks remain pending the new endpoints.
