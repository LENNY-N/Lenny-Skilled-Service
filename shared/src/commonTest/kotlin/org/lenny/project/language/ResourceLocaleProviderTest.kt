package org.lenny.project.language

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.ResourceLocaleProvider
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ResourceLocaleProviderTest {
    // Like Locale.current, this value is supplied by platform code rather than
    // Compose state. Resource consumers must still re-run when language changes.
    private var platformLanguage = "en"

    @Composable
    private fun ResourceProbe(onRender: (Any, String) -> Unit) {
        val retainedState = remember { Any() }
        SideEffect { onRender(retainedState, platformLanguage) }
    }

    @Test fun refreshesResourceConsumersWithoutDiscardingRememberedState() = runTest {
        val clock = BroadcastFrameClock()
        val recomposer = Recomposer(coroutineContext + clock)
        val composition = Composition(EmptyApplier(), recomposer)
        val runner = launch(UnconfinedTestDispatcher(testScheduler) + clock) {
            recomposer.runRecomposeAndApplyChanges()
        }
        var language by mutableStateOf(AppLanguage.ENGLISH)
        var renderedLanguage = ""
        var retained: Any? = null
        val render: (Any, String) -> Unit = { marker, label -> retained = marker; renderedLanguage = label }
        try {
            composition.setContent {
                ResourceLocaleProvider(language) { ResourceProbe(render) }
            }
            val original = retained
            assertEquals("en", renderedLanguage)
            platformLanguage = "am"
            language = AppLanguage.AMHARIC
            Snapshot.sendApplyNotifications()
            runCurrent()
            clock.sendFrame(1L)
            runCurrent()
            assertEquals("am", renderedLanguage)
            assertSame(original, retained)
        } finally {
            composition.dispose()
            recomposer.close()
            runner.cancelAndJoin()
        }
    }

    private class EmptyApplier : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }
}
