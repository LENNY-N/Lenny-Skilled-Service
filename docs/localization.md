# Shared UI localization

The shared UI resolves its static copy through Compose Multiplatform resources.
English is the fallback and Amharic translations are in `values-am`. Both home
screens open the same English / አማርኛ selector from their language badge.

## Where the text lives

Default English resources are in `shared/src/commonMain/composeResources/values/`.
The existing authentication, setup, home, profile, loading, and session resources
remain in use. Additional extracted copy is grouped into:

- `auth_ui_strings.xml`
- `home_ui_strings.xml`
- `jobs_ui_strings.xml`
- `navigation_ui_strings.xml`
- `onboarding_ui_strings.xml`
- `options_ui_strings.xml`
- `proposals_ui_strings.xml`
- `providers_ui_strings.xml`
- `setup_ui_strings.xml`
- `utils_ui_strings.xml`
- `ui_plurals.xml`
- `language_strings.xml`

The corresponding screens and components were updated in `auth`, `home`, `jobs`,
`navigation/homeNavigation`, `onboarding`, `proposals`, `providers`, `setup`, and
`utils`. Customer setup's static validation/load/save errors use `StringResource`
IDs in `CustomerProfileSetupUiState.errorResource`; platform-supplied messages
remain in `errorMessage`. No resources were introduced into domain or data code.

## Maintaining translations

1. Update `shared/src/commonMain/composeResources/values-am/` whenever default
   strings change. All 25 current default resource files have matching Amharic
   resources, covering 781 string and plural IDs.
2. Keep every resource name and placeholder index/type unchanged. For example,
   `%1$s` and `%2$d` can move within a sentence but must remain valid placeholders.
3. Translate complete strings and plural items. Do not build translated sentences
   by concatenating fragments or appending an English plural suffix. Follow the
   locale's plural rules and always provide an `other` item.
4. Keep the English resources as the fallback for untranslated entries.
5. Verify Amharic glyph rendering, text wrapping, large font sizes, accessibility
   announcements, and count formatting on Android and iOS devices/simulators.

Use `stringResource(Res.string.name, arguments...)` and
`pluralStringResource(Res.plurals.name, quantity, arguments...)` in composable UI.
Resolve labels at display time rather than storing translated strings in models,
`remember` blocks, settings, or network requests.

## Runtime language selection

`language/domain` defines the supported codes and immutable state.
`AppLanguageRepositoryImpl` restores the account-scoped cache from DataStore key
`account_<accountId>_app_language`, then loads the existing account preference.
Changing language fetches the current preference flags and saves only the changed
language through the existing preferences endpoint. It preserves all notification
flags and uses the server-confirmed language. A failed save retains the prior
language; a failed load retains the cached language or English. A cache failure
after a successful server save applies the confirmed language and offers retry.

`AppLanguageEnvironment` wraps the app. The Android and iOS implementations apply
the locale through platform APIs; a static composition local refreshes the resource
subtree without recreating navigation or draft state. Profile preference saves
update the same repository. Logout resets the display to English, while each
account keeps its own cached choice. Account changes cannot apply another account's
late language response.

The platform handling follows the [official resource environment guide](https://kotlinlang.org/docs/multiplatform/compose-resource-environment.html).
Platform-specific APIs remain in `androidMain` and `iosMain`. iOS declares English
and Amharic in `CFBundleLocalizations`.

## Values that must remain stable

Several existing drafts, filters, and navigation callbacks use English strings as
their internal values. `utils/LocalizedOptionLabel.kt` maps those **local UI option
values** to display resources. Date, urgency, document-type, category, district,
sort, and filter selections continue to emit their original values. Never replace
stored values or filter comparisons with translated text.

`ServiceDropdown` accepts a composable `optionLabel` so callers can translate local
options while retaining their values. Backend category/district names and other
backend content continue to render directly.

User/backend content, sample job/provider/review/portfolio records, developer
catalog labels, protocol values, IDs, filenames, currency codes, and technical
diagnostics were not treated as translatable application copy. Sample records
should eventually be replaced by backend data rather than translated as UI text.

The existing customer category repository chooses backend-provided category names
using the customer's onboarding preference. That backend-content behavior is
separate from the app's static resource locale.

## Verification

From the repository root on Windows:

```powershell
.\gradlew.bat :shared:compileCommonMainKotlinMetadata :androidApp:assembleDebug :shared:testAndroidHostTest
```

Resource IDs are shared across Android and iOS. iOS build and visual verification
require macOS and were not performed in this Windows workspace.

The Compose runtime regression test verifies that a language change refreshes
resource consumers while retaining remembered state. Host tests allow default
returns from Android stubs for runtime tracing; they do not exercise Android
activity, credential, or picker behavior. Those still require device checks.
