package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akira.island.core.GlassTilt
import com.akira.island.core.glassBodyDensity
import com.akira.island.data.IslandMaterial
import com.akira.island.data.IslandSettings
import com.akira.island.data.resolveOutline

/** Pure OLED black fill matching hardware Dynamic Island cutout integration. */
val OledBlack = Color(0xFF000000)

/** Subtle iOS hairline specular border for OLED black separation on dark wallpapers. */
val IslandHairlineBorderColor = Color.White.copy(alpha = 0.08f)
val IslandHairlineBorderWidth = 0.5.dp

/** Authentic Apple HIG Dynamic Island dimensions & concentric geometry tokens. */
val IosIdleWidth = 126.dp
val IosCompactHeight = 36.67.dp
val IosBubbleGap = 8.dp
val IosExpandedCornerRadius = 44.dp
val IosHorizontalCardHeight = 84.dp
val IosHorizontalCardRadius = 42.dp

/** Current outer corner radius of the island container so child cards remain strictly concentric. */
val LocalIslandOuterRadius = staticCompositionLocalOf { IosExpandedCornerRadius }

/** Computes concentric inner corner radius (`outerRadius - padding`) clamped safely. */
fun concentricCornerRadius(outerRadius: Dp, padding: Dp, minRadius: Dp = 8.dp): Dp =
    (outerRadius - padding).coerceAtLeast(minRadius)

/** Shared by the overlay and local previews: fill, glass, gradient, hairline border and shadow. */
fun Modifier.islandSurface(
    s: IslandSettings,
    card: Boolean,
    shape: Shape,
    accent: Color? = null,
    tilt: () -> GlassTilt = { GlassTilt.Zero },
    sheen: () -> Float = { -1f },
    artworkBackdrop: Modifier = Modifier,
    touchHighlight: Modifier = Modifier,
    rotation: Int = 0,
    borderOverrideColor: Color? = null,
    borderOverrideWidth: Dp? = null,
): Modifier {
    val outline = s.resolveOutline(card)
    val rawColor = if (card && s.expandedColorEnabled) s.expandedColor else s.color
    val base = if (rawColor == 0xFF000000L) OledBlack else Color(rawColor)
    val fill = base.copy(alpha = base.alpha * s.islandOpacity.coerceIn(20, 100) / 100f)
    val balance = if (outline.fromActivity && accent != null && s.glowBalance) glowBalance(accent, compact = !card) else 1f
    val color = (if (outline.fromActivity) accent ?: Color(outline.color) else Color(outline.color)).let {
        it.copy(alpha = it.alpha * outline.opacity / 100f * balance)
    }
    val edgeShift = when (rotation) {
        -90 -> 3
        90 -> 1
        else -> 0
    }
    fun widthAt(edge: Int) = outline.edges[(edge + edgeShift) % 4].dp
    val shadow = if ((s.shadow || s.usesBackdropBlur) && !s.reduceEffects) {
        val elevation = if (s.usesBackdropBlur) 6.dp else 10.dp
        val alpha = if (s.usesBackdropBlur) base.alpha * glassBodyDensity(s.glassOpacity / 100f) else fill.alpha
        if (alpha < 1f) Modifier.outsideSurfaceShadow(shape, elevation)
        else Modifier.shadow(elevation, shape, clip = false)
    } else Modifier
    val borderModifier = when {
        outline.visible -> Modifier.islandEdgeOutline(shape, color, widthAt(0), widthAt(1), widthAt(2), widthAt(3))
        borderOverrideColor != null && borderOverrideWidth != null -> {
            val topEdge = if (s.notch && rotation == 0) 0.dp else borderOverrideWidth
            Modifier.islandEdgeOutline(
                shape = shape,
                color = borderOverrideColor,
                top = topEdge,
                right = borderOverrideWidth,
                bottom = borderOverrideWidth,
                left = borderOverrideWidth,
            )
        }
        s.material == IslandMaterial.PLAIN -> {
            val topEdge = if (s.notch && rotation == 0) 0.dp else IslandHairlineBorderWidth
            Modifier.islandEdgeOutline(
                shape = shape,
                color = IslandHairlineBorderColor,
                top = topEdge,
                right = IslandHairlineBorderWidth,
                bottom = IslandHairlineBorderWidth,
                left = IslandHairlineBorderWidth,
            )
        }
        else -> Modifier
    }
    return this
        .then(shadow)
        .clip(shape)
        .then(when (s.material) {
            IslandMaterial.GLASS -> Modifier.glassSurface(
                shape, base, s.glassOpacity / 100f,
                tilt = { if (s.reduceEffects) GlassTilt.Zero else tilt() },
                sheen = { if (s.reduceEffects) -1f else sheen() },
            )
            IslandMaterial.FROSTED -> Modifier.frostedSurface(shape, base, s.glassOpacity / 100f)
            IslandMaterial.PLAIN -> Modifier.background(fill)
        })
        .then(artworkBackdrop)
        .then(if (s.bottomGradient > 0) Modifier.background(screenVerticalGradient(rotation,
            0f to Color.Transparent, 1f to Color.Black.copy(alpha = s.bottomGradient.coerceIn(0, 80) / 100f))) else Modifier)
        .then(touchHighlight)
        .then(borderModifier)
}
