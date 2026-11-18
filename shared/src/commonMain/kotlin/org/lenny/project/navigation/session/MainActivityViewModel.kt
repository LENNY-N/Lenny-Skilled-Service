package org.lenny.project.navigation.session

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import org.lenny.project.auth.domain.model.User

/**
 * Activity-scoped / app-root ViewModel exposing the two shared session and
 * local preference flows and driving cold-start / post-auth background sync.
 */
class MainActivityViewModel(
    private val store: MainSessionStore
) : ViewModel() {
    val authUserFlow: StateFlow<User?> = store.authUserFlow
    val appPreferencesFlow: StateFlow<CachedAppPreferences> = store.appPreferencesFlow
    val isLocalCacheReady: StateFlow<Boolean> = store.isLocalCacheReady
}
