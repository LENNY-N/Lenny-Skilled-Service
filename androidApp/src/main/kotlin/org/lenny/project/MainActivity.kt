package org.lenny.project

import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
import android.security.NetworkSecurityPolicy
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.lenny.project.navigation.session.MainActivityViewModel

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainActivityViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !mainViewModel.isLocalCacheReady.value }
        val policy = NetworkSecurityPolicy.getInstance()

        val info = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.getApplicationInfo(
                packageName,
                android.content.pm.PackageManager.ApplicationInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(packageName, 0)
        }

        Log.d("NETWORK_TEST", "Package: $packageName")
        Log.d("NETWORK_TEST", "Target SDK: ${info.targetSdkVersion}")
        Log.d(
            "NETWORK_TEST",
            "Cleartext flag: ${
                (info.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0
            }"
        )
        Log.d(
            "NETWORK_TEST",
            "Source APK: ${info.sourceDir}"
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )
        super.onCreate(savedInstanceState)

        setContent {
            App()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
