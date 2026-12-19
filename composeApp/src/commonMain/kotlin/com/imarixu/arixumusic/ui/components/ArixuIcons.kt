package com.imarixu.arixumusic.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Iconografía vectorial ligera y 100% multiplataforma (sin sobrecargar el bundle Web/PWA).
 */
object ArixuIcons {

    val Home: ImageVector by lazy {
        icon("Home") {
            moveTo(10f, 20f)
            verticalLineTo(14f)
            horizontalLineTo(14f)
            verticalLineTo(20f)
            horizontalLineTo(19f)
            verticalLineTo(12f)
            horizontalLineTo(22f)
            lineTo(12f, 3f)
            lineTo(2f, 12f)
            horizontalLineTo(5f)
            verticalLineTo(20f)
            close()
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            moveTo(15.5f, 14f)
            horizontalLineTo(14.71f)
            lineTo(14.43f, 13.73f)
            curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f)
            curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
            curveTo(5.91f, 3f, 3f, 5.91f, 3f, 9.5f)
            curveTo(3f, 13.09f, 5.91f, 16f, 9.5f, 16f)
            curveTo(11.11f, 16f, 12.59f, 15.41f, 13.73f, 14.43f)
            lineTo(14f, 14.71f)
            verticalLineTo(15.5f)
            lineTo(19f, 20.49f)
            lineTo(20.49f, 19f)
            lineTo(15.5f, 14f)
            close()
            moveTo(9.5f, 14f)
            curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
            curveTo(5f, 7.01f, 7.01f, 5f, 9.5f, 5f)
            curveTo(11.99f, 5f, 14f, 7.01f, 14f, 9.5f)
            curveTo(14f, 11.99f, 11.99f, 14f, 9.5f, 14f)
            close()
        }
    }

    val Library: ImageVector by lazy {
        icon("Library") {
            moveTo(4f, 6f)
            horizontalLineTo(2f)
            verticalLineTo(20f)
            curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f)
            horizontalLineTo(18f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            verticalLineTo(6f)
            close()
            moveTo(20f, 2f)
            horizontalLineTo(8f)
            curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
            verticalLineTo(16f)
            curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f)
            horizontalLineTo(20f)
            curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
            verticalLineTo(4f)
            curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
            close()
            moveTo(18f, 7f)
            horizontalLineTo(15f)
            verticalLineTo(12.5f)
            curveTo(15f, 13.88f, 13.88f, 15f, 12.5f, 15f)
            curveTo(11.12f, 15f, 10f, 13.88f, 10f, 12.5f)
            curveTo(10f, 11.12f, 11.12f, 10f, 12.5f, 10f)
            curveTo(13.07f, 10f, 13.58f, 10.19f, 14f, 10.51f)
            verticalLineTo(5f)
            horizontalLineTo(18f)
            verticalLineTo(7f)
            close()
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            moveTo(8f, 5f)
            verticalLineTo(19f)
            lineTo(19f, 12f)
            close()
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            moveTo(6f, 5f)
            horizontalLineTo(10f)
            verticalLineTo(19f)
            horizontalLineTo(6f)
            close()
            moveTo(14f, 5f)
            horizontalLineTo(18f)
            verticalLineTo(19f)
            horizontalLineTo(14f)
            close()
        }
    }

    val SkipNext: ImageVector by lazy {
        icon("SkipNext") {
            moveTo(6f, 18f)
            lineTo(14.5f, 12f)
            lineTo(6f, 6f)
            verticalLineTo(18f)
            close()
            moveTo(16f, 6f)
            verticalLineTo(18f)
            horizontalLineTo(18f)
            verticalLineTo(6f)
            close()
        }
    }

    val SkipPrevious: ImageVector by lazy {
        icon("SkipPrevious") {
            moveTo(6f, 6f)
            horizontalLineTo(8f)
            verticalLineTo(18f)
            horizontalLineTo(6f)
            close()
            moveTo(9.5f, 12f)
            lineTo(18f, 18f)
            verticalLineTo(6f)
            close()
        }
    }

    val Shuffle: ImageVector by lazy {
        icon("Shuffle") {
            moveTo(10.59f, 9.17f)
            lineTo(5.41f, 4f)
            lineTo(4f, 5.41f)
            lineTo(9.17f, 10.58f)
            lineTo(10.59f, 9.17f)
            close()
            moveTo(14.5f, 4f)
            lineTo(16.54f, 6.04f)
            lineTo(4f, 18.59f)
            lineTo(5.41f, 20f)
            lineTo(17.96f, 7.46f)
            lineTo(20f, 9.5f)
            verticalLineTo(4f)
            horizontalLineTo(14.5f)
            close()
            moveTo(14.83f, 13.41f)
            lineTo(13.42f, 14.82f)
            lineTo(16.55f, 17.95f)
            lineTo(14.5f, 20f)
            horizontalLineTo(20f)
            verticalLineTo(14.5f)
            lineTo(17.96f, 16.54f)
            lineTo(14.83f, 13.41f)
            close()
        }
    }

    val Repeat: ImageVector by lazy {
        icon("Repeat") {
            moveTo(7f, 7f)
            horizontalLineTo(17f)
            verticalLineTo(10f)
            lineTo(21f, 6f)
            lineTo(17f, 2f)
            verticalLineTo(5f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(7f)
            verticalLineTo(7f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(14f)
            lineTo(3f, 18f)
            lineTo(7f, 22f)
            verticalLineTo(19f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            close()
        }
    }

    val RepeatOne: ImageVector by lazy {
        icon("RepeatOne") {
            moveTo(7f, 7f)
            horizontalLineTo(17f)
            verticalLineTo(10f)
            lineTo(21f, 6f)
            lineTo(17f, 2f)
            verticalLineTo(5f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(7f)
            verticalLineTo(7f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(14f)
            lineTo(3f, 18f)
            lineTo(7f, 22f)
            verticalLineTo(19f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            close()
            moveTo(13f, 15f)
            verticalLineTo(9f)
            horizontalLineTo(12f)
            lineTo(10f, 10f)
            verticalLineTo(11.2f)
            horizontalLineTo(11.5f)
            verticalLineTo(15f)
            close()
        }
    }

    val HeartFilled: ImageVector by lazy {
        icon("HeartFilled") {
            moveTo(12f, 21.35f)
            lineTo(10.55f, 20.03f)
            curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f)
            curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f)
            curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.09f)
            curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
            curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f)
            curveTo(22f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f)
            lineTo(12f, 21.35f)
            close()
        }
    }

    val HeartOutline: ImageVector by lazy {
        icon("HeartOutline") {
            moveTo(16.5f, 3f)
            curveTo(14.76f, 3f, 13.09f, 3.81f, 12f, 5.09f)
            curveTo(10.91f, 3.81f, 9.24f, 3f, 7.5f, 3f)
            curveTo(4.42f, 3f, 2f, 5.42f, 2f, 8.5f)
            curveTo(2f, 12.28f, 5.4f, 15.36f, 10.55f, 20.04f)
            lineTo(12f, 21.35f)
            lineTo(13.45f, 20.03f)
            curveTo(18.6f, 15.36f, 22f, 12.28f, 22f, 8.5f)
            curveTo(22f, 5.42f, 19.58f, 3f, 16.5f, 3f)
            close()
            moveTo(12.1f, 18.55f)
            lineTo(12f, 18.65f)
            lineTo(11.9f, 18.55f)
            curveTo(7.14f, 14.24f, 4f, 11.39f, 4f, 8.5f)
            curveTo(4f, 6.5f, 5.5f, 5f, 7.5f, 5f)
            curveTo(9.04f, 5f, 10.54f, 5.99f, 11.07f, 7.36f)
            horizontalLineTo(12.94f)
            curveTo(13.46f, 5.99f, 14.96f, 5f, 16.5f, 5f)
            curveTo(18.5f, 5f, 20f, 6.5f, 20f, 8.5f)
            curveTo(20f, 11.39f, 16.86f, 14.24f, 12.1f, 18.55f)
            close()
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        icon("BookmarkFilled") {
            moveTo(17f, 3f)
            horizontalLineTo(7f)
            curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
            verticalLineTo(21f)
            lineTo(12f, 18f)
            lineTo(19f, 21f)
            verticalLineTo(5f)
            curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
            close()
        }
    }

    val BookmarkOutline: ImageVector by lazy {
        icon("BookmarkOutline") {
            moveTo(17f, 3f)
            horizontalLineTo(7f)
            curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
            verticalLineTo(21f)
            lineTo(12f, 18f)
            lineTo(19f, 21f)
            verticalLineTo(5f)
            curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
            close()
            moveTo(17f, 18f)
            lineTo(12f, 15.82f)
            lineTo(7f, 18f)
            verticalLineTo(5f)
            horizontalLineTo(17f)
            verticalLineTo(18f)
            close()
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            moveTo(7.41f, 8.59f)
            lineTo(12f, 13.17f)
            lineTo(16.59f, 8.59f)
            lineTo(18f, 10f)
            lineTo(12f, 16f)
            lineTo(6f, 10f)
            close()
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            moveTo(20f, 11f)
            horizontalLineTo(7.83f)
            lineTo(13.42f, 5.41f)
            lineTo(12f, 4f)
            lineTo(4f, 12f)
            lineTo(12f, 20f)
            lineTo(13.41f, 18.59f)
            lineTo(7.83f, 13f)
            horizontalLineTo(20f)
            verticalLineTo(11f)
            close()
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            moveTo(19f, 6.41f)
            lineTo(17.59f, 5f)
            lineTo(12f, 10.59f)
            lineTo(6.41f, 5f)
            lineTo(5f, 6.41f)
            lineTo(10.59f, 12f)
            lineTo(5f, 17.59f)
            lineTo(6.41f, 19f)
            lineTo(12f, 13.41f)
            lineTo(17.59f, 19f)
            lineTo(19f, 17.59f)
            lineTo(13.41f, 12f)
            close()
        }
    }

    val MusicNote: ImageVector by lazy {
        icon("MusicNote") {
            moveTo(12f, 3f)
            verticalLineTo(13.55f)
            curveTo(11.41f, 13.21f, 10.73f, 13f, 10f, 13f)
            curveTo(7.79f, 13f, 6f, 14.79f, 6f, 17f)
            curveTo(6f, 19.21f, 7.79f, 21f, 10f, 21f)
            curveTo(12.21f, 21f, 14f, 19.21f, 14f, 17f)
            verticalLineTo(7f)
            horizontalLineTo(18f)
            verticalLineTo(3f)
            horizontalLineTo(12f)
            close()
        }
    }

    val Sparkles: ImageVector by lazy {
        icon("Sparkles") {
            moveTo(12f, 2f)
            lineTo(14.4f, 9.6f)
            lineTo(22f, 12f)
            lineTo(14.4f, 14.4f)
            lineTo(12f, 22f)
            lineTo(9.6f, 14.4f)
            lineTo(2f, 12f)
            lineTo(9.6f, 9.6f)
            close()
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            moveTo(19.14f, 12.94f)
            curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
            curveTo(19.2f, 11.68f, 19.18f, 11.36f, 19.13f, 11.06f)
            lineTo(21.16f, 9.48f)
            curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f)
            lineTo(19.36f, 5.55f)
            curveTo(19.24f, 5.33f, 18.99f, 5.26f, 18.77f, 5.33f)
            lineTo(16.38f, 6.29f)
            curveTo(15.88f, 5.91f, 15.35f, 5.59f, 14.76f, 5.35f)
            lineTo(14.4f, 2.81f)
            curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f)
            horizontalLineTo(10.08f)
            curveTo(9.84f, 2.4f, 9.65f, 2.57f, 9.61f, 2.81f)
            lineTo(9.25f, 5.35f)
            curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f)
            lineTo(5.24f, 5.33f)
            curveTo(5.02f, 5.25f, 4.77f, 5.33f, 4.65f, 5.55f)
            lineTo(2.74f, 8.87f)
            curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f)
            lineTo(4.89f, 11.06f)
            curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
            curveTo(4.8f, 12.31f, 4.82f, 12.64f, 4.87f, 12.94f)
            lineTo(2.84f, 14.52f)
            curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f)
            lineTo(4.64f, 18.45f)
            curveTo(4.76f, 18.67f, 5.01f, 18.74f, 5.23f, 18.67f)
            lineTo(7.62f, 17.71f)
            curveTo(8.12f, 18.09f, 8.65f, 18.41f, 9.24f, 18.65f)
            lineTo(9.6f, 21.19f)
            curveTo(9.65f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f)
            horizontalLineTo(13.92f)
            curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.39f, 21.19f)
            lineTo(14.75f, 18.65f)
            curveTo(15.34f, 18.41f, 15.88f, 18.09f, 16.37f, 17.71f)
            lineTo(18.76f, 18.67f)
            curveTo(18.98f, 18.75f, 19.23f, 18.67f, 19.35f, 18.45f)
            lineTo(21.27f, 15.13f)
            curveTo(21.39f, 14.91f, 21.34f, 14.66f, 21.15f, 14.52f)
            lineTo(19.14f, 12.94f)
            close()
            moveTo(12f, 15.6f)
            curveTo(10.02f, 15.6f, 8.4f, 13.98f, 8.4f, 12f)
            curveTo(8.4f, 10.02f, 10.02f, 8.4f, 12f, 8.4f)
            curveTo(13.98f, 8.4f, 15.6f, 10.02f, 15.6f, 12f)
            curveTo(15.6f, 13.98f, 13.98f, 15.6f, 12f, 15.6f)
            close()
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            moveTo(17.65f, 6.35f)
            curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
            curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
            curveTo(4.01f, 16.42f, 7.58f, 20f, 12f, 20f)
            curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
            horizontalLineTo(17.65f)
            curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
            curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
            curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f)
            curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
            lineTo(13f, 11f)
            horizontalLineTo(20f)
            verticalLineTo(4f)
            lineTo(17.65f, 6.35f)
            close()
        }
    }

    val Sun: ImageVector by lazy {
        icon("Sun") {
            // Círculo central del sol
            moveTo(12f, 7f)
            curveTo(9.24f, 7f, 7f, 9.24f, 7f, 12f)
            curveTo(7f, 14.76f, 9.24f, 17f, 12f, 17f)
            curveTo(14.76f, 17f, 17f, 14.76f, 17f, 12f)
            curveTo(17f, 9.24f, 14.76f, 7f, 12f, 7f)
            close()
            // Rayos cardinales
            moveTo(11f, 2f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(11f)
            close()
            moveTo(11f, 19f)
            horizontalLineTo(13f)
            verticalLineTo(22f)
            horizontalLineTo(11f)
            close()
            moveTo(2f, 11f)
            horizontalLineTo(5f)
            verticalLineTo(13f)
            horizontalLineTo(2f)
            close()
            moveTo(19f, 11f)
            horizontalLineTo(22f)
            verticalLineTo(13f)
            horizontalLineTo(19f)
            close()
            // Rayos diagonales
            moveTo(4.22f, 5.64f)
            lineTo(5.64f, 4.22f)
            lineTo(7.76f, 6.34f)
            lineTo(6.34f, 7.76f)
            close()
            moveTo(16.24f, 17.66f)
            lineTo(17.66f, 16.24f)
            lineTo(19.78f, 18.36f)
            lineTo(18.36f, 19.78f)
            close()
            moveTo(18.36f, 4.22f)
            lineTo(19.78f, 5.64f)
            lineTo(17.66f, 7.76f)
            lineTo(16.24f, 6.34f)
            close()
            moveTo(6.34f, 16.24f)
            lineTo(7.76f, 17.66f)
            lineTo(5.64f, 19.78f)
            lineTo(4.22f, 18.36f)
            close()
        }
    }

    val Moon: ImageVector by lazy {
        icon("Moon") {
            moveTo(12.3f, 3.05f)
            curveTo(7.75f, 3.22f, 4.1f, 6.96f, 4.1f, 11.55f)
            curveTo(4.1f, 16.25f, 7.91f, 20.05f, 12.6f, 20.05f)
            curveTo(16.32f, 20.05f, 19.48f, 17.66f, 20.64f, 14.34f)
            curveTo(19.63f, 14.71f, 18.54f, 14.91f, 17.4f, 14.91f)
            curveTo(12.42f, 14.91f, 8.39f, 10.88f, 8.39f, 5.9f)
            curveTo(8.39f, 4.88f, 8.56f, 3.91f, 8.87f, 3f)
            curveTo(10.01f, 3.03f, 11.16f, 3.01f, 12.3f, 3.05f)
            close()
        }
    }

    val History: ImageVector by lazy {
        icon("History") {
            moveTo(13f, 3f)
            curveTo(8.03f, 3f, 4f, 7.03f, 4f, 12f)
            horizontalLineTo(1f)
            lineTo(4.89f, 15.89f)
            lineTo(4.96f, 16.03f)
            lineTo(9f, 12f)
            horizontalLineTo(6f)
            curveTo(6f, 8.13f, 9.13f, 5f, 13f, 5f)
            curveTo(16.87f, 5f, 20f, 8.13f, 20f, 12f)
            curveTo(20f, 15.87f, 16.87f, 19f, 13f, 19f)
            curveTo(11.07f, 19f, 9.32f, 18.21f, 8.06f, 16.94f)
            lineTo(6.64f, 18.36f)
            curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f)
            curveTo(17.97f, 21f, 22f, 16.97f, 22f, 12f)
            curveTo(22f, 7.03f, 17.97f, 3f, 13f, 3f)
            close()
            moveTo(12f, 8f)
            verticalLineTo(13f)
            lineTo(16.28f, 15.54f)
            lineTo(17f, 14.33f)
            lineTo(13.5f, 12.25f)
            verticalLineTo(8f)
            horizontalLineTo(12f)
            close()
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            moveTo(12f, 2f)
            lineTo(4f, 5.5f)
            verticalLineTo(11.5f)
            curveTo(4f, 16.55f, 7.41f, 21.24f, 12f, 22.5f)
            curveTo(16.59f, 21.24f, 20f, 16.55f, 20f, 11.5f)
            verticalLineTo(5.5f)
            lineTo(12f, 2f)
            close()
            moveTo(12f, 11.99f)
            horizontalLineTo(18f)
            curveTo(17.47f, 15.65f, 15.1f, 18.93f, 12f, 20.13f)
            verticalLineTo(12f)
            horizontalLineTo(6f)
            verticalLineTo(6.8f)
            lineTo(12f, 4.18f)
            verticalLineTo(11.99f)
            close()
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            moveTo(6f, 19f)
            curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
            horizontalLineTo(16f)
            curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
            verticalLineTo(7f)
            horizontalLineTo(6f)
            verticalLineTo(19f)
            close()
            moveTo(19f, 4f)
            horizontalLineTo(15.5f)
            lineTo(14.5f, 3f)
            horizontalLineTo(9.5f)
            lineTo(8.5f, 4f)
            horizontalLineTo(5f)
            verticalLineTo(6f)
            horizontalLineTo(19f)
            verticalLineTo(4f)
            close()
        }
    }

    val MoreVert: ImageVector by lazy {
        icon("MoreVert") {
            moveTo(12f, 8f)
            curveTo(13.1f, 8f, 14f, 7.1f, 14f, 6f)
            curveTo(14f, 4.9f, 13.1f, 4f, 12f, 4f)
            curveTo(10.9f, 4f, 10f, 4.9f, 10f, 6f)
            curveTo(10f, 7.1f, 10.9f, 8f, 12f, 8f)
            close()
            moveTo(12f, 10f)
            curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
            curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
            curveTo(13.1f, 14f, 14f, 13.1f, 14f, 12f)
            curveTo(14f, 10.9f, 13.1f, 10f, 12f, 10f)
            close()
            moveTo(12f, 16f)
            curveTo(10.9f, 16f, 10f, 16.9f, 10f, 18f)
            curveTo(10f, 19.1f, 10.9f, 20f, 12f, 20f)
            curveTo(13.1f, 20f, 14f, 19.1f, 14f, 18f)
            curveTo(14f, 16.9f, 13.1f, 16f, 12f, 16f)
            close()
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 20f)
            curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
            close()
            moveTo(11f, 10f)
            horizontalLineTo(13f)
            verticalLineTo(17f)
            horizontalLineTo(11f)
            close()
            moveTo(11f, 7f)
            horizontalLineTo(13f)
            verticalLineTo(9f)
            horizontalLineTo(11f)
            close()
        }
    }

    val OpenInNew: ImageVector by lazy {
        icon("OpenInNew") {
            moveTo(19f, 19f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(12f)
            verticalLineTo(3f)
            horizontalLineTo(5f)
            curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(12f)
            horizontalLineTo(19f)
            verticalLineTo(19f)
            close()
            moveTo(14f, 3f)
            verticalLineTo(5f)
            horizontalLineTo(17.59f)
            lineTo(7.76f, 14.83f)
            lineTo(9.17f, 16.24f)
            lineTo(19f, 6.41f)
            verticalLineTo(10f)
            horizontalLineTo(21f)
            verticalLineTo(3f)
            horizontalLineTo(14f)
            close()
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            moveTo(16f, 1f)
            horizontalLineTo(4f)
            curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
            verticalLineTo(17f)
            horizontalLineTo(4f)
            verticalLineTo(3f)
            horizontalLineTo(16f)
            verticalLineTo(1f)
            close()
            moveTo(19f, 5f)
            horizontalLineTo(8f)
            curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
            verticalLineTo(21f)
            curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
            horizontalLineTo(19f)
            curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
            verticalLineTo(7f)
            curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
            close()
            moveTo(19f, 21f)
            horizontalLineTo(8f)
            verticalLineTo(7f)
            horizontalLineTo(19f)
            verticalLineTo(21f)
            close()
        }
    }

    val Code: ImageVector by lazy {
        icon("Code") {
            moveTo(9.4f, 16.6f)
            lineTo(4.8f, 12f)
            lineTo(9.4f, 7.4f)
            lineTo(8f, 6f)
            lineTo(2f, 12f)
            lineTo(8f, 18f)
            close()
            moveTo(14.6f, 16.6f)
            lineTo(19.2f, 12f)
            lineTo(14.6f, 7.4f)
            lineTo(16f, 6f)
            lineTo(22f, 12f)
            lineTo(16f, 18f)
            close()
        }
    }

    val WifiOff: ImageVector by lazy {
        icon("WifiOff") {
            moveTo(22.99f, 9f)
            curveTo(19.15f, 5.16f, 13.8f, 3.76f, 8.84f, 4.78f)
            lineTo(10.59f, 6.53f)
            curveTo(14.63f, 5.95f, 18.89f, 7.19f, 22f, 10.3f)
            lineTo(22.99f, 9f)
            close()
            moveTo(19.06f, 13.38f)
            lineTo(20.6f, 11.84f)
            curveTo(18.69f, 10.02f, 16.21f, 9.01f, 13.68f, 8.95f)
            lineTo(15.65f, 10.92f)
            curveTo(16.92f, 11.27f, 18.12f, 12.08f, 19.06f, 13.38f)
            close()
            moveTo(3.41f, 1.86f)
            lineTo(2f, 3.27f)
            lineTo(5.05f, 6.32f)
            curveTo(3.59f, 7.05f, 2.22f, 7.99f, 1f, 9f)
            lineTo(12f, 20f)
            lineTo(15.36f, 16.64f)
            lineTo(18.73f, 20f)
            lineTo(20.14f, 18.59f)
            lineTo(3.41f, 1.86f)
            close()
            moveTo(12f, 17.17f)
            lineTo(4.11f, 9.28f)
            curveTo(4.92f, 8.69f, 5.81f, 8.21f, 6.74f, 7.83f)
            lineTo(13.94f, 15.03f)
            lineTo(12f, 17.17f)
            close()
        }
    }

    val Compass: ImageVector by lazy {
        icon("Compass") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 20f)
            curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
            close()
            moveTo(6.5f, 17.5f)
            lineTo(14.01f, 14.01f)
            lineTo(17.5f, 6.5f)
            lineTo(9.99f, 9.99f)
            lineTo(6.5f, 17.5f)
            close()
            moveTo(12f, 10.9f)
            curveTo(12.61f, 10.9f, 13.1f, 11.39f, 13.1f, 12f)
            curveTo(13.1f, 12.61f, 12.61f, 13.1f, 12f, 13.1f)
            curveTo(11.39f, 13.1f, 10.9f, 12.61f, 10.9f, 12f)
            curveTo(10.9f, 11.39f, 11.39f, 10.9f, 12f, 10.9f)
            close()
        }
    }

    val QueueMusic: ImageVector by lazy {
        icon("QueueMusic") {
            moveTo(3f, 6f)
            horizontalLineTo(15f)
            verticalLineTo(8f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 10f)
            horizontalLineTo(15f)
            verticalLineTo(12f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 14f)
            horizontalLineTo(11f)
            verticalLineTo(16f)
            horizontalLineTo(3f)
            close()
            moveTo(17f, 6f)
            verticalLineTo(14.18f)
            curveTo(16.69f, 14.07f, 16.35f, 14f, 16f, 14f)
            curveTo(14.34f, 14f, 13f, 15.34f, 13f, 17f)
            curveTo(13f, 18.66f, 14.34f, 20f, 16f, 20f)
            curveTo(17.66f, 20f, 19f, 18.66f, 19f, 17f)
            verticalLineTo(9f)
            horizontalLineTo(22f)
            verticalLineTo(6f)
            horizontalLineTo(17f)
            close()
        }
    }

    val CenterFocus: ImageVector by lazy {
        icon("CenterFocus") {
            moveTo(12f, 8f)
            curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f)
            curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f)
            curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f)
            curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f)
            close()
            moveTo(12f, 14f)
            curveTo(10.9f, 14f, 10f, 13.1f, 10f, 12f)
            curveTo(10f, 10.9f, 10.9f, 10f, 12f, 10f)
            curveTo(13.1f, 10f, 14f, 10.9f, 14f, 12f)
            curveTo(14f, 13.1f, 13.1f, 14f, 12f, 14f)
            close()
            moveTo(11f, 2f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(11f)
            close()
            moveTo(11f, 19f)
            horizontalLineTo(13f)
            verticalLineTo(22f)
            horizontalLineTo(11f)
            close()
            moveTo(2f, 11f)
            horizontalLineTo(5f)
            verticalLineTo(13f)
            horizontalLineTo(2f)
            close()
            moveTo(19f, 11f)
            horizontalLineTo(22f)
            verticalLineTo(13f)
            horizontalLineTo(19f)
            close()
        }
    }

    val Language: ImageVector by lazy {
        icon("Language") {
            moveTo(11.99f, 2f)
            curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.47f, 22f, 11.99f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 11.99f, 2f)
            close()
            moveTo(18.92f, 8f)
            horizontalLineTo(15.97f)
            curveTo(15.65f, 6.75f, 15.19f, 5.55f, 14.59f, 4.44f)
            curveTo(16.43f, 5.07f, 17.96f, 6.35f, 18.92f, 8f)
            close()
            moveTo(12f, 4.04f)
            curveTo(12.83f, 5.24f, 13.48f, 6.57f, 13.91f, 8f)
            horizontalLineTo(10.09f)
            curveTo(10.52f, 6.57f, 11.17f, 5.24f, 12f, 4.04f)
            close()
            moveTo(4.26f, 14f)
            curveTo(4.1f, 13.36f, 4f, 12.69f, 4f, 12f)
            curveTo(4f, 11.31f, 4.1f, 10.64f, 4.26f, 10f)
            horizontalLineTo(7.64f)
            curveTo(7.56f, 10.66f, 7.5f, 11.32f, 7.5f, 12f)
            curveTo(7.5f, 12.68f, 7.56f, 13.34f, 7.64f, 14f)
            horizontalLineTo(4.26f)
            close()
            moveTo(5.08f, 16f)
            horizontalLineTo(8.03f)
            curveTo(8.35f, 17.25f, 8.81f, 18.45f, 9.41f, 19.56f)
            curveTo(7.57f, 18.93f, 6.04f, 17.66f, 5.08f, 16f)
            close()
            moveTo(8.03f, 8f)
            horizontalLineTo(5.08f)
            curveTo(6.04f, 6.34f, 7.57f, 5.07f, 9.41f, 4.44f)
            curveTo(8.81f, 5.55f, 8.35f, 6.75f, 8.03f, 8f)
            close()
            moveTo(12f, 19.96f)
            curveTo(11.17f, 18.76f, 10.52f, 17.43f, 10.09f, 16f)
            horizontalLineTo(13.91f)
            curveTo(13.48f, 17.43f, 12.83f, 18.76f, 12f, 19.96f)
            close()
            moveTo(14.34f, 14f)
            horizontalLineTo(9.66f)
            curveTo(9.57f, 13.34f, 9.5f, 12.68f, 9.5f, 12f)
            curveTo(9.5f, 11.32f, 9.57f, 10.65f, 9.66f, 10f)
            horizontalLineTo(14.34f)
            curveTo(14.43f, 10.65f, 14.5f, 11.32f, 14.5f, 12f)
            curveTo(14.5f, 12.68f, 14.43f, 13.34f, 14.34f, 14f)
            close()
            moveTo(14.59f, 19.56f)
            curveTo(15.19f, 18.45f, 15.65f, 17.25f, 15.97f, 16f)
            horizontalLineTo(18.92f)
            curveTo(17.96f, 17.65f, 16.43f, 18.93f, 14.59f, 19.56f)
            close()
            moveTo(16.36f, 14f)
            curveTo(16.44f, 13.34f, 16.5f, 12.68f, 16.5f, 12f)
            curveTo(16.5f, 11.32f, 16.44f, 10.66f, 16.36f, 10f)
            horizontalLineTo(19.74f)
            curveTo(19.9f, 10.64f, 20f, 11.31f, 20f, 12f)
            curveTo(20f, 12.69f, 19.9f, 13.36f, 19.74f, 14f)
            horizontalLineTo(16.36f)
            close()
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            moveTo(9f, 16.17f)
            lineTo(4.83f, 12f)
            lineTo(3.41f, 13.41f)
            lineTo(9f, 19f)
            lineTo(21f, 7f)
            lineTo(19.59f, 5.59f)
            close()
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            moveTo(10f, 6f)
            lineTo(8.59f, 7.41f)
            lineTo(13.17f, 12f)
            lineTo(8.59f, 16.59f)
            lineTo(10f, 18f)
            lineTo(16f, 12f)
            close()
        }
    }

    val Palette: ImageVector by lazy {
        icon("Palette") {
            moveTo(12f, 3f)
            curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
            curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
            curveTo(12.83f, 21f, 13.5f, 20.33f, 13.5f, 19.5f)
            curveTo(13.5f, 19.11f, 13.35f, 18.76f, 13.11f, 18.49f)
            curveTo(12.88f, 18.23f, 12.73f, 17.88f, 12.73f, 17.5f)
            curveTo(12.73f, 16.67f, 13.4f, 16f, 14.23f, 16f)
            horizontalLineTo(16f)
            curveTo(18.76f, 16f, 21f, 13.76f, 21f, 11f)
            curveTo(21f, 6.58f, 16.97f, 3f, 12f, 3f)
            close()
            moveTo(6.5f, 12f)
            curveTo(5.67f, 12f, 5f, 11.33f, 5f, 10.5f)
            curveTo(5f, 9.67f, 5.67f, 9f, 6.5f, 9f)
            curveTo(7.33f, 9f, 8f, 9.67f, 8f, 10.5f)
            curveTo(8f, 11.33f, 7.33f, 12f, 6.5f, 12f)
            close()
            moveTo(9.5f, 8f)
            curveTo(8.67f, 8f, 8f, 7.33f, 8f, 6.5f)
            curveTo(8f, 5.67f, 8.67f, 5f, 9.5f, 5f)
            curveTo(10.33f, 5f, 11f, 5.67f, 11f, 6.5f)
            curveTo(11f, 7.33f, 10.33f, 8f, 9.5f, 8f)
            close()
            moveTo(14.5f, 8f)
            curveTo(13.67f, 8f, 13f, 7.33f, 13f, 6.5f)
            curveTo(13f, 5.67f, 13.67f, 5f, 14.5f, 5f)
            curveTo(15.33f, 5f, 16f, 5.67f, 16f, 6.5f)
            curveTo(16f, 7.33f, 15.33f, 8f, 14.5f, 8f)
            close()
            moveTo(17.5f, 12f)
            curveTo(16.67f, 12f, 16f, 11.33f, 16f, 10.5f)
            curveTo(16f, 9.67f, 16.67f, 9f, 17.5f, 9f)
            curveTo(18.33f, 9f, 19f, 9.67f, 19f, 10.5f)
            curveTo(19f, 11.33f, 18.33f, 12f, 17.5f, 12f)
            close()
        }
    }

    val Typography: ImageVector by lazy {
        icon("Typography") {
            moveTo(2.5f, 4f)
            verticalLineTo(7f)
            horizontalLineTo(7.5f)
            verticalLineTo(19f)
            horizontalLineTo(10.5f)
            verticalLineTo(7f)
            horizontalLineTo(15.5f)
            verticalLineTo(4f)
            horizontalLineTo(2.5f)
            close()
            moveTo(12.5f, 11f)
            verticalLineTo(13.5f)
            horizontalLineTo(15.5f)
            verticalLineTo(19f)
            horizontalLineTo(18f)
            verticalLineTo(13.5f)
            horizontalLineTo(21f)
            verticalLineTo(11f)
            horizontalLineTo(12.5f)
            close()
        }
    }

    val SplitLayout: ImageVector by lazy {
        icon("SplitLayout") {
            moveTo(4f, 5f)
            horizontalLineTo(20f)
            curveTo(21.1f, 5f, 22f, 5.9f, 22f, 7f)
            verticalLineTo(17f)
            curveTo(22f, 18.1f, 21.1f, 19f, 20f, 19f)
            horizontalLineTo(4f)
            curveTo(2.9f, 19f, 2f, 18.1f, 2f, 17f)
            verticalLineTo(7f)
            curveTo(2f, 5.9f, 2.9f, 5f, 4f, 5f)
            close()
            moveTo(4f, 7f)
            verticalLineTo(17f)
            horizontalLineTo(10.5f)
            verticalLineTo(7f)
            horizontalLineTo(4f)
            close()
            moveTo(12.5f, 7f)
            verticalLineTo(17f)
            horizontalLineTo(20f)
            verticalLineTo(7f)
            horizontalLineTo(12.5f)
            close()
        }
    }

    val VinylDisc: ImageVector by lazy {
        icon("VinylDisc") {
            // Anillo exterior del disco de vinilo
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 20f)
            curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
            close()
            // Etiqueta central con orificio de eje
            moveTo(12f, 8f)
            curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f)
            curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f)
            curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f)
            curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f)
            close()
            moveTo(12f, 13.5f)
            curveTo(11.17f, 13.5f, 10.5f, 12.83f, 10.5f, 12f)
            curveTo(10.5f, 11.17f, 11.17f, 10.5f, 12f, 10.5f)
            curveTo(12.83f, 10.5f, 13.5f, 11.17f, 13.5f, 12f)
            curveTo(13.5f, 12.83f, 12.83f, 13.5f, 12f, 13.5f)
            close()
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            moveTo(19f, 13f)
            horizontalLineTo(13f)
            verticalLineTo(19f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(11f)
            verticalLineTo(5f)
            horizontalLineTo(13f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            close()
        }
    }

    val Minus: ImageVector by lazy {
        icon("Minus") {
            moveTo(19f, 13f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            close()
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            moveTo(3f, 9f)
            verticalLineTo(15f)
            horizontalLineTo(7f)
            lineTo(12f, 20f)
            verticalLineTo(4f)
            lineTo(7f, 9f)
            horizontalLineTo(3f)
            close()
            moveTo(16.5f, 12f)
            curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
            verticalLineTo(16.02f)
            curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f)
            close()
            moveTo(14f, 3.23f)
            verticalLineTo(5.29f)
            curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
            curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f)
            verticalLineTo(20.77f)
            curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f)
            curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f)
            close()
        }
    }

    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff") {
            moveTo(16.5f, 12f)
            curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
            verticalLineTo(10.18f)
            lineTo(16.45f, 12.63f)
            curveTo(16.48f, 12.43f, 16.5f, 12.22f, 16.5f, 12f)
            close()
            moveTo(19f, 12f)
            curveTo(19f, 12.94f, 18.8f, 13.82f, 18.46f, 14.64f)
            lineTo(19.97f, 16.15f)
            curveTo(20.63f, 14.91f, 21f, 13.5f, 21f, 12f)
            curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f)
            verticalLineTo(5.29f)
            curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
            close()
            moveTo(4.27f, 3f)
            lineTo(3f, 4.27f)
            lineTo(7.73f, 9f)
            horizontalLineTo(3f)
            verticalLineTo(15f)
            horizontalLineTo(7f)
            lineTo(12f, 20f)
            verticalLineTo(13.27f)
            lineTo(16.25f, 17.52f)
            curveTo(15.58f, 18.04f, 14.83f, 18.45f, 14f, 18.7f)
            verticalLineTo(20.76f)
            curveTo(15.38f, 20.45f, 16.63f, 19.81f, 17.69f, 18.95f)
            lineTo(19.73f, 21f)
            lineTo(21f, 19.73f)
            lineTo(12f, 10.73f)
            lineTo(4.27f, 3f)
            close()
            moveTo(12f, 4f)
            lineTo(9.91f, 6.09f)
            lineTo(12f, 8.18f)
            verticalLineTo(4f)
            close()
        }
    }

    val LyricsLines: ImageVector by lazy {
        icon("LyricsLines") {
            moveTo(4f, 6f)
            horizontalLineTo(16f)
            verticalLineTo(8f)
            horizontalLineTo(4f)
            close()
            moveTo(4f, 11f)
            horizontalLineTo(20f)
            verticalLineTo(13f)
            horizontalLineTo(4f)
            close()
            moveTo(4f, 16f)
            horizontalLineTo(13f)
            verticalLineTo(18f)
            horizontalLineTo(4f)
            close()
        }
    }

    private fun icon(
        name: String,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.NonZero,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()
}
