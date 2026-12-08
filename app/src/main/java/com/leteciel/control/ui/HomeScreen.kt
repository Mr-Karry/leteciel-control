package com.leteciel.control.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leteciel.control.ConnectionStatus
import com.leteciel.control.ControlUiState
import com.leteciel.control.ControlViewModel
import com.leteciel.control.R
import com.leteciel.control.ui.theme.Palette
import com.leteciel.control.ui.theme.ExpressiveCorners
import com.leteciel.control.ui.theme.dynamicColorSupported
import com.leteciel.control.ui.theme.expressiveHeroGradient
import com.leteciel.control.ui.theme.THEME_DARK
import com.leteciel.control.ui.theme.THEME_LIGHT
import com.leteciel.control.ui.theme.THEME_SYSTEM
import com.leteciel.control.usb.ProductKind
import com.leteciel.control.usb.UsbProtocol
import kotlin.math.roundToInt

data class ControlActions(
    val onVolume: (Int) -> Unit,
    val onBalance: (Int) -> Unit,
    val onFilter: (Int) -> Unit,
    val onGain: (Boolean) -> Unit,
    val onLed: (Int) -> Unit,
    val onDepop: (Boolean) -> Unit,
    val onDac: (Boolean) -> Unit,
    val onHvc: (Boolean) -> Unit,
    val onRescan: () -> Unit,
    val onDemo: (Boolean) -> Unit,
    val onTheme: (Int) -> Unit,
    val onDynamic: (Boolean) -> Unit,
    val onMessageShown: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: ControlUiState, actions: ControlActions) {
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }
    var showSettings by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Large flexible header: the wordmark condenses as the content scrolls under it.
    val collapse by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 190f).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(state.messageRes) {
        val message = state.messageRes ?: return@LaunchedEffect
        snackbarHost.showSnackbar(context.getString(message))
        actions.onMessageShown()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHost,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Header(state, collapse, onSettings = { showSettings = true }) }

                item {
                    if (state.status == ConnectionStatus.Connected || state.demo) {
                        VolumeHero(state, actions)
                    } else {
                        ConnectionCard(state, actions)
                    }
                }

                if (!state.canControl) {
                    item { FeatureList() }
                }

                if (state.canControl) {
                    item { BalanceCard(state, actions) }

                    item { SectionHeader(overline = "SOUND", title = stringResource(R.string.sound)) }
                    item { GainCard(state, actions) }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterOptions(state, actions)
                        }
                    }

                    item { SectionHeader(overline = "ADVANCED", title = stringResource(R.string.advanced)) }
                    item {
                        Text(
                            text = stringResource(R.string.advanced_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                    }
                    item { DacCard(state, actions) }
                    item { LedCard(state, actions) }
                    item { SwitchRow(stringResource(R.string.depop), stringResource(R.string.depop_desc), state.depop, actions.onDepop) }
                    item { SwitchRow(stringResource(R.string.hvc), stringResource(R.string.hvc_desc), state.hvc, actions.onHvc) }
                }

                item {
                    Text(
                        text = stringResource(R.string.footer_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 22.dp),
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            state = state,
            actions = actions,
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun Header(state: ControlUiState, collapse: Float, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp - 8.dp * collapse, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "LETECIEL",
                style = MaterialTheme.typography.headlineLarge,
                letterSpacing = (5f - 1.6f * collapse).sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.graphicsLayer {
                    scaleX = 1f - 0.12f * collapse
                    scaleY = 1f - 0.12f * collapse
                    transformOrigin = TransformOrigin(0f, 0.5f)
                },
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { alpha = 1f - collapse },
            )
        }
        StatusPill(
            text = statusText(state),
            color = statusColor(state),
            pulsing = state.status == ConnectionStatus.Connecting ||
                state.status == ConnectionStatus.RequestingPermission,
        )
        Spacer(Modifier.width(12.dp))
        RoundIconButton(
            glyph = Glyph.Tune,
            contentDescription = stringResource(R.string.settings),
            onClick = onSettings,
            size = 46.dp,
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

@Composable
private fun statusText(state: ControlUiState): String = when {
    state.demo -> stringResource(R.string.status_demo)
    state.status == ConnectionStatus.Connected -> stringResource(R.string.status_connected)
    state.status == ConnectionStatus.Connecting ||
        state.status == ConnectionStatus.RequestingPermission -> stringResource(R.string.status_connecting)
    state.status == ConnectionStatus.Error -> stringResource(R.string.status_error)
    else -> stringResource(R.string.status_no_device)
}

@Composable
private fun statusColor(state: ControlUiState): Color = when {
    // Status keeps its own semantics under wallpaper colour: demo is coral, live is mint.
    state.demo -> Palette.Coral
    state.status == ConnectionStatus.Connected -> Palette.Mint
    state.status == ConnectionStatus.Connecting ||
        state.status == ConnectionStatus.RequestingPermission -> MaterialTheme.colorScheme.primary
    state.status == ConnectionStatus.Error -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun productName(product: ProductKind): String = when (product) {
    ProductKind.Flute -> stringResource(R.string.device_magic_flute)
    ProductKind.Magivant -> stringResource(R.string.device_magivant)
    ProductKind.Unknown -> stringResource(R.string.device_unknown)
}

@Composable
private fun productSubName(product: ProductKind): String = when (product) {
    ProductKind.Flute -> stringResource(R.string.device_magic_flute_sub)
    ProductKind.Magivant -> stringResource(R.string.device_magivant_sub)
    ProductKind.Unknown -> stringResource(R.string.usb_audio)
}

@Composable
private fun VolumeHero(state: ControlUiState, actions: ControlActions) {
    val shape = RoundedCornerShape(ExpressiveCorners.hero)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(expressiveHeroGradient()))
            .padding(horizontal = 22.dp, vertical = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DeviceArt(product = state.product, modifier = Modifier.size(104.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(productName(state.product), style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = productSubName(state.product).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphIcon(Glyph.Usb, size = 14.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.firmware)} ${state.firmware ?: "—"} · ${stringResource(R.string.usb_audio)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.volume).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${state.volume}",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = " / ${UsbProtocol.MAX_VOLUME}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp, start = 2.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoundIconButton(
                    glyph = Glyph.Minus,
                    contentDescription = stringResource(R.string.volume_decrease),
                    onClick = { actions.onVolume(state.volume - 5) },
                    size = 54.dp,
                )
                RoundIconButton(
                    glyph = Glyph.Plus,
                    contentDescription = stringResource(R.string.volume_increase),
                    onClick = { actions.onVolume(state.volume + 5) },
                    size = 54.dp,
                    container = MaterialTheme.colorScheme.primary,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }

        SimpleSlider(
            value = state.volume.toFloat(),
            onValueChange = { actions.onVolume(it.roundToInt()) },
            valueRange = 0f..UsbProtocol.MAX_VOLUME.toFloat(),
            enabled = state.canControl,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.volume_mute),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
            Text(
                text = stringResource(R.string.max_level, UsbProtocol.MAX_VOLUME),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun FeatureList() {
    ExpressiveCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
        FeatureRow(Glyph.Speaker, stringResource(R.string.feature_sync_title), stringResource(R.string.feature_sync_desc))
        FeatureRow(Glyph.Tune, stringResource(R.string.feature_control_title), stringResource(R.string.feature_control_desc))
        FeatureRow(Glyph.Usb, stringResource(R.string.feature_offline_title), stringResource(R.string.feature_offline_desc))
    }
}

@Composable
private fun FeatureRow(glyph: Glyph, title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(glyph, size = 19.dp, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ConnectionCard(state: ControlUiState, actions: ControlActions) {
    val shape = RoundedCornerShape(ExpressiveCorners.hero)
    val title = when (state.status) {
        ConnectionStatus.Error -> stringResource(R.string.status_error)
        ConnectionStatus.Connecting, ConnectionStatus.RequestingPermission -> stringResource(R.string.status_connecting)
        else -> stringResource(R.string.no_device_title)
    }
    val body = when (state.status) {
        ConnectionStatus.Error -> stringResource(R.string.usb_open_failed)
        ConnectionStatus.Connecting, ConnectionStatus.RequestingPermission -> stringResource(R.string.usb_permission_needed)
        else -> stringResource(R.string.no_device_body)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(expressiveHeroGradient()))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DeviceArt(product = ProductKind.Unknown, modifier = Modifier.size(132.dp), active = false)
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = actions.onRescan,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                GlyphIcon(Glyph.Refresh, size = 18.dp, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.rescan))
            }
            OutlinedButton(onClick = { actions.onDemo(true) }, shape = CircleShape) {
                GlyphIcon(Glyph.Sparkle, size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.preview_ui))
            }
        }
    }
}

@Composable
private fun BalanceCard(state: ControlUiState, actions: ControlActions) {
    val balanceText = when {
        state.balance == 0 -> stringResource(R.string.balance_center_value)
        state.balance < 0 -> stringResource(R.string.balance_left_value, -state.balance)
        else -> stringResource(R.string.balance_right_value, state.balance)
    }
    ExpressiveCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.balance).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = balanceText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SimpleSlider(
            value = state.balance.toFloat(),
            onValueChange = { fraction ->
                val raw = fraction.roundToInt()
                actions.onBalance(if (kotlin.math.abs(raw) < 8) 0 else raw)
            },
            valueRange = -UsbProtocol.MAX_BALANCE.toFloat()..UsbProtocol.MAX_BALANCE.toFloat(),
            centered = true,
            enabled = state.canControl,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.balance_left), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("0", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.balance_right), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GainCard(state: ControlUiState, actions: ControlActions) {
    ExpressiveCard {
        Text(stringResource(R.string.gain), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.gain_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        SegmentedSelector(
            options = listOf(
                SegmentOption(false, stringResource(R.string.gain_low)),
                SegmentOption(true, stringResource(R.string.gain_high)),
            ),
            selected = state.gainHigh,
            onSelected = actions.onGain,
        )
    }
}

@Composable
private fun FilterOptions(state: ControlUiState, actions: ControlActions) {
    val items = listOf(
        Triple(R.string.filter_fast_ll, R.string.filter_fast_ll_sub, R.string.filter_fast_ll_desc),
        Triple(R.string.filter_fast_pc, R.string.filter_fast_pc_sub, R.string.filter_fast_pc_desc),
        Triple(R.string.filter_slow_ll, R.string.filter_slow_ll_sub, R.string.filter_slow_ll_desc),
        Triple(R.string.filter_slow_pc, R.string.filter_slow_pc_sub, R.string.filter_slow_pc_desc),
        Triple(R.string.filter_nos, R.string.filter_nos_sub, R.string.filter_nos_desc),
    )
    items.forEachIndexed { index, (title, subtitle, description) ->
        val titleText = stringResource(title)
        val subtitleText = stringResource(subtitle)
        SelectableOption(
            selected = state.filter == index,
            title = titleText,
            subtitle = subtitleText.takeIf { it != titleText },
            description = stringResource(description),
            onClick = { actions.onFilter(index) },
        )
    }
}

@Composable
private fun DacCard(state: ControlUiState, actions: ControlActions) {
    ExpressiveCard {
        Text(stringResource(R.string.dac_mode), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.dac_mode_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        SegmentedSelector(
            options = listOf(
                SegmentOption(false, stringResource(R.string.dac_class_ab)),
                SegmentOption(true, stringResource(R.string.dac_class_h)),
            ),
            selected = state.dacClassH,
            onSelected = actions.onDac,
        )
    }
}

@Composable
private fun LedCard(state: ControlUiState, actions: ControlActions) {
    ExpressiveCard {
        Text(stringResource(R.string.led_indicator), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.led_indicator_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        SegmentedSelector(
            options = listOf(
                SegmentOption(0, stringResource(R.string.led_on)),
                SegmentOption(2, stringResource(R.string.led_off_remember)),
                SegmentOption(1, stringResource(R.string.led_off_forget)),
            ),
            selected = state.led,
            onSelected = actions.onLed,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(state: ControlUiState, actions: ControlActions, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                RoundIconButton(
                    glyph = Glyph.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onDismiss,
                    size = 40.dp,
                )
            }

            Text(
                text = stringResource(R.string.theme).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            SegmentedSelector(
                options = listOf(
                    SegmentOption(THEME_SYSTEM, stringResource(R.string.theme_system)),
                    SegmentOption(THEME_LIGHT, stringResource(R.string.theme_light)),
                    SegmentOption(THEME_DARK, stringResource(R.string.theme_dark)),
                ),
                selected = state.themeMode,
                onSelected = actions.onTheme,
            )

            if (dynamicColorSupported) {
                SwitchRow(
                    title = stringResource(R.string.dynamic_color),
                    subtitle = stringResource(R.string.dynamic_color_desc),
                    checked = state.dynamicColor,
                    onCheckedChange = actions.onDynamic,
                )
            } else {
                Text(
                    text = stringResource(R.string.dynamic_color_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SwitchRow(
                title = stringResource(R.string.demo_mode),
                subtitle = stringResource(R.string.demo_mode_desc),
                checked = state.demo,
                onCheckedChange = actions.onDemo,
                enabled = state.status != ConnectionStatus.Connected || state.demo,
            )

            Text(
                text = stringResource(R.string.settings_device).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )
            ExpressiveCard(container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)) {
                InfoRow(
                    label = stringResource(R.string.device_usb_tag),
                    value = if (state.product == ProductKind.Unknown) {
                        stringResource(R.string.unknown)
                    } else {
                        productName(state.product)
                    },
                )
                InfoRow(stringResource(R.string.firmware), state.firmware ?: "—")
                InfoRow(
                    label = "VID / PID",
                    value = stringResource(R.string.device_id, UsbProtocol.VENDOR_ID, UsbProtocol.PRODUCT_IDS[0]),
                )
                InfoRow(stringResource(R.string.app_version_name), appVersion)
            }
            if (state.rawVolume.isNotEmpty() || state.rawInfo.isNotEmpty() || state.rawInfo2.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.diag_title).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
                ExpressiveCard(container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)) {
                    InfoRow(stringResource(R.string.diag_volume), state.rawVolume.ifEmpty { "—" })
                    InfoRow(stringResource(R.string.diag_info), state.rawInfo.ifEmpty { "—" })
                    InfoRow(stringResource(R.string.diag_info2), state.rawInfo2.ifEmpty { "—" })
                }
                Text(
                    text = stringResource(R.string.diag_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if ("volume" in state.unconfirmed) {
                    Text(
                        text = stringResource(R.string.diag_volume_blank),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                if (state.unconfirmed.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.diag_not_echoed_title).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        text = notEchoedLabels(state.unconfirmed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.diag_not_echoed_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = stringResource(R.string.compatible_title).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = stringResource(R.string.compatible_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = stringResource(R.string.about).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = stringResource(R.string.about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

/** Human labels for the fields a firmware accepts but never echoes back. */
private val NOT_ECHOED_LABELS: List<Pair<String, Int>> = listOf(
    "volume" to R.string.volume,
    "balance" to R.string.balance,
    "filter" to R.string.digital_filter,
    "gain" to R.string.gain,
    "led" to R.string.led_indicator,
    "dac" to R.string.dac_mode,
    "depop" to R.string.depop,
    "hvc" to R.string.hvc,
)

@Composable
private fun notEchoedLabels(fields: Set<String>): String =
    NOT_ECHOED_LABELS
        .filter { it.first in fields }
        .map { stringResource(it.second) }
        .joinToString(" \u00b7 ")
