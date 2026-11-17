# Customer setup API update — 16 November 2026

## Contract comparison

Source: [live OpenAPI specification](https://lenny-mbqd.onrender.com/v3/api-docs), retrieved during this task.

| Area | Previous frontend | Confirmed backend / implemented behavior |
| --- | --- | --- |
| Districts | Hardcoded bole-medhanialem | Public GET /api/v1/districts; required string id/name/city. Live GET returned 11 districts. Use returned IDs and names. Stale saved selections require reselection. |
| Verification | Repository TODO; ViewModel unavailable placeholder | Bearer-authenticated POST /api/v1/customers/me/verification/submissions with multipart/form-data. JSON metadata contains evidence descriptors, and files contains binaries in matching list order. No prior evidence upload IDs are needed. |
| Evidence metadata | No DTO | evidence has 1–10 items; each descriptor requires type (2–100 characters) and identifier (at most 100). Existing single-document UI sends one descriptor, using identity-front as its label, and one file. |
| Confirmation | No submission | HTTP 200 is documented as pending review and returns VerificationResponse. Require a successful status and a returned submission with identified evidence before completing. This signals submission, not verification approval. |
| Customer profile | Existing PUT and fields | PUT /api/v1/customers/me/profile uses CustomerProfileRequest. Existing field names match. phone is required but nullable, so its null value must be serialized. Keep existing frontend method names. |
| Onboarding | Backend status plus local pending preference | Current schema separately exposes setupComplete, marketplaceEligible, requiredContactVerified, and verification status. Retain those distinctions and existing resume routes. |

## Behavior

- Districts load through the existing repository and ViewModel. Loading, empty responses and failures disable selection/continuation; retry reloads districts. A chosen district must exist in the returned options.
- Name remains manually entered. Auth-provided email remains hidden from re-entry; phone-auth users retain the existing setup email field. Existing Ethiopian phone normalization remains in place.
- Verification uses FileKit and Ktor in commonMain. Retain the existing PDF/JPG/JPEG/PNG and 5 MB frontend restrictions; the OpenAPI schema does not document a file-size limit.
- Loading blocks duplicate submission and skip actions. Cancellation propagates and clears loading. Invalid documents, validation failures, unavailable endpoints and server failures cannot produce successful completion.
- Backend-confirmed upload is retained in the ViewModel if preference cleanup fails, allowing a local retry without another upload. verificationSubmitted becomes true only after clearing the pending preference. Existing navigation observes that state and enters Customer Home.
- Do This Later only clears the pending preference and navigates. It makes no verification request.
- Confirmed profile creation is also retained during the current ViewModel lifetime so a later onboarding/preferences retry does not repeat the profile PUT.
- Existing Android/iOS Koin registrations, typed routes, navigation hosts, provider flow and Screen Catalog remain unchanged. Pre-existing DocumentPicker.kt and SetUpComponents.kt changes were not edited.

## Other API audit

- Login and refresh request fields match the inspected schemas. AuthResponse token/session fields and consumed AccountResponse/contact-verification fields match the existing DTOs; additional backend fields are already ignored by the configured JSON client.
- Provider onboarding still returns OnboardingStatusResponse; its consumed fields match ProviderOnboardingStatusResponse.
- Searches found no existing Ktor service calls in the home/provider mock UI for categories, availability, job posting, discovery, proposals or bookings to migrate. No new integrations for those mock features were added.
- Registration routes, expected response status and AuthResponse were inspected. The final attempt to inspect CustomerRegistrationRequest and RegistrationRequest schemas was blocked by repeated backend HTTP 502 responses; registration request compatibility is not fully verified.

## Files changed

- [Routes.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/auth/data/remote/Routes.kt): District and verification endpoint constants.
- [Service.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/auth/data/remote/Service.kt): Public district GET and authenticated multipart verification POST.
- [DistrictResponse.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/data/dto/DistrictResponse.kt): Exact district response fields: id, name, city.
- [CustomerVerificationDto.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/data/dto/CustomerVerificationDto.kt): Submission metadata and the response fields needed to confirm evidence.
- [CreateCustomerProfileRequest.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/data/dto/CreateCustomerProfileRequest.kt): Serialize the required nullable phone field even when null.
- [CustomerSetUpRepository.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/data/repository/CustomerSetUpRepository.kt): District retrieval in the existing repository interface.
- [CustomerSetUpRepositoryImpl.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/domain/repository/CustomerSetUpRepositoryImpl.kt): Map real districts; read FileKit documents; validate and submit evidence; reject failed or unconfirmed responses.
- [CustomerVerification.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/domain/model/CustomerVerification.kt): Controlled verification failure reasons; retain the existing submission model.
- [CustomerProfileSetupViewModel.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/presentation/customerprofile/CustomerProfileSetupViewModel.kt): District loading/retry/selection, repository submission, loading/cancellation/error handling, pending preference cleanup, duplicate guards, and reuse of confirmed profile/upload results on local retries.
- [IdentitySection.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/kotlin/org/lenny/project/setup/components/IdentitySection.kt): Replace hardcoded districts with state options and loading/empty/retry UI; preserve DistrictPicker.
- [customer_setup_strings.xml](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonMain/composeResources/values/customer_setup_strings.xml): New district and submission status/error resources.
- [CustomerSetupApiTest.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/commonTest/kotlin/org/lenny/project/setup/CustomerSetupApiTest.kt): Public district mapping, multipart wire format, retry and skip tests.
- [CustomerVerificationRepositoryTest.kt](C:/Users/mekon/Downloads/Lenny/Lenny/shared/src/androidHostTest/kotlin/org/lenny/project/setup/CustomerVerificationRepositoryTest.kt): FileKit submission, server confirmation, validation/unavailable errors, cancellation, and completion ordering tests.

## Verification

- Passed: .\gradlew.bat :shared:compileCommonMainKotlinMetadata
- Passed: .\gradlew.bat :androidApp:assembleDebug (also compiles the shared Android target).
- Passed: .\gradlew.bat :shared:testAndroidHostTest — 10 tests, zero failures, including eight new setup tests.
- Passed: git diff --check.
- Live public district request succeeded and returned 11 districts.
- Shared production changes use common FileKit/Ktor APIs; platform-specific test code is confined to androidHostTest.
- iOS compilation/simulator execution is unavailable on this Windows host. Existing CategoryPicker/DistrictPicker deprecation warnings remain.

## Remaining verification and backend questions

- Authenticated profile creation, real verification submission and device navigation/restart behavior were not exercised against a customer account. Request shape, repository outcomes and success/skip state transitions were tested with Ktor MockEngine, including actual temporary FileKit files on the Android host.
- OpenAPI exposes requiredContactVerified but does not define the exact contact-verification calculation. The frontend continues to respect backend setupComplete without making optional ID verification a new local requirement.
- The profile endpoint says email must match the authenticated account. How a phone-only account first acquires that matching email is not described by this endpoint; no account-email mutation flow was invented.
- Registration request-schema audit needs repeating when the backend recovers from its observed 502 responses.
