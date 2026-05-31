package mmarca.tech.wanderer.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F7D5C),
    secondary = Color(0xFF3F5F79),
    tertiary = Color(0xFF9C6B2F),
    surface = Color(0xFFFBFCFA),
    background = Color(0xFFFBFCFA),
    onPrimary = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF73D2A4),
    secondary = Color(0xFFA7C7E2),
    tertiary = Color(0xFFD9AA68),
    surface = Color(0xFF161917),
    background = Color(0xFF101311),
    onPrimary = Color(0xFF062416),
)

@Composable
fun WandererTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content,
    )
}
