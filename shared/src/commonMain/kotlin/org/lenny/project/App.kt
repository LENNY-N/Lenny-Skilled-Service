package org.lenny.project

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import org.lenny.project.auth.AuthFlowExample
import org.lenny.project.catalog.ScreenCatalogScreen

@Composable
@Preview
fun App() {
    // Set to true to view all screens in the developer Screen Catalog
    var showCatalog by remember { mutableStateOf(true) }

    MaterialTheme {
        if (showCatalog) {
            ScreenCatalogScreen(
                onExitCatalog = { showCatalog = false }
            )
        } else {
            AuthFlowExample()
        }
    }
}

