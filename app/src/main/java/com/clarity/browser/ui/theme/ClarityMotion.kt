package com.clarity.browser.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

object ClarityMotion {
    // Spatial springs — movement, morphs, and resizing
    val SpatialDefault: SpringSpec<Float> = spring(
        dampingRatio = 0.80f,
        stiffness = 380f
    )
    val SpatialSnappy: SpringSpec<Float> = spring(
        dampingRatio = 0.85f,
        stiffness = 600f
    )
    val SpatialBouncy: SpringSpec<Float> = spring(
        dampingRatio = 0.65f,
        stiffness = 420f
    )
    val SpatialSheet: SpringSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    // Effect springs — no overshoot for alpha, fades, and color
    val EffectsDefault: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1200f
    )
    val EffectsFast: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1800f
    )

    fun <T> spatialDefault(): SpringSpec<T> = spring(
        dampingRatio = 0.80f,
        stiffness = 380f
    )

    fun <T> spatialSheet(): SpringSpec<T> = spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> effectsDefault(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1200f
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

suspend fun Animatable<Float, AnimationVector1D>.animateToInterruptible(
    targetValue: Float,
    reducedMotion: Boolean = false,
    animationSpec: AnimationSpec<Float> = ClarityMotion.SpatialDefault,
    initialVelocity: Float = velocity
) {
    if (reducedMotion) {
        snapTo(targetValue)
    } else {
        animateTo(
            targetValue = targetValue,
            animationSpec = animationSpec,
            initialVelocity = initialVelocity
        )
    }
}

