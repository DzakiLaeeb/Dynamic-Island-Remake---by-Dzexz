package com.akira.island.island

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp

/**
 * Custom SF-Symbols-accurate Compose ImageVector icons for the Dynamic Island overlay.
 * Avoids generic Material Icons inside the island while retaining [load] for service/notification callers.
 */
object Ios {
    private val cache = HashMap<Int, ImageVector>()
    private val ink = SolidColor(Color.White)

    /** Для кода вне Compose: службы и события. */
    fun load(context: Context, @DrawableRes id: Int): ImageVector = synchronized(cache) {
        cache.getOrPut(id) { ImageVector.vectorResource(null, context.resources, id) }
    }

    private inline fun sfIcon(
        name: String,
        viewport: Float = 24f,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewport,
        viewportHeight = viewport,
    ).apply(block).build()

    /** SF: `alarm.fill` */
    val alarm: ImageVector by lazy {
        sfIcon("sf_alarm_fill") {
            // Left and right top bells
            path(fill = ink) {
                moveTo(3.2f, 6.2f)
                curveTo(2.4f, 5.4f, 2.5f, 4.0f, 3.5f, 3.2f)
                curveTo(4.5f, 2.4f, 6.0f, 2.5f, 6.9f, 3.4f)
                lineTo(7.3f, 3.8f)
                curveTo(5.7f, 4.6f, 4.4f, 5.7f, 3.6f, 7.0f)
                close()
                moveTo(20.8f, 6.2f)
                lineTo(20.4f, 7.0f)
                curveTo(19.6f, 5.7f, 18.3f, 4.6f, 16.7f, 3.8f)
                lineTo(17.1f, 3.4f)
                curveTo(18.0f, 2.5f, 19.5f, 2.4f, 20.5f, 3.2f)
                curveTo(21.5f, 4.0f, 21.6f, 5.4f, 20.8f, 6.2f)
                close()
            }
            // Clock body with carved hands (EvenOdd)
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 4.5f)
                curveTo(7.31f, 4.5f, 3.5f, 8.31f, 3.5f, 13.0f)
                curveTo(3.5f, 17.69f, 7.31f, 21.5f, 12f, 21.5f)
                curveTo(16.69f, 21.5f, 20.5f, 17.69f, 20.5f, 13.0f)
                curveTo(20.5f, 8.31f, 16.69f, 4.5f, 12f, 4.5f)
                close()
                // Carved clock hands
                moveTo(12f, 7.6f)
                curveTo(12.48f, 7.6f, 12.85f, 7.97f, 12.85f, 8.45f)
                lineTo(12.85f, 12.55f)
                lineTo(15.6f, 14.3f)
                curveTo(16.0f, 14.55f, 16.12f, 15.08f, 15.86f, 15.48f)
                curveTo(15.6f, 15.88f, 15.07f, 15.99f, 14.67f, 15.73f)
                lineTo(11.54f, 13.73f)
                curveTo(11.29f, 13.57f, 11.15f, 13.3f, 11.15f, 13.0f)
                lineTo(11.15f, 8.45f)
                curveTo(11.15f, 7.97f, 11.52f, 7.6f, 12f, 7.6f)
                close()
            }
        }
    }

    /** SF: `plus` */
    val add: ImageVector by lazy {
        sfIcon("sf_plus") {
            path(
                stroke = ink,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 4.5f); lineTo(12f, 19.5f)
                moveTo(4.5f, 12f); lineTo(19.5f, 12f)
            }
        }
    }

    /** SF: `minus` */
    val remove: ImageVector by lazy {
        sfIcon("sf_minus") {
            path(
                stroke = ink,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4.5f, 12f); lineTo(19.5f, 12f)
            }
        }
    }

    /** SF: `arrow.down.circle.fill` / download arrow */
    val download: ImageVector by lazy {
        sfIcon("sf_download") {
            path(
                stroke = ink,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4.0f); lineTo(12f, 15.2f)
                moveTo(7.2f, 10.8f); lineTo(12f, 15.6f); lineTo(16.8f, 10.8f)
                moveTo(4.5f, 17.5f); lineTo(4.5f, 19.0f)
                curveTo(4.5f, 19.8f, 5.2f, 20.5f, 6.0f, 20.5f)
                lineTo(18.0f, 20.5f)
                curveTo(18.8f, 20.5f, 19.5f, 19.8f, 19.5f, 19.0f)
                lineTo(19.5f, 17.5f)
            }
        }
    }

    /** SF: `arrow.up` */
    val arrowUp: ImageVector by lazy {
        sfIcon("sf_arrow_up") {
            path(
                stroke = ink,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 19.5f); lineTo(12f, 5.0f)
                moveTo(6.2f, 10.8f); lineTo(12f, 4.8f); lineTo(17.8f, 10.8f)
            }
        }
    }

    /** SF: `phone.fill` */
    val call: ImageVector by lazy {
        sfIcon("sf_phone_fill") {
            path(fill = ink) {
                moveTo(6.62f, 3.25f)
                curveTo(7.16f, 2.86f, 7.90f, 2.94f, 8.34f, 3.44f)
                lineTo(10.12f, 5.46f)
                curveTo(10.52f, 5.91f, 10.56f, 6.58f, 10.21f, 7.08f)
                lineTo(8.98f, 8.83f)
                curveTo(8.78f, 9.11f, 8.77f, 9.48f, 8.95f, 9.78f)
                curveTo(9.86f, 11.35f, 11.15f, 12.64f, 12.72f, 13.55f)
                curveTo(13.02f, 13.73f, 13.39f, 13.72f, 13.67f, 13.52f)
                lineTo(15.42f, 12.29f)
                curveTo(15.92f, 11.94f, 16.59f, 11.98f, 17.04f, 12.38f)
                lineTo(19.06f, 14.16f)
                curveTo(19.56f, 14.60f, 19.64f, 15.34f, 19.25f, 15.88f)
                lineTo(18.02f, 17.58f)
                curveTo(17.40f, 18.44f, 16.36f, 18.90f, 15.30f, 18.76f)
                curveTo(10.22f, 18.08f, 5.92f, 13.78f, 5.24f, 8.70f)
                curveTo(5.10f, 7.64f, 5.56f, 6.60f, 6.42f, 5.98f)
                close()
            }
        }
    }

    /** SF: `xmark` */
    val close: ImageVector by lazy {
        sfIcon("sf_xmark") {
            path(
                stroke = ink,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6.0f, 6.0f); lineTo(18.0f, 18.0f)
                moveTo(18.0f, 6.0f); lineTo(6.0f, 18.0f)
            }
        }
    }

    /** SF: `bolt.fill` */
    val flash: ImageVector by lazy {
        sfIcon("sf_bolt_fill") {
            path(fill = ink) {
                moveTo(13.6f, 2.2f)
                curveTo(13.8f, 1.8f, 13.3f, 1.4f, 12.9f, 1.7f)
                lineTo(5.2f, 12.1f)
                curveTo(4.9f, 12.5f, 5.2f, 13.0f, 5.7f, 13.0f)
                lineTo(11.0f, 13.0f)
                lineTo(9.8f, 21.6f)
                curveTo(9.7f, 22.0f, 10.2f, 22.3f, 10.5f, 22.0f)
                lineTo(18.8f, 11.4f)
                curveTo(19.1f, 11.0f, 18.8f, 10.5f, 18.3f, 10.5f)
                lineTo(12.8f, 10.5f)
                close()
            }
        }
    }

    /** SF: `flashlight.on.fill` */
    val flashlight: ImageVector by lazy {
        sfIcon("sf_flashlight_fill") {
            // Light beam rays
            path(
                stroke = ink,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 2.2f); lineTo(12f, 4.4f)
                moveTo(7.4f, 3.6f); lineTo(8.7f, 5.3f)
                moveTo(16.6f, 3.6f); lineTo(15.3f, 5.3f)
            }
            // Flashlight housing & handle
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(7.8f, 7.2f)
                lineTo(16.2f, 7.2f)
                lineTo(16.2f, 9.5f)
                lineTo(14.5f, 11.6f)
                lineTo(14.5f, 20.3f)
                curveTo(14.5f, 21.1f, 13.9f, 21.7f, 13.1f, 21.7f)
                lineTo(10.9f, 21.7f)
                curveTo(10.1f, 21.7f, 9.5f, 21.1f, 9.5f, 20.3f)
                lineTo(9.5f, 11.6f)
                lineTo(7.8f, 9.5f)
                close()
                // Power dot cutout
                moveTo(12f, 13.4f)
                curveTo(11.45f, 13.4f, 11.0f, 13.85f, 11.0f, 14.4f)
                curveTo(11.0f, 14.95f, 11.45f, 15.4f, 12f, 15.4f)
                curveTo(12.55f, 15.4f, 13.0f, 14.95f, 13.0f, 14.4f)
                curveTo(13.0f, 13.85f, 12.55f, 13.4f, 12f, 13.4f)
                close()
            }
        }
    }

    /** iOS 18 Dynamic Island solid upright flashlight silhouette (without static rays). */
    val flashlightBody: ImageVector by lazy {
        sfIcon("sf_flashlight_body_ios18") {
            // Rounded top cap above horizontal seam
            path(fill = ink) {
                moveTo(8.3f, 3.4f)
                lineTo(15.7f, 3.4f)
                curveTo(16.65f, 3.4f, 17.3f, 4.05f, 17.3f, 5.0f)
                lineTo(17.3f, 5.65f)
                lineTo(6.7f, 5.65f)
                lineTo(6.7f, 5.0f)
                curveTo(6.7f, 4.05f, 7.35f, 3.4f, 8.3f, 3.4f)
                close()
            }
            // Flared neck + rounded cylindrical handle
            path(fill = ink) {
                moveTo(6.7f, 6.95f)
                lineTo(17.3f, 6.95f)
                lineTo(17.3f, 8.35f)
                curveTo(17.3f, 9.05f, 16.9f, 9.7f, 16.25f, 10.35f)
                lineTo(14.95f, 11.65f)
                lineTo(14.95f, 19.8f)
                curveTo(14.95f, 20.95f, 14.05f, 21.8f, 12.9f, 21.8f)
                lineTo(11.1f, 21.8f)
                curveTo(9.95f, 21.8f, 9.05f, 20.95f, 9.05f, 19.8f)
                lineTo(9.05f, 11.65f)
                lineTo(7.75f, 10.35f)
                curveTo(7.1f, 9.7f, 6.7f, 9.05f, 6.7f, 8.35f)
                close()
            }
        }
    }

    /** SF: `location.fill` */
    val navigate: ImageVector by lazy {
        sfIcon("sf_location_fill") {
            path(fill = ink) {
                moveTo(20.6f, 3.4f)
                curveTo(20.9f, 3.5f, 21.0f, 3.9f, 20.9f, 4.2f)
                lineTo(13.7f, 20.9f)
                curveTo(13.5f, 21.4f, 12.8f, 21.4f, 12.5f, 20.9f)
                lineTo(10.7f, 13.8f)
                curveTo(10.6f, 13.5f, 10.4f, 13.3f, 10.1f, 13.2f)
                lineTo(3.1f, 11.5f)
                curveTo(2.6f, 11.3f, 2.6f, 10.5f, 3.1f, 10.3f)
                lineTo(19.8f, 3.1f)
                curveTo(20.1f, 3.0f, 20.4f, 3.1f, 20.6f, 3.4f)
                close()
            }
        }
    }

    /** SF: `music.note` */
    val music: ImageVector by lazy {
        sfIcon("sf_music_note") {
            path(fill = ink) {
                moveTo(19.0f, 3.4f)
                curveTo(19.0f, 2.8f, 18.4f, 2.4f, 17.8f, 2.6f)
                lineTo(9.8f, 4.9f)
                curveTo(9.3f, 5.1f, 9.0f, 5.5f, 9.0f, 6.0f)
                lineTo(9.0f, 15.6f)
                curveTo(8.3f, 15.2f, 7.4f, 15.0f, 6.4f, 15.3f)
                curveTo(4.8f, 15.7f, 3.8f, 17.1f, 4.1f, 18.5f)
                curveTo(4.4f, 19.9f, 5.9f, 20.8f, 7.6f, 20.4f)
                curveTo(9.1f, 20.0f, 10.1f, 18.8f, 10.1f, 17.5f)
                lineTo(10.1f, 8.9f)
                lineTo(17.9f, 6.6f)
                lineTo(17.9f, 13.8f)
                curveTo(17.2f, 13.4f, 16.3f, 13.2f, 15.3f, 13.5f)
                curveTo(13.7f, 13.9f, 12.7f, 15.3f, 13.0f, 16.7f)
                curveTo(13.3f, 18.1f, 14.8f, 19.0f, 16.5f, 18.6f)
                curveTo(18.0f, 18.2f, 19.0f, 17.0f, 19.0f, 15.7f)
                close()
            }
        }
    }

    /** SF: `moon.fill` */
    val moon: ImageVector by lazy {
        sfIcon("sf_moon_fill") {
            path(fill = ink) {
                moveTo(12.4f, 3.2f)
                curveTo(12.8f, 3.2f, 13.1f, 3.6f, 12.9f, 4.0f)
                curveTo(11.9f, 5.9f, 11.9f, 8.3f, 13.1f, 10.4f)
                curveTo(14.3f, 12.4f, 16.4f, 13.6f, 18.7f, 13.6f)
                curveTo(19.2f, 13.6f, 19.6f, 13.5f, 20.0f, 13.4f)
                curveTo(20.4f, 13.3f, 20.8f, 13.7f, 20.6f, 14.1f)
                curveTo(19.4f, 17.9f, 15.9f, 20.6f, 11.8f, 20.6f)
                curveTo(6.7f, 20.6f, 2.6f, 16.5f, 2.6f, 11.4f)
                curveTo(2.6f, 6.8f, 6.0f, 3.1f, 10.5f, 2.6f)
                curveTo(11.1f, 2.5f, 11.8f, 2.7f, 12.4f, 3.2f)
                close()
            }
        }
    }

    /** SF: `lock.fill` */
    val lock: ImageVector by lazy {
        sfIcon("sf_lock_fill") {
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                // Padlock body + shackle
                moveTo(7.5f, 10.2f)
                lineTo(7.5f, 7.6f)
                curveTo(7.5f, 4.8f, 9.5f, 2.8f, 12.0f, 2.8f)
                curveTo(14.5f, 2.8f, 16.5f, 4.8f, 16.5f, 7.6f)
                lineTo(16.5f, 10.2f)
                lineTo(17.5f, 10.2f)
                curveTo(18.9f, 10.2f, 20.0f, 11.3f, 20.0f, 12.7f)
                lineTo(20.0f, 19.0f)
                curveTo(20.0f, 20.4f, 18.9f, 21.5f, 17.5f, 21.5f)
                lineTo(6.5f, 21.5f)
                curveTo(5.1f, 21.5f, 4.0f, 20.4f, 4.0f, 19.0f)
                lineTo(4.0f, 12.7f)
                curveTo(4.0f, 11.3f, 5.1f, 10.2f, 6.5f, 10.2f)
                close()
                // Inner shackle hole
                moveTo(9.5f, 10.2f)
                lineTo(14.5f, 10.2f)
                lineTo(14.5f, 7.6f)
                curveTo(14.5f, 6.0f, 13.4f, 4.8f, 12.0f, 4.8f)
                curveTo(10.6f, 4.8f, 9.5f, 6.0f, 9.5f, 7.6f)
                close()
            }
        }
    }

    /** SF: `bell.fill` */
    val bell: ImageVector by lazy {
        sfIcon("sf_bell_fill") {
            path(fill = ink) {
                moveTo(12f, 2.5f)
                curveTo(12.6f, 2.5f, 13.1f, 2.9f, 13.1f, 3.5f)
                lineTo(13.1f, 4.1f)
                curveTo(16.1f, 4.6f, 18.2f, 7.2f, 18.2f, 10.4f)
                lineTo(18.2f, 14.3f)
                lineTo(19.8f, 16.4f)
                curveTo(20.2f, 16.9f, 19.8f, 17.7f, 19.1f, 17.7f)
                lineTo(4.9f, 17.7f)
                curveTo(4.2f, 17.7f, 3.8f, 16.9f, 4.2f, 16.4f)
                lineTo(5.8f, 14.3f)
                lineTo(5.8f, 10.4f)
                curveTo(5.8f, 7.2f, 7.9f, 4.6f, 10.9f, 4.1f)
                lineTo(10.9f, 3.5f)
                curveTo(10.9f, 2.9f, 11.4f, 2.5f, 12f, 2.5f)
                close()
                // Clapper
                moveTo(9.4f, 18.9f)
                lineTo(14.6f, 18.9f)
                curveTo(14.4f, 20.4f, 13.3f, 21.5f, 12.0f, 21.5f)
                curveTo(10.7f, 21.5f, 9.6f, 20.4f, 9.4f, 18.9f)
                close()
            }
        }
    }

    /** SF: `bell.slash.fill` */
    val bellOff: ImageVector by lazy {
        sfIcon("sf_bell_slash_fill") {
            path(fill = ink) {
                // Upper-right bell dome above slash
                moveTo(12f, 2.5f)
                curveTo(12.6f, 2.5f, 13.1f, 2.9f, 13.1f, 3.5f)
                lineTo(13.1f, 4.1f)
                curveTo(16.1f, 4.6f, 18.2f, 7.2f, 18.2f, 10.4f)
                lineTo(18.2f, 13.9f)
                lineTo(8.1f, 5.4f)
                curveTo(9.0f, 4.7f, 9.9f, 4.3f, 10.9f, 4.1f)
                lineTo(10.9f, 3.5f)
                curveTo(10.9f, 2.9f, 11.4f, 2.5f, 12f, 2.5f)
                close()
                // Lower-left bell body below slash
                moveTo(5.8f, 8.7f)
                lineTo(16.5f, 17.7f)
                lineTo(4.9f, 17.7f)
                curveTo(4.2f, 17.7f, 3.8f, 16.9f, 4.2f, 16.4f)
                lineTo(5.8f, 14.3f)
                close()
                // Clapper
                moveTo(9.4f, 18.9f)
                lineTo(14.6f, 18.9f)
                curveTo(14.4f, 20.4f, 13.3f, 21.5f, 12.0f, 21.5f)
                curveTo(10.7f, 21.5f, 9.6f, 20.4f, 9.4f, 18.9f)
                close()
            }
            path(
                stroke = ink,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(3.4f, 3.4f); lineTo(20.6f, 20.6f)
            }
        }
    }

    /** SF: `pause.fill` (rounded vertical bars) */
    val pause: ImageVector by lazy {
        sfIcon("sf_pause_fill") {
            path(fill = ink) {
                // Left bar
                moveTo(6.2f, 4.4f)
                curveTo(6.2f, 3.7f, 6.8f, 3.2f, 7.5f, 3.2f)
                lineTo(9.5f, 3.2f)
                curveTo(10.2f, 3.2f, 10.8f, 3.7f, 10.8f, 4.4f)
                lineTo(10.8f, 19.6f)
                curveTo(10.8f, 20.3f, 10.2f, 20.8f, 9.5f, 20.8f)
                lineTo(7.5f, 20.8f)
                curveTo(6.8f, 20.8f, 6.2f, 20.3f, 6.2f, 19.6f)
                close()
                // Right bar
                moveTo(13.2f, 4.4f)
                curveTo(13.2f, 3.7f, 13.8f, 3.2f, 14.5f, 3.2f)
                lineTo(16.5f, 3.2f)
                curveTo(17.2f, 3.2f, 17.8f, 3.7f, 17.8f, 4.4f)
                lineTo(17.8f, 19.6f)
                curveTo(17.8f, 20.3f, 17.2f, 20.8f, 16.5f, 20.8f)
                lineTo(14.5f, 20.8f)
                curveTo(13.8f, 20.8f, 13.2f, 20.3f, 13.2f, 19.6f)
                close()
            }
        }
    }

    /** SF: `play.fill` (rounded-corner triangle) */
    val play: ImageVector by lazy {
        sfIcon("sf_play_fill") {
            path(fill = ink) {
                moveTo(6.4f, 4.5f)
                curveTo(6.4f, 3.4f, 7.6f, 2.7f, 8.6f, 3.3f)
                lineTo(19.6f, 10.4f)
                curveTo(20.5f, 11.0f, 20.5f, 12.4f, 19.6f, 13.0f)
                lineTo(8.6f, 20.1f)
                curveTo(7.6f, 20.7f, 6.4f, 20.0f, 6.4f, 18.9f)
                close()
            }
        }
    }

    /** SF: `backward.fill` (twin rounded triangles) */
    val back: ImageVector by lazy {
        sfIcon("sf_backward_fill") {
            path(fill = ink) {
                // Left triangle
                moveTo(11.3f, 6.4f)
                curveTo(11.3f, 5.6f, 10.4f, 5.1f, 9.7f, 5.5f)
                lineTo(2.4f, 10.9f)
                curveTo(1.8f, 11.4f, 1.8f, 12.6f, 2.4f, 13.1f)
                lineTo(9.7f, 18.5f)
                curveTo(10.4f, 18.9f, 11.3f, 18.4f, 11.3f, 17.6f)
                close()
                // Right triangle
                moveTo(21.4f, 6.4f)
                curveTo(21.4f, 5.6f, 20.5f, 5.1f, 19.8f, 5.5f)
                lineTo(12.5f, 10.9f)
                curveTo(11.9f, 11.4f, 11.9f, 12.6f, 12.5f, 13.1f)
                lineTo(19.8f, 18.5f)
                curveTo(20.5f, 18.9f, 21.4f, 18.4f, 21.4f, 17.6f)
                close()
            }
        }
    }

    /** SF: `forward.fill` (twin rounded triangles) */
    val forward: ImageVector by lazy {
        sfIcon("sf_forward_fill") {
            path(fill = ink) {
                // Left triangle
                moveTo(2.6f, 6.4f)
                curveTo(2.6f, 5.6f, 3.5f, 5.1f, 4.2f, 5.5f)
                lineTo(11.5f, 10.9f)
                curveTo(12.1f, 11.4f, 12.1f, 12.6f, 11.5f, 13.1f)
                lineTo(4.2f, 18.5f)
                curveTo(3.5f, 18.9f, 2.6f, 18.4f, 2.6f, 17.6f)
                close()
                // Right triangle
                moveTo(12.7f, 6.4f)
                curveTo(12.7f, 5.6f, 13.6f, 5.1f, 14.3f, 5.5f)
                lineTo(21.6f, 10.9f)
                curveTo(22.2f, 11.4f, 22.2f, 12.6f, 21.6f, 13.1f)
                lineTo(14.3f, 18.5f)
                curveTo(13.6f, 18.9f, 12.7f, 18.4f, 12.7f, 17.6f)
                close()
            }
        }
    }

    /** SF: `airplayaudio` (triangle base + 3 concentric audio rings) */
    val airplay: ImageVector by lazy {
        sfIcon("sf_airplayaudio") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                // Outer arc
                moveTo(5.6f, 16.5f)
                curveTo(3.4f, 13.8f, 3.4f, 9.7f, 5.8f, 6.9f)
                curveTo(9.1f, 3.1f, 14.9f, 3.1f, 18.2f, 6.9f)
                curveTo(20.6f, 9.7f, 20.6f, 13.8f, 18.4f, 16.5f)
                // Middle arc
                moveTo(7.9f, 14.6f)
                curveTo(6.5f, 12.8f, 6.6f, 10.2f, 8.2f, 8.5f)
                curveTo(10.3f, 6.2f, 13.7f, 6.2f, 15.8f, 8.5f)
                curveTo(17.4f, 10.2f, 17.5f, 12.8f, 16.1f, 14.6f)
                // Inner arc
                moveTo(10.2f, 12.6f)
                curveTo(9.6f, 11.6f, 9.9f, 10.2f, 10.9f, 9.6f)
                curveTo(11.6f, 9.2f, 12.4f, 9.2f, 13.1f, 9.6f)
                curveTo(14.1f, 10.2f, 14.4f, 11.6f, 13.8f, 12.6f)
            }
            // Filled AirPlay pointer triangle
            path(fill = ink) {
                moveTo(12f, 14.0f)
                lineTo(16.7f, 20.2f)
                curveTo(17.0f, 20.6f, 16.7f, 21.1f, 16.2f, 21.1f)
                lineTo(7.8f, 21.1f)
                curveTo(7.3f, 21.1f, 7.0f, 20.6f, 7.3f, 20.2f)
                close()
            }
        }
    }

    /** SF: `arrow.clockwise` */
    val refresh: ImageVector by lazy {
        sfIcon("sf_arrow_clockwise") {
            path(
                stroke = ink,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19.2f, 10.2f)
                curveTo(18.5f, 6.8f, 15.5f, 4.2f, 11.9f, 4.2f)
                curveTo(7.8f, 4.2f, 4.5f, 7.5f, 4.5f, 11.6f)
                curveTo(4.5f, 15.7f, 7.8f, 19.0f, 11.9f, 19.0f)
                curveTo(15.0f, 19.0f, 17.7f, 17.1f, 18.8f, 14.4f)
            }
            path(
                stroke = ink,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(16.0f, 9.8f); lineTo(19.6f, 10.5f); lineTo(20.3f, 6.9f)
            }
        }
    }

    /** SF: `stop.fill` (rounded square) */
    val stop: ImageVector by lazy {
        sfIcon("sf_stop_fill") {
            path(fill = ink) {
                moveTo(5.6f, 4.0f)
                lineTo(18.4f, 4.0f)
                curveTo(19.3f, 4.0f, 20.0f, 4.7f, 20.0f, 5.6f)
                lineTo(20.0f, 18.4f)
                curveTo(20.0f, 19.3f, 19.3f, 20.0f, 18.4f, 20.0f)
                lineTo(5.6f, 20.0f)
                curveTo(4.7f, 20.0f, 4.0f, 19.3f, 4.0f, 18.4f)
                lineTo(4.0f, 5.6f)
                curveTo(4.0f, 4.7f, 4.7f, 4.0f, 5.6f, 4.0f)
                close()
            }
        }
    }

    /** SF: `stopwatch.fill` */
    val stopwatch: ImageVector by lazy {
        sfIcon("sf_stopwatch_fill") {
            // Top crown & side pusher
            path(fill = ink) {
                moveTo(9.8f, 2.0f)
                lineTo(14.2f, 2.0f)
                curveTo(14.6f, 2.0f, 15.0f, 2.4f, 15.0f, 2.8f)
                curveTo(15.0f, 3.2f, 14.6f, 3.6f, 14.2f, 3.6f)
                lineTo(12.8f, 3.6f)
                lineTo(12.8f, 4.7f)
                lineTo(11.2f, 4.7f)
                lineTo(11.2f, 3.6f)
                lineTo(9.8f, 3.6f)
                curveTo(9.4f, 3.6f, 9.0f, 3.2f, 9.0f, 2.8f)
                curveTo(9.0f, 2.4f, 9.4f, 2.0f, 9.8f, 2.0f)
                close()
            }
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(17.9f, 5.9f); lineTo(19.4f, 7.4f)
            }
            // Body with carved hand
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 4.9f)
                curveTo(7.42f, 4.9f, 3.7f, 8.62f, 3.7f, 13.2f)
                curveTo(3.7f, 17.78f, 7.42f, 21.5f, 12f, 21.5f)
                curveTo(16.58f, 21.5f, 20.3f, 17.78f, 20.3f, 13.2f)
                curveTo(20.3f, 8.62f, 16.58f, 4.9f, 12f, 4.9f)
                close()
                moveTo(12f, 7.8f)
                curveTo(12.48f, 7.8f, 12.85f, 8.17f, 12.85f, 8.65f)
                lineTo(12.85f, 13.2f)
                curveTo(12.85f, 13.68f, 12.48f, 14.05f, 12f, 14.05f)
                curveTo(11.52f, 14.05f, 11.15f, 13.68f, 11.15f, 13.2f)
                lineTo(11.15f, 8.65f)
                curveTo(11.15f, 8.17f, 11.52f, 7.8f, 12f, 7.8f)
                close()
            }
        }
    }

    /** SF: `timer` (circular dial with top stem and hand) */
    val timer: ImageVector by lazy {
        sfIcon("sf_timer") {
            path(
                stroke = ink,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
            ) {
                // Top stem
                moveTo(12f, 2.6f); lineTo(12f, 4.8f)
                moveTo(9.4f, 2.6f); lineTo(14.6f, 2.6f)
                // Open dial arc from 12 o'clock clockwise ~300 deg
                moveTo(12f, 4.8f)
                curveTo(16.6f, 4.8f, 20.3f, 8.5f, 20.3f, 13.1f)
                curveTo(20.3f, 17.7f, 16.6f, 21.4f, 12f, 21.4f)
                curveTo(7.4f, 21.4f, 3.7f, 17.7f, 3.7f, 13.1f)
                curveTo(3.7f, 10.6f, 4.8f, 8.3f, 6.6f, 6.8f)
                // Angled pointer needle
                moveTo(8.5f, 9.6f); lineTo(12f, 13.1f)
            }
        }
    }

    /** SF: `message.fill` */
    val chatbubble: ImageVector by lazy {
        sfIcon("sf_message_fill") {
            path(fill = ink) {
                moveTo(12f, 3.4f)
                curveTo(6.8f, 3.4f, 2.6f, 7.0f, 2.6f, 11.4f)
                curveTo(2.6f, 13.8f, 3.8f, 15.9f, 5.7f, 17.3f)
                curveTo(5.6f, 18.8f, 4.8f, 20.1f, 3.8f, 20.8f)
                curveTo(3.5f, 21.0f, 3.6f, 21.4f, 4.0f, 21.4f)
                curveTo(6.1f, 21.3f, 8.0f, 20.5f, 9.3f, 19.3f)
                curveTo(10.2f, 19.5f, 11.1f, 19.6f, 12f, 19.6f)
                curveTo(17.2f, 19.6f, 21.4f, 16.0f, 21.4f, 11.4f)
                curveTo(21.4f, 7.0f, 17.2f, 3.4f, 12f, 3.4f)
                close()
            }
        }
    }

    /** SF: `iphone.radiowaves.left.and.right` */
    val vibrate: ImageVector by lazy {
        sfIcon("sf_iphone_vibrate") {
            path(fill = ink) {
                moveTo(8.5f, 4.0f)
                lineTo(15.5f, 4.0f)
                curveTo(16.3f, 4.0f, 17.0f, 4.7f, 17.0f, 5.5f)
                lineTo(17.0f, 18.5f)
                curveTo(17.0f, 19.3f, 16.3f, 20.0f, 15.5f, 20.0f)
                lineTo(8.5f, 20.0f)
                curveTo(7.7f, 20.0f, 7.0f, 19.3f, 7.0f, 18.5f)
                lineTo(7.0f, 5.5f)
                curveTo(7.0f, 4.7f, 7.7f, 4.0f, 8.5f, 4.0f)
                close()
            }
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4.2f, 8.2f); curveTo(3.2f, 10.5f, 3.2f, 13.5f, 4.2f, 15.8f)
                moveTo(19.8f, 8.2f); curveTo(20.8f, 10.5f, 20.8f, 13.5f, 19.8f, 15.8f)
            }
        }
    }

    /** SF: `personalhotspot` (interlocking diagonal double chain-link rings) */
    val hotspot: ImageVector by lazy {
        sfIcon("sf_personalhotspot") {
            path(
                stroke = ink,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Upper-left ring (continuous over upper-right crossing, broken around lower-left crossing)
                moveTo(6.13f, 14.02f)
                arcTo(
                    horizontalEllipseRadius = 5.8f,
                    verticalEllipseRadius = 4.5f,
                    theta = 0f,
                    isMoreThanHalf = true,
                    isPositiveArc = true,
                    x1 = 12.44f,
                    y1 = 13.93f,
                )
                // Lower-right ring (continuous through lower-left crossing, broken around upper-right crossing)
                moveTo(17.87f, 9.98f)
                arcTo(
                    horizontalEllipseRadius = 5.8f,
                    verticalEllipseRadius = 4.5f,
                    theta = 0f,
                    isMoreThanHalf = true,
                    isPositiveArc = true,
                    x1 = 11.56f,
                    y1 = 10.07f,
                )
            }
        }
    }

    /** SF: `mic.fill` */
    val mic: ImageVector by lazy {
        sfIcon("sf_mic_fill") {
            path(fill = ink) {
                moveTo(12f, 2.6f)
                curveTo(10.2f, 2.6f, 8.8f, 4.0f, 8.8f, 5.8f)
                lineTo(8.8f, 11.4f)
                curveTo(8.8f, 13.2f, 10.2f, 14.6f, 12f, 14.6f)
                curveTo(13.8f, 14.6f, 15.2f, 13.2f, 15.2f, 11.4f)
                lineTo(15.2f, 5.8f)
                curveTo(15.2f, 4.0f, 13.8f, 2.6f, 12f, 2.6f)
                close()
            }
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6.2f, 11.2f)
                curveTo(6.2f, 14.4f, 8.8f, 17.0f, 12f, 17.0f)
                curveTo(15.2f, 17.0f, 17.8f, 14.4f, 17.8f, 11.2f)
                moveTo(12f, 17.0f); lineTo(12f, 20.6f)
                moveTo(8.8f, 20.6f); lineTo(15.2f, 20.6f)
            }
        }
    }

    /** SF: `mic.slash.fill` */
    val micSlash: ImageVector by lazy {
        sfIcon("sf_mic_slash_fill") {
            path(fill = ink) {
                moveTo(12f, 2.6f)
                curveTo(10.2f, 2.6f, 8.8f, 4.0f, 8.8f, 5.8f)
                lineTo(8.8f, 7.6f)
                lineTo(15.2f, 14.0f)
                lineTo(15.2f, 5.8f)
                curveTo(15.2f, 4.0f, 13.8f, 2.6f, 12f, 2.6f)
                close()
            }
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(3.6f, 3.6f); lineTo(20.4f, 20.4f)
                moveTo(6.2f, 11.2f)
                curveTo(6.2f, 14.4f, 8.8f, 17.0f, 12f, 17.0f)
                moveTo(12f, 17.0f); lineTo(12f, 20.6f)
                moveTo(8.8f, 20.6f); lineTo(15.2f, 20.6f)
            }
        }
    }

    /** SF: `speaker.wave.2.fill` */
    val speakerWave: ImageVector by lazy {
        sfIcon("sf_speaker_wave") {
            path(fill = ink) {
                moveTo(4.0f, 9.2f)
                lineTo(7.4f, 9.2f)
                lineTo(11.8f, 5.2f)
                curveTo(12.3f, 4.7f, 13.1f, 5.1f, 13.1f, 5.8f)
                lineTo(13.1f, 18.2f)
                curveTo(13.1f, 18.9f, 12.3f, 19.3f, 11.8f, 18.8f)
                lineTo(7.4f, 14.8f)
                lineTo(4.0f, 14.8f)
                curveTo(3.2f, 14.8f, 2.6f, 14.2f, 2.6f, 13.4f)
                lineTo(2.6f, 10.6f)
                curveTo(2.6f, 9.8f, 3.2f, 9.2f, 4.0f, 9.2f)
                close()
            }
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(16.0f, 8.8f); curveTo(17.4f, 10.5f, 17.4f, 13.5f, 16.0f, 15.2f)
                moveTo(18.6f, 6.4f); curveTo(21.1f, 9.5f, 21.1f, 14.5f, 18.6f, 17.6f)
            }
        }
    }

    /** SF: `airpods` / wireless earbuds silhouette */
    val airpods: ImageVector by lazy {
        sfIcon("sf_airpods") {
            path(fill = ink) {
                // Left earbud
                moveTo(6.6f, 5.0f)
                curveTo(4.4f, 5.0f, 3.0f, 6.7f, 3.0f, 8.8f)
                curveTo(3.0f, 10.7f, 4.3f, 12.3f, 6.1f, 12.5f)
                lineTo(6.1f, 18.4f)
                curveTo(6.1f, 19.1f, 6.7f, 19.7f, 7.4f, 19.7f)
                curveTo(8.1f, 19.7f, 8.7f, 19.1f, 8.7f, 18.4f)
                lineTo(8.7f, 8.7f)
                curveTo(8.7f, 6.6f, 8.0f, 5.0f, 6.6f, 5.0f)
                close()
                // Right earbud
                moveTo(17.4f, 5.0f)
                curveTo(16.0f, 5.0f, 15.3f, 6.6f, 15.3f, 8.7f)
                lineTo(15.3f, 18.4f)
                curveTo(15.3f, 19.1f, 15.9f, 19.7f, 16.6f, 19.7f)
                curveTo(17.3f, 19.7f, 17.9f, 19.1f, 17.9f, 18.4f)
                lineTo(17.9f, 12.5f)
                curveTo(19.7f, 12.3f, 21.0f, 10.7f, 21.0f, 8.8f)
                curveTo(21.0f, 6.7f, 19.6f, 5.0f, 17.4f, 5.0f)
                close()
            }
        }
    }

    /** SF: `chevron.down` */
    val chevronDown: ImageVector by lazy {
        sfIcon("sf_chevron_down") {
            path(
                stroke = ink,
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.0f, 9.2f); lineTo(12.0f, 15.2f); lineTo(18.0f, 9.2f)
            }
        }
    }

    /** SF: `chevron.left` */
    val chevronLeft: ImageVector by lazy {
        sfIcon("sf_chevron_left") {
            path(
                stroke = ink,
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.0f, 6.0f); lineTo(9.0f, 12.0f); lineTo(15.0f, 18.0f)
            }
        }
    }

    /** SF: `chevron.right` */
    val chevronRight: ImageVector by lazy {
        sfIcon("sf_chevron_right") {
            path(
                stroke = ink,
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.0f, 6.0f); lineTo(15.0f, 12.0f); lineTo(9.0f, 18.0f)
            }
        }
    }

    /** SF: `arrow.up.forward.square` */
    val openExternal: ImageVector by lazy {
        sfIcon("sf_arrow_up_forward_square") {
            path(
                stroke = ink,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(11.0f, 5.0f)
                lineTo(6.5f, 5.0f)
                curveTo(5.1f, 5.0f, 4.0f, 6.1f, 4.0f, 7.5f)
                lineTo(4.0f, 17.5f)
                curveTo(4.0f, 18.9f, 5.1f, 20.0f, 6.5f, 20.0f)
                lineTo(16.5f, 20.0f)
                curveTo(17.9f, 20.0f, 19.0f, 18.9f, 19.0f, 17.5f)
                lineTo(19.0f, 13.0f)
                moveTo(14.5f, 4.2f); lineTo(19.8f, 4.2f); lineTo(19.8f, 9.5f)
                moveTo(19.5f, 4.5f); lineTo(11.5f, 12.5f)
            }
        }
    }

    /** SF: `camera.fill` */
    val camera: ImageVector by lazy {
        sfIcon("sf_camera_fill") {
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(8.5f, 4.5f)
                lineTo(15.5f, 4.5f)
                lineTo(16.9f, 6.8f)
                lineTo(19.5f, 6.8f)
                curveTo(20.9f, 6.8f, 22.0f, 7.9f, 22.0f, 9.3f)
                lineTo(22.0f, 18.0f)
                curveTo(22.0f, 19.4f, 20.9f, 20.5f, 19.5f, 20.5f)
                lineTo(4.5f, 20.5f)
                curveTo(3.1f, 20.5f, 2.0f, 19.4f, 2.0f, 18.0f)
                lineTo(2.0f, 9.3f)
                curveTo(2.0f, 7.9f, 3.1f, 6.8f, 4.5f, 6.8f)
                lineTo(7.1f, 6.8f)
                close()
                // Lens ring cutout
                moveTo(12f, 9.4f)
                curveTo(9.8f, 9.4f, 8.0f, 11.2f, 8.0f, 13.4f)
                curveTo(8.0f, 15.6f, 9.8f, 17.4f, 12f, 17.4f)
                curveTo(14.2f, 17.4f, 16.0f, 15.6f, 16.0f, 13.4f)
                curveTo(16.0f, 11.2f, 14.2f, 9.4f, 12f, 9.4f)
                close()
            }
        }
    }

    /** SF: `viewfinder` (rounded brackets for screenshot) */
    val screenshot: ImageVector by lazy {
        sfIcon("sf_viewfinder") {
            path(
                stroke = ink,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.0f, 8.5f); lineTo(4.0f, 6.2f); curveTo(4.0f, 5.0f, 5.0f, 4.0f, 6.2f, 4.0f); lineTo(8.5f, 4.0f)
                moveTo(15.5f, 4.0f); lineTo(17.8f, 4.0f); curveTo(19.0f, 4.0f, 20.0f, 5.0f, 20.0f, 6.2f); lineTo(20.0f, 8.5f)
                moveTo(20.0f, 15.5f); lineTo(20.0f, 17.8f); curveTo(20.0f, 19.0f, 19.0f, 20.0f, 17.8f, 20.0f); lineTo(15.5f, 20.0f)
                moveTo(8.5f, 20.0f); lineTo(6.2f, 20.0f); curveTo(5.0f, 20.0f, 4.0f, 19.0f, 4.0f, 17.8f); lineTo(4.0f, 15.5f)
            }
        }
    }

    /** SF: `record.circle` (concentric screen recording glyph) */
    val screenRecordDot: ImageVector by lazy {
        sfIcon("sf_record_circle") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
            ) {
                moveTo(12f, 3.0f)
                curveTo(7.03f, 3.0f, 3.0f, 7.03f, 3.0f, 12.0f)
                curveTo(3.0f, 16.97f, 7.03f, 21.0f, 12f, 21.0f)
                curveTo(16.97f, 21.0f, 21.0f, 16.97f, 21.0f, 12.0f)
                curveTo(21.0f, 7.03f, 16.97f, 3.0f, 12f, 3.0f)
                close()
            }
            path(fill = ink) {
                moveTo(12f, 7.0f)
                curveTo(9.24f, 7.0f, 7.0f, 9.24f, 7.0f, 12.0f)
                curveTo(7.0f, 14.76f, 9.24f, 17.0f, 12f, 17.0f)
                curveTo(14.76f, 17.0f, 17.0f, 14.76f, 17.0f, 12.0f)
                curveTo(17.0f, 9.24f, 14.76f, 7.0f, 12f, 7.0f)
                close()
            }
        }
    }

    /** SF: `heart` */
    val heart: ImageVector by lazy {
        sfIcon("sf_heart") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12.0f, 19.6f)
                curveTo(12.0f, 19.6f, 4.0f, 14.5f, 4.0f, 9.2f)
                curveTo(4.0f, 6.4f, 6.2f, 4.5f, 8.7f, 4.5f)
                curveTo(10.3f, 4.5f, 11.4f, 5.4f, 12.0f, 6.5f)
                curveTo(12.6f, 5.4f, 13.7f, 4.5f, 15.3f, 4.5f)
                curveTo(17.8f, 4.5f, 20.0f, 6.4f, 20.0f, 9.2f)
                curveTo(20.0f, 14.5f, 12.0f, 19.6f, 12.0f, 19.6f)
                close()
            }
        }
    }

    /** SF: `heart.fill` */
    val heartFill: ImageVector by lazy {
        sfIcon("sf_heart_fill") {
            path(fill = ink) {
                moveTo(12.0f, 20.0f)
                curveTo(12.0f, 20.0f, 3.6f, 14.7f, 3.6f, 9.2f)
                curveTo(3.6f, 6.2f, 5.9f, 4.2f, 8.6f, 4.2f)
                curveTo(10.3f, 4.2f, 11.4f, 5.1f, 12.0f, 6.2f)
                curveTo(12.6f, 5.1f, 13.7f, 4.2f, 15.4f, 4.2f)
                curveTo(18.1f, 4.2f, 20.4f, 6.2f, 20.4f, 9.2f)
                curveTo(20.4f, 14.7f, 12.0f, 20.0f, 12.0f, 20.0f)
                close()
            }
        }
    }

    /** SF: `heart.slash` */
    val heartSlash: ImageVector by lazy {
        sfIcon("sf_heart_slash") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12.0f, 19.6f)
                curveTo(12.0f, 19.6f, 4.0f, 14.5f, 4.0f, 9.2f)
                curveTo(4.0f, 7.6f, 4.7f, 6.3f, 5.8f, 5.4f)
                moveTo(9.8f, 4.7f)
                curveTo(10.9f, 4.9f, 11.6f, 5.6f, 12.0f, 6.5f)
                curveTo(12.6f, 5.4f, 13.7f, 4.5f, 15.3f, 4.5f)
                curveTo(17.8f, 4.5f, 20.0f, 6.4f, 20.0f, 9.2f)
                curveTo(20.0f, 11.9f, 17.8f, 14.6f, 15.6f, 16.6f)
                moveTo(3.5f, 3.5f); lineTo(20.5f, 20.5f)
            }
        }
    }

    /** SF: `gearshape.fill` */
    val gear: ImageVector by lazy {
        sfIcon("sf_gearshape_fill") {
            path(fill = ink, pathFillType = PathFillType.EvenOdd) {
                moveTo(10.4f, 2.5f)
                lineTo(13.6f, 2.5f)
                lineTo(14.1f, 4.8f)
                curveTo(14.8f, 5.0f, 15.4f, 5.3f, 16.0f, 5.7f)
                lineTo(18.1f, 4.6f)
                lineTo(20.3f, 6.8f)
                lineTo(19.2f, 8.9f)
                curveTo(19.6f, 9.5f, 19.9f, 10.1f, 20.1f, 10.8f)
                lineTo(22.4f, 11.3f)
                lineTo(22.4f, 14.5f)
                lineTo(20.1f, 15.0f)
                curveTo(19.9f, 15.7f, 19.6f, 16.3f, 19.2f, 16.9f)
                lineTo(20.3f, 19.0f)
                lineTo(18.1f, 21.2f)
                lineTo(16.0f, 20.1f)
                curveTo(15.4f, 20.5f, 14.8f, 20.8f, 14.1f, 21.0f)
                lineTo(13.6f, 23.3f)
                lineTo(10.4f, 23.3f)
                lineTo(9.9f, 21.0f)
                curveTo(9.2f, 20.8f, 8.6f, 20.5f, 8.0f, 20.1f)
                lineTo(5.9f, 21.2f)
                lineTo(3.7f, 19.0f)
                lineTo(4.8f, 16.9f)
                curveTo(4.4f, 16.3f, 4.1f, 15.7f, 3.9f, 15.0f)
                lineTo(1.6f, 14.5f)
                lineTo(1.6f, 11.3f)
                lineTo(3.9f, 10.8f)
                curveTo(4.1f, 10.1f, 4.4f, 9.5f, 4.8f, 8.9f)
                lineTo(3.7f, 6.8f)
                lineTo(5.9f, 4.6f)
                lineTo(8.0f, 5.7f)
                curveTo(8.6f, 5.3f, 9.2f, 5.0f, 9.9f, 4.8f)
                close()
                // Center hole
                moveTo(12.0f, 9.2f)
                curveTo(10.0f, 9.2f, 8.3f, 10.9f, 8.3f, 12.9f)
                curveTo(8.3f, 14.9f, 10.0f, 16.6f, 12.0f, 16.6f)
                curveTo(14.0f, 16.6f, 15.7f, 14.9f, 15.7f, 12.9f)
                curveTo(15.7f, 10.9f, 14.0f, 9.2f, 12.0f, 9.2f)
                close()
            }
        }
    }

    /** SF: `sun.max.fill` */
    val sun: ImageVector by lazy {
        sfIcon("sf_sun_max_fill") {
            path(fill = ink) {
                moveTo(12f, 7.2f)
                curveTo(9.35f, 7.2f, 7.2f, 9.35f, 7.2f, 12f)
                curveTo(7.2f, 14.65f, 9.35f, 16.8f, 12f, 16.8f)
                curveTo(14.65f, 16.8f, 16.8f, 14.65f, 16.8f, 12f)
                curveTo(16.8f, 9.35f, 14.65f, 7.2f, 12f, 7.2f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 2.2f); lineTo(12f, 4.4f)
                moveTo(12f, 19.6f); lineTo(12f, 21.8f)
                moveTo(2.2f, 12f); lineTo(4.4f, 12f)
                moveTo(19.6f, 12f); lineTo(21.8f, 12f)
                moveTo(5.1f, 5.1f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(18.9f, 18.9f)
                moveTo(18.9f, 5.1f); lineTo(17.3f, 6.7f)
                moveTo(6.7f, 17.3f); lineTo(5.1f, 18.9f)
            }
        }
    }

    /** SF: `cloud.fill` */
    val cloud: ImageVector by lazy {
        sfIcon("sf_cloud_fill") {
            path(fill = ink) {
                moveTo(7.0f, 19.0f)
                lineTo(17.5f, 19.0f)
                curveTo(19.9f, 19.0f, 21.8f, 17.1f, 21.8f, 14.7f)
                curveTo(21.8f, 12.6f, 20.2f, 10.8f, 18.1f, 10.5f)
                curveTo(17.5f, 7.1f, 14.5f, 4.6f, 10.9f, 4.6f)
                curveTo(7.0f, 4.6f, 3.8f, 7.7f, 3.6f, 11.5f)
                curveTo(2.4f, 12.3f, 1.8f, 13.6f, 1.8f, 15.0f)
                curveTo(1.8f, 17.2f, 3.6f, 19.0f, 7.0f, 19.0f)
                close()
            }
        }
    }

    /** SF: `wind` */
    val wind: ImageVector by lazy {
        sfIcon("sf_wind") {
            path(stroke = ink, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(3.0f, 9.2f); lineTo(15.2f, 9.2f)
                curveTo(17.0f, 9.2f, 18.2f, 8.0f, 18.2f, 6.4f)
                curveTo(18.2f, 4.9f, 17.0f, 3.8f, 15.5f, 3.8f)
                curveTo(14.3f, 3.8f, 13.3f, 4.5f, 13.0f, 5.5f)
                moveTo(3.0f, 13.0f); lineTo(19.0f, 13.0f)
                curveTo(20.6f, 13.0f, 21.8f, 14.2f, 21.8f, 15.7f)
                curveTo(21.8f, 17.2f, 20.6f, 18.4f, 19.0f, 18.4f)
                curveTo(17.6f, 18.4f, 16.6f, 17.6f, 16.3f, 16.5f)
                moveTo(3.0f, 16.8f); lineTo(11.5f, 16.8f)
            }
        }
    }

    /** SF: `drop.fill` */
    val drop: ImageVector by lazy {
        sfIcon("sf_drop_fill") {
            path(fill = ink) {
                moveTo(12.0f, 2.8f)
                curveTo(12.0f, 2.8f, 5.2f, 10.6f, 5.2f, 15.0f)
                curveTo(5.2f, 18.8f, 8.2f, 21.6f, 12.0f, 21.6f)
                curveTo(15.8f, 21.6f, 18.8f, 18.8f, 18.8f, 15.0f)
                curveTo(18.8f, 10.6f, 12.0f, 2.8f, 12.0f, 2.8f)
                close()
            }
        }
    }

    /** SF: `snowflake` */
    val snowflake: ImageVector by lazy {
        sfIcon("sf_snowflake") {
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 2.6f); lineTo(12f, 21.4f)
                moveTo(3.9f, 7.3f); lineTo(20.1f, 16.7f)
                moveTo(20.1f, 7.3f); lineTo(3.9f, 16.7f)
                moveTo(9.8f, 4.6f); lineTo(12f, 6.4f); lineTo(14.2f, 4.6f)
                moveTo(9.8f, 19.4f); lineTo(12f, 17.6f); lineTo(14.2f, 19.4f)
            }
        }
    }

    /** SF: `cloud.bolt.fill` */
    val thunder: ImageVector by lazy {
        sfIcon("sf_cloud_bolt_fill") {
            path(fill = ink) {
                moveTo(6.8f, 15.2f)
                lineTo(17.5f, 15.2f)
                curveTo(19.6f, 15.2f, 21.2f, 13.6f, 21.2f, 11.5f)
                curveTo(21.2f, 9.6f, 19.8f, 8.0f, 17.9f, 7.8f)
                curveTo(17.2f, 4.8f, 14.5f, 2.6f, 11.2f, 2.6f)
                curveTo(7.7f, 2.6f, 4.8f, 5.3f, 4.6f, 8.8f)
                curveTo(3.4f, 9.5f, 2.6f, 10.8f, 2.6f, 12.2f)
                curveTo(2.6f, 13.9f, 4.0f, 15.2f, 6.8f, 15.2f)
                close()
                moveTo(12.2f, 15.5f)
                lineTo(9.4f, 19.3f)
                lineTo(11.6f, 19.3f)
                lineTo(10.8f, 22.8f)
                lineTo(15.2f, 18.0f)
                lineTo(12.9f, 18.0f)
                close()
            }
        }
    }

    /** SF: `square.grid.2x2.fill` */
    val apps: ImageVector by lazy {
        sfIcon("sf_square_grid_2x2_fill") {
            path(fill = ink) {
                // Top-left
                moveTo(4.0f, 5.5f); curveTo(4.0f, 4.67f, 4.67f, 4.0f, 5.5f, 4.0f); lineTo(9.5f, 4.0f)
                curveTo(10.33f, 4.0f, 11.0f, 4.67f, 11.0f, 5.5f); lineTo(11.0f, 9.5f)
                curveTo(11.0f, 10.33f, 10.33f, 11.0f, 9.5f, 11.0f); lineTo(5.5f, 11.0f)
                curveTo(4.67f, 11.0f, 4.0f, 10.33f, 4.0f, 9.5f); close()
                // Top-right
                moveTo(13.0f, 5.5f); curveTo(13.0f, 4.67f, 13.67f, 4.0f, 14.5f, 4.0f); lineTo(18.5f, 4.0f)
                curveTo(19.33f, 4.0f, 20.0f, 4.67f, 20.0f, 5.5f); lineTo(20.0f, 9.5f)
                curveTo(20.0f, 10.33f, 19.33f, 11.0f, 18.5f, 11.0f); lineTo(14.5f, 11.0f)
                curveTo(13.67f, 11.0f, 13.0f, 10.33f, 13.0f, 9.5f); close()
                // Bottom-left
                moveTo(4.0f, 14.5f); curveTo(4.0f, 13.67f, 4.67f, 13.0f, 5.5f, 13.0f); lineTo(9.5f, 13.0f)
                curveTo(10.33f, 13.0f, 11.0f, 13.67f, 11.0f, 14.5f); lineTo(11.0f, 18.5f)
                curveTo(11.0f, 19.33f, 10.33f, 20.0f, 9.5f, 20.0f); lineTo(5.5f, 20.0f)
                curveTo(4.67f, 20.0f, 4.0f, 19.33f, 4.0f, 18.5f); close()
                // Bottom-right
                moveTo(13.0f, 14.5f); curveTo(13.0f, 13.67f, 13.67f, 13.0f, 14.5f, 13.0f); lineTo(18.5f, 13.0f)
                curveTo(19.33f, 13.0f, 20.0f, 13.67f, 20.0f, 14.5f); lineTo(20.0f, 18.5f)
                curveTo(20.0f, 19.33f, 19.33f, 20.0f, 18.5f, 20.0f); lineTo(14.5f, 20.0f)
                curveTo(13.67f, 20.0f, 13.0f, 19.33f, 13.0f, 18.5f); close()
            }
        }
    }
}
