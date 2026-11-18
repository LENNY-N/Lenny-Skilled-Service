# Jobs screen

The Jobs bottom tab opens a role-specific screen with Invited and Posted segments,
using the segmented control styling from Provider Home. Customer cards describe
sent requests and invited providers. Provider cards describe received invitations
and public customer requests. Selecting a card opens a read-only request summary;
an invitation is not treated as an accepted or confirmed appointment.

`JobsViewModel` observes `JobsRepository`, with loading, empty, failure/retry and
missing-request states. `CustomerJobs`, `ProviderJobs` and `JobRequestDetails` are
serializable routes. Home/Profile/Jobs navigation saves and restores top-level
destinations and respects the profile screen's existing unsaved-change guard.

## Current data boundary

Posting and invitation submission in HomeNavigation still have no backend. The
approved implementation records those UI submissions in `SessionJobsRepository`,
a Koin factory retained by HomeNavigation for the current account. It captures
the draft, selected provider and edited invitation message. The post confirmation
View Job and invitation Track Job buttons open the captured request.

The repository starts empty. Requests are lost when the home session is recreated
(including sign-out or process recreation). No persistent storage, remote
publication, provider delivery, payment confirmation, or historical fetching is
performed. Provider lists therefore remain empty in a normal provider session
until a backend supplies public requests and invitations; sample jobs from Home
are not presented as real requests. Repository filtering supports customer
ownership, provider recipients and public posts, excludes a provider's own posts,
and never shows another provider's private invitations.

Future backend work should replace the session repository and submission methods
using the actual API contract. The project guide mentions Firebase, while the
existing authentication/profile integrations use Ktor; no jobs endpoint or
Firestore schema is inferred here.

## Verification

Run the Gradle wrapper from the repository root for metadata compilation,
`:androidApp:assembleDebug` and `:shared:testAndroidHostTest`. Jobs tests cover
ownership/recipient filtering, session isolation, immutable draft capture, tab
filtering, request updates, retry recovery and navigation effects. Device checks
should cover both roles, both languages, large font sizes, request details,
bottom-tab restoration and leaving a profile with unsaved edits. iOS compilation
and simulator checks require macOS.

## Changed files

- `shared/src/commonMain/kotlin/org/lenny/project/jobs/JobsScreen.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/JobRequestDetailsScreen.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/JobRequestMapping.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/components/JobsTabRow.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/components/JobRequestCard.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/presentation/JobsUiState.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/presentation/JobsViewModel.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/domain/model/JobsModels.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/domain/repository/JobsRepository.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/jobs/data/repository/SessionJobsRepository.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/home/components/HomeBottomBar.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/home/di/HomeModule.kt`
- `shared/src/commonMain/kotlin/org/lenny/project/navigation/homeNavigation/HomeNavigation.kt`
- `shared/src/commonMain/composeResources/values/jobs_list_strings.xml`
- `shared/src/commonMain/composeResources/values-am/jobs_list_strings.xml`
- `shared/src/commonTest/kotlin/org/lenny/project/jobs/JobRequestMappingTest.kt`
- `shared/src/commonTest/kotlin/org/lenny/project/jobs/JobsRepositoryTest.kt`
- `shared/src/commonTest/kotlin/org/lenny/project/jobs/JobsViewModelTest.kt`
- `docs/jobs-screen.md`
