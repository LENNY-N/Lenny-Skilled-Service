# Real setup integration — 18 November 2026

Customer and provider setup now use the existing backend verification and onboarding integrations. Mock completion can no longer grant setup success.

## Behavior

- Customer document submission calls the real multipart verification endpoint. Completion and Do This Later fetch onboarding status and require `setupComplete`; the contact verification value comes from that response.
- Provider submission uploads identity and supporting documents before checking onboarding completion. Skip checks onboarding without uploading. Local progress is cleared only after backend-confirmed completion.
- Provider mock completion methods, model flags, preference reads/writes, navigation overrides, and mock submission text were removed. Previously stored mock completion keys are ignored.
- Confirmed uploads are retained within the current ViewModel so onboarding or local preference failures can be retried without uploading the same documents again. Provider document changes require a new upload.
- Provider files are checked again for supported formats and the existing 5 MB limit when preparing uploads.
- Customer verification errors carry string resource references; the composable resolves localized text. Error paths can therefore be tested without an Android resource runtime.
- Setup completion, verification approval, and marketplace eligibility remain distinct. Profile photo upload is still unavailable. Provider photo selection remains explicitly described as local-only.
- Screen Catalog preview repositories and test doubles remain isolated from production setup.

## Verification

- Passed `./gradlew.bat :shared:compileCommonMainKotlinMetadata :androidApp:assembleDebug :shared:testAndroidHostTest`.
- 57 tests passed; zero failures or errors. Coverage includes multipart requests, evidence confirmation, rejected uploads, duplicate submission guards, retry after completion failure, optional skip, navigation, and preferences.
- The current Android multiplatform library plugin does not expose `:shared:assembleDebug`; the full Android app build compiles the shared Android target.
- Live OpenAPI schemas were fetched from <https://lenny-mbqd.onrender.com/v3/api-docs>. Both verification endpoints specify multipart JSON metadata plus binary files in matching list order.
- Live health, districts, and categories requests returned HTTP 200.
- Installed the debug APK on the connected Android device, preserving app data, and launched Lenny.
- Initial device requests showed setup/profile errors. Retrying reached Customer Profile Setup, and retrying districts populated the picker with live districts.
- No live profile write or verification document submission has been performed: the signed-in customer's intended profile details and document selection are needed. Provider authenticated end-to-end submission is also unverified.
- iOS device/simulator testing is unavailable on this Windows host. Existing CategoryPicker and DistrictPicker deprecation warnings remain.

## Files changed by this task

Production paths are under `shared/src/commonMain/`:

- `kotlin/org/lenny/project/auth/core/preferences/ProviderSetupPreferences.kt`
- `kotlin/org/lenny/project/auth/core/preferences/ProviderSetupPreferencesImpl.kt`
- `kotlin/org/lenny/project/catalog/ProviderSetupCatalogPreview.kt`
- `kotlin/org/lenny/project/navigation/appNavigation/AppNavigationViewModel.kt`
- `kotlin/org/lenny/project/navigation/homeNavigation/HomeNavigation.kt`
- `kotlin/org/lenny/project/setup/data/repository/ProviderSetupRepositoryImpl.kt`
- `kotlin/org/lenny/project/setup/domain/repository/ProviderSetupRepository.kt`
- `kotlin/org/lenny/project/setup/domain/model/ProviderSetupModels.kt`
- `kotlin/org/lenny/project/setup/presentation/customerprofile/CustomerProfileSetupViewModel.kt`
- `kotlin/org/lenny/project/setup/presentation/providerprofile/ProviderSetupViewModel.kt`
- `kotlin/org/lenny/project/setup/presentation/verification/ProviderVerificationScreen.kt`
- `composeResources/values/customer_setup_strings.xml`
- `composeResources/values/provider_setup_strings.xml`

Tests:

- `shared/src/commonTest/kotlin/org/lenny/project/home/LogoutTest.kt`
- `shared/src/commonTest/kotlin/org/lenny/project/setup/CustomerSetupApiTest.kt`
- `shared/src/commonTest/kotlin/org/lenny/project/setup/ProviderSetupNavigationTest.kt`
- `shared/src/commonTest/kotlin/org/lenny/project/setup/ProviderSetupRepositoryTest.kt`
- `shared/src/commonTest/kotlin/org/lenny/project/setup/ProviderSetupViewModelTest.kt`
- `shared/src/androidHostTest/kotlin/org/lenny/project/setup/CustomerVerificationRepositoryTest.kt`
- `shared/src/androidHostTest/kotlin/org/lenny/project/setup/ProviderSetupFileAndPreferencesTest.kt`

This report is `docs/setup-real-backend.md`. Existing unrelated working-tree changes were preserved.
