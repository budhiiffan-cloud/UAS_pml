package iffan.budhi.uas_pml.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TankTeal = Color(0xFF0E2F3B)
val TankSoft = Color(0xFF17424F)
val FoamBg = Color(0xFFF1F6F4)
val MistBorder = Color(0xFFD3E0DC)
val SandTint = Color(0xFFE7E0CF)
val KelpGreen = Color(0xFF3F6F62)
val ShellRed = Color(0xFFC8362D)
val ShellRedDark = Color(0xFFA82A23)
val PureWhite = Color(0xFFFFFFFF)
val SlateMuted = Color(0xFF5A6D73)

private val TamafarmColorScheme = lightColorScheme(
    primary = TankTeal,
    onPrimary = PureWhite,
    primaryContainer = MistBorder,
    onPrimaryContainer = TankTeal,
    secondary = KelpGreen,
    onSecondary = PureWhite,
    secondaryContainer = SandTint,
    onSecondaryContainer = TankTeal,
    tertiary = ShellRed,
    onTertiary = PureWhite,
    background = FoamBg,
    onBackground = TankTeal,
    surface = PureWhite,
    onSurface = TankTeal,
    surfaceVariant = FoamBg,
    onSurfaceVariant = SlateMuted,
    outline = MistBorder
)

@Composable
fun TamafarmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TamafarmColorScheme,
        content = content
    )
}
