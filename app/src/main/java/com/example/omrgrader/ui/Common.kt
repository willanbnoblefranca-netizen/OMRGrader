package com.example.omrgrader.ui

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import android.app.Activity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.OutputStream

// ---- Glass / Fluent look ----------------------------------------------------

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0067C0), onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE4FA), onPrimaryContainer = Color(0xFF00294D),
    secondary = Color(0xFF4F6A8A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E5F8), onSecondaryContainer = Color(0xFF0D2A47),
    background = Color(0xFFEAF1FB), onBackground = Color(0xFF1B1F27),
    surface = Color(0xFFF6F9FD), onSurface = Color(0xFF1B1F27),
    surfaceVariant = Color(0xFFDDE6F2), onSurfaceVariant = Color(0xFF465263),
    surfaceContainerHigh = Color(0xFFF1F5FB), surfaceContainerHighest = Color(0xFFE8EEF7),
    outline = Color(0xFF8793A5), outlineVariant = Color(0xFFC3CDDA),
    error = Color(0xFFC42B1C), onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF60CDFF), onPrimary = Color(0xFF00263D),
    primaryContainer = Color(0xFF004A77), onPrimaryContainer = Color(0xFFCDE9FF),
    secondary = Color(0xFFA9C4E0), onSecondary = Color(0xFF10263D),
    secondaryContainer = Color(0xFF25405E), onSecondaryContainer = Color(0xFFD3E5F8),
    background = Color(0xFF0B1626), onBackground = Color(0xFFE6EBF3),
    surface = Color(0xFF121B2B), onSurface = Color(0xFFE6EBF3),
    surfaceVariant = Color(0xFF2A3548), onSurfaceVariant = Color(0xFFAEB8C8),
    surfaceContainerHigh = Color(0xFF1B2638), surfaceContainerHighest = Color(0xFF243148),
    outline = Color(0xFF6E7B8F), outlineVariant = Color(0xFF3A465A),
    error = Color(0xFFFF99A4), onError = Color(0xFF3B0A10),
)

/** True when the app is currently showing its dark colours (system setting or the user's override). */
val LocalDarkTheme = compositionLocalOf { false }

/** mode is "system", "light" or "dark". */
@Composable
fun OmrTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp),
            ),
            content = content,
        )
    }
}

/** Soft colourful backdrop that the glass panels sit on. */
@Composable
fun glassBackground(): Brush =
    if (LocalDarkTheme.current) Brush.linearGradient(listOf(Color(0xFF0B1626), Color(0xFF14243F), Color(0xFF241F4A)))
    else Brush.linearGradient(listOf(Color(0xFFD9EAFB), Color(0xFFEEF1FB), Color(0xFFE3DAF6)))

@Composable
private fun glassFill(): Brush =
    if (LocalDarkTheme.current) Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x14FFFFFF)))
    else Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x8CFFFFFF)))

@Composable
private fun glassEdge(): Brush =
    if (LocalDarkTheme.current) Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x10FFFFFF)))
    else Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0x66FFFFFF)))

private val CardShape = RoundedCornerShape(18.dp)

/** Frosted panel with a bright top edge and a soft drop shadow. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .shadow(8.dp, CardShape, ambientColor = Color(0x33000000), spotColor = Color(0x44001A40))
            .clip(CardShape)
            .background(glassFill())
            .border(1.dp, glassEdge(), CardShape),
        content = content,
    )
}

@Composable
fun GlassCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.985f else 1f, label = "press")
    GlassCard(modifier.scale(s).clickable(interactionSource = source, indication = null, onClick = onClick), content)
}

/** Raised accent button with a light top edge, like a Fluent primary button. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    val base = container ?: MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .scale(s)
            .alpha(if (enabled) 1f else 0.4f)
            .shadow(if (pressed) 2.dp else 6.dp, shape, ambientColor = Color(0x33000000), spotColor = base.copy(alpha = 0.6f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(base.copy(alpha = 0.92f).compositeOverWhite(0.18f), base)))
            .border(1.dp, Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x00FFFFFF))), shape)
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick)
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, content = content)
            }
        }
    }
}

/** Glass secondary button. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .scale(s)
            .alpha(if (enabled) 1f else 0.4f)
            .shadow(if (pressed) 1.dp else 3.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x22001A40))
            .clip(shape)
            .background(glassFill())
            .border(1.dp, glassEdge(), shape)
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick)
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, content = content)
            }
        }
    }
}

/** Lightens a colour a little so the button gets a gentle top-to-bottom sheen. */
private fun Color.compositeOverWhite(amount: Float): Color =
    Color(red + (1f - red) * amount, green + (1f - green) * amount, blue + (1f - blue) * amount, 1f)

// ---- Shared building blocks ---------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    fab: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
        floatingActionButton = fab,
        content = content,
    )
}

/** Single-choice chip row (scrolls sideways when it doesn't fit). */
@Composable
fun ChipRow(items: List<String>, isSelected: (String) -> Boolean, onClick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            FilterChip(
                selected = isSelected(item), onClick = { onClick(item) }, label = { Text(item) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = if (LocalDarkTheme.current) 0.08f else 0.55f),
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true, selected = isSelected(item),
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                ),
            )
        }
    }
}

@Composable
fun NavRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    GlassCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(text, Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyState(headline: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(headline, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Lets the user pick where to save a file (Downloads, Drive, ...). */
class FileSaver(
    private val launcher: ManagedActivityResultLauncher<String, Uri?>,
    private val setWriter: ((OutputStream) -> Unit) -> Unit,
) {
    fun save(fileName: String, writer: (OutputStream) -> Unit) {
        setWriter(writer)
        launcher.launch(fileName)
    }
}

@Composable
fun rememberFileSaver(mime: String): FileSaver {
    val context = LocalContext.current
    var writer by remember { mutableStateOf<((OutputStream) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { uri ->
        if (uri != null) {
            val w = writer
            if (w != null) context.contentResolver.openOutputStream(uri)?.use { out -> w(out) }
        }
        writer = null
    }
    return remember(launcher) { FileSaver(launcher) { writer = it } }
}
