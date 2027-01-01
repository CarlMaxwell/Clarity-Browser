package com.clarity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class FeatureLaunchSource {
    FULL_SCREEN_SETTINGS,
    QUICK_MENU_THREE_DOTS
}

enum class ClaritySubScreen {
    CUSTOMIZATION,
    EXTENSIONS
}

data class ActiveSubScreen(
    val screen: ClaritySubScreen,
    val source: FeatureLaunchSource
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveFeatureHost(
    active: ActiveSubScreen?,
    onDismiss: () -> Unit,
    content: @Composable (isFullScreen: Boolean) -> Unit
) {
    if (active == null) return

    when (active.source) {
        FeatureLaunchSource.FULL_SCREEN_SETTINGS -> {
            BackHandler(onBack = onDismiss)
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                content(true)
            }
        }

        FeatureLaunchSource.QUICK_MENU_THREE_DOTS -> {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = sheetState
            ) {
                content(false)
            }
        }
    }
}

