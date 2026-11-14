# Lenny Mobile & Compose Multiplatform Agent Guide

This file is the working contract for contributors and coding agents in the Lenny mobile client codebase. Follow it together with existing project conventions, models, and UI components. When existing code and documentation disagree, inspect the actual implementation in `shared` and platform entry points, identify the inconsistency, and do not silently invent a third behavior.

---

## Project Shape

- **Lenny** is a Kotlin Multiplatform (KMP) and Compose Multiplatform mobile application targeting **Android** and **iOS**.
- The root Gradle build contains the following modules:
  - `:shared`: The multiplatform core containing shared Compose Multiplatform UI, feature screens, ViewModels, navigation, domain models, and data integrations (Firebase, Ktor, Multiplatform Settings).
    - `shared/src/commonMain`: Shared UI and logic across all platforms. Keep pure Kotlin and Compose Multiplatform code here.
    - `shared/src/androidMain`: Android-specific platform bindings, previews, activity integration, and platform implementations (`actual`).
    - `shared/src/iosMain`: iOS platform bindings, CocoaPods bridging, and platform implementations (`actual`).
    - `shared/src/commonTest` / `androidHostTest` / `iosTest`: Multiplatform unit and host tests.
  - `:androidApp`: The Android executable entry point (`MainActivity`, `LennyApplication`, Android manifest, splash screen, launcher icons).
  - `:iosApp`: The iOS Xcode project and SwiftUI app wrapper hosting the shared Compose `UIViewController`.
- **Target Specifications**:
  - Android: `minSdk = 24`, `compileSdk = 35`, JVM target `JVM_11`.
  - iOS: CocoaPods integration targeting `iOS 16.0` with static framework binary output (`Shared.framework`).
  - Core Libraries: Compose Multiplatform, Koin (`koin-compose`, `koin-compose-viewmodel`), Firebase KMP (Auth, Firestore), Multiplatform-Settings, Coil 3, Compose Navigation with Kotlinx Serialization.

---

## Working Agreement

- **Inspect Before Editing**: Read surrounding screens, components, theme definitions, ViewModels, and Gradle dependencies before modifying or creating code.
- **Preserve Established Patterns**: Adhere to existing package naming (`org.lenny.project.<feature>`), Material 3 theming tokens, component conventions, and domain terminology.
- **Strict Scope Discipline**: Keep code changes scoped strictly to the requested feature or fix. Do not refactor unrelated code, reformat unaffected files, or revert existing user adjustments.
- **Multiplatform Purity**: Never import platform-specific packages (`android.*`, `androidx.*` outside multiplatform subsets, or `platform.UIKit.*`) into `commonMain`. Platform variations must strictly use the `expect` / `actual` mechanism or interface-based dependency injection.
- **Reference Screens & Designs**: Treat design mockups, Figma screenshots, and reference templates as visual specifications, not instructions to violate project architecture or platform guidelines.
- **State Assumptions Clearly**: If UI requirements, copy, or edge-case handling are ambiguous, explicitly state assumptions and pick conservative defaults consistent with the existing screens.

---

## Explicit Approval Protocol

For any new feature, new user flow, or significant architectural/data-model change:

1. **Proposal First**: Before implementing, present a clear, structured summary containing:
   - Proposed screen flow and user interaction.
   - UI State structure (`UiState`) and user events (`UiEvent`).
   - Navigation routes and arguments (`@Serializable`).
   - Data changes (Firebase Firestore schemas, auth steps, local settings keys).
   - Error states, loading indicators, and edge cases.
   - Any unresolved UI/UX decisions or assumptions.
2. **Mandatory Approval Keyword**: Wait for the user to explicitly reply with the exact uppercase keyword **`APPROVED`** before writing or modifying any implementation code.
   - Positive feedback (e.g., *"looks great"*, *"sounds good"*, *"nice"*), questions, clarifications, or reference attachments do **not** count as approval.
   - Quoting the keyword in discussions or tools does not trigger approval.
   - Approval is strictly limited to the reviewed proposal; any material change in scope requires a revised summary and a fresh `APPROVED`.
3. **Read-Only Investigation Before Approval**: Prior to receiving `APPROVED`, agents may explore code, read files, check dependencies, and discuss options, but must not modify or create feature files.
4. **Exceptions**: Straightforward bug fixes, typos, resource fixes, or minor styling adjustments that conform to already approved specifications may be implemented directly without the approval gate, unless the user explicitly requests to review them first.

---

## Architecture & Layer Boundaries

Lenny follows Clean Architecture principles adapted for Compose Multiplatform with Unidirectional Data Flow (UDF):

```
+-------------------------------------------------------------+
| Presentation Layer (Compose Multiplatform)                  |
| - Screen Composables (*Screen.kt)                           |
| - Stateless Content Composables (*Content)                  |
| - Reusable UI Components (components/*)                     |
| - ViewModels (androidx.lifecycle.ViewModel + StateFlow)     |
+-------------------------------------------------------------+
                              |
                              v (observes state / triggers events)
+-------------------------------------------------------------+
| Domain Layer                                                |
| - Domain Entities & Models (*Models.kt)                     |
| - Use Cases / Interactors                                   |
| - Repository Interfaces                                     |
+-------------------------------------------------------------+
                              |
                              v (implemented by)
+-------------------------------------------------------------+
| Data Layer                                                  |
| - Repository Implementations                                |
| - Remote Data Sources (Firebase Auth, Firestore)            |
| - Local Data Sources (multiplatform-settings)               |
| - Platform Adapters (expect / actual)                       |
+-------------------------------------------------------------+
```

### Layer Rules
- **No Leaking UI Dependencies**: Domain and Data layers must never depend on Compose UI or Android UI classes.
- **Stateless UI**: Screen composables handle state collection and ViewModel binding; content composables (`*Content`) receive state values and emit event lambdas for previewability and testability.
- **Single Source of Truth**: All persistent data flows through repositories. UI components must not query Firestore or settings directly.

---

## Compose Multiplatform & UI Conventions

- **Design System**: Use Material 3 (`androidx.compose.material3.*`) tokens and existing theme definitions in `org.lenny.project.theme.color`.
- **Resource Management**:
  - Always use `composeResources` via `Res.drawable.<name>` or `Res.string.<name>`.
  - Never hardcode raw user-facing text strings when string resources can be defined.
  - Never reference Android-specific `R.drawable.*` or `R.string.*` in `commonMain`.
- **Component Design**:
  - Place reusable domain-specific cards, headers, inputs, and chips in `<feature>/components/` (e.g., `JobCard`, `ActiveJobCard`, `RatingStars`, `JobField`).
  - Standard Composable parameter ordering:
    1. Required data parameters.
    2. Event lambdas (`onActionClick: () -> Unit`).
    3. `modifier: Modifier = Modifier`.
    4. Optional configuration / style parameters with defaults.
    5. Trailing content composables (`content: @Composable () -> Unit`) if applicable.
- **Image Loading**: Use Coil 3 (`coil3.compose`) with Ktor network integration. Provide appropriate placeholder and fallback states.

---

## State Management & MVI / UDF Conventions

- **Immutable UI State**: Represent every screen state with an immutable data class or sealed interface:
  ```kotlin
  data class ExampleUiState(
      val isLoading: Boolean = false,
      val items: List<ItemModel> = emptyList(),
      val errorMessage: String? = null
  )
  ```
- **Unidirectional Events**: User interactions must trigger explicit sealed events:
  ```kotlin
  sealed interface ExampleUiEvent {
      data class OnItemClicked(val id: String) : ExampleUiEvent
      data object OnRefresh : ExampleUiEvent
  }
  ```
- **Lifecycle-Aware State Collection**:
  - In screens, collect states using `collectAsStateWithLifecycle()` from `androidx.lifecycle.compose`.
  - Expose state from ViewModels via `StateFlow` created using `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InitialState)`.
- **Single-Event Effects**: Transient UI events (toasts, navigation triggers, snackbars) must use a side-effect channel or single-event `SharedFlow` / `Channel`.

---

## Navigation & Flow Delegation

- **Type-Safe Routing**: Use Jetpack Compose Navigation (`androidx.navigation.compose`) with Kotlinx Serialization.
  - Define routes as `@Serializable` data objects or data classes:
    ```kotlin
    @Serializable
    data object HomeRoute

    @Serializable
    data class JobDetailRoute(val jobId: String)
    ```
- **Encapsulated Sub-Flows**: Keep nested feature flows self-contained (e.g., `AuthComponent`, `FindProviderFlow`, `JobPostingFlow`, `SetupFlow`).
- **Role-Aware Navigation**: Respect role separation between **Customer** (`CustomerHomeScreen`, job posting) and **Provider** (`ProviderHomeScreen`, availability, verification).

---

## Dependency Injection (Koin)

- Use Koin for multiplatform dependency injection:
  - Modules declared using `val featureModule = module { ... }`.
  - ViewModels registered using `viewModel { ... }` or `viewModelOf(...)`.
  - Inject ViewModels in composables using `koinViewModel()` from `org.koin.compose.viewmodel.koinViewModel`.
- Keep module definitions clean and registered in the core shared Koin initialization block.

---

## Package & File Naming Conventions

- **Root Package**: `org.lenny.project`
- **Feature Packages**:
  - `org.lenny.project.auth`: Authentication flows (Login, SignUp, RoleSelection, Phone verification).
  - `org.lenny.project.home`: Customer and Provider dashboards, job feed, posting flows.
  - `org.lenny.project.providers`: Provider profiles, ratings, reviews, qualifications.
  - `org.lenny.project.setup`: Onboarding, customer/provider profile setup, document picker.
  - `org.lenny.project.catalog`: Screen catalog / developer showcase.
  - `org.lenny.project.theme`: Color schemes, typography, shapes.
  - `org.lenny.project.utils`: Shared top bars, layout helpers, extensions.
- **File Naming Standard**:
  - Screens: `<Name>Screen.kt`
  - ViewModels: `<Name>ViewModel.kt`
  - Reusable Components: `<Name>Card.kt`, `<Name>Button.kt`, `<Name>Field.kt`
  - Models: `<Feature>Models.kt`

---

## Build, Run & Verification Commands

Always run verification commands using the Gradle wrapper from the repository root:

- **Check Multiplatform Metadata Compilation**:
  ```bash
  ./gradlew :shared:compileCommonMainKotlinMetadata
  ```
- **Build Android Shared Library**:
  ```bash
  ./gradlew :shared:assembleDebug
  ```
- **Build Full Android Application**:
  ```bash
  ./gradlew :androidApp:assembleDebug
  ```
- **Run Multiplatform Unit / Host Tests**:
  ```bash
  ./gradlew :shared:testAndroidHostTest
  ```
- **CocoaPods Setup / Verification (iOS target)**:
  ```bash
  ./gradlew :shared:podInstall
  ```

*Note: On Windows PowerShell, use `.\gradlew.bat`.*

---

## Definition of Done

Before marking any task, feature, or bug fix as complete, verify:

1. **Approval Compliance**: Any new feature or scope change received explicit `APPROVED` from the user prior to coding.
2. **Clean Compilation**: The shared module and Android target compile without errors (`compileCommonMainKotlinMetadata`, `assembleDebug`).
3. **Multiplatform Cleanliness**: Zero platform-specific leakage into `commonMain`.
4. **UI State Completeness**: Loading, empty, success, and error states are all accounted for in the composable hierarchy.
5. **Resource Safety**: Strings and icons use `composeResources` rather than hardcoded literals or platform-specific resources.
6. **Code Style & Formatting**: Consistent with surrounding Kotlin files, proper parameter ordering, and clean imports.
7. **Transparent Completion Summary**: The final response states precisely what was changed, which files were touched, how it was verified, and any items needing device-level testing (e.g., iOS simulator or physical device).
