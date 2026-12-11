package com.wackclient.app

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt

// --- CORES E TEMA WACKCLIENT ---
val WackBgDark = Color(0xFF0D0F14)
val WackSurface = Color(0xFF151923)
val WackSurfaceElevated = Color(0xFF1C2230)
val WackBorderSubtle = Color(0xFF262E40)
val WackCyanNeon = Color(0xFF00E5FF)
val WackPurpleNeon = Color(0xFFA855F7)
val WackGreenSuccess = Color(0xFF22C55E)
val WackWarningAmber = Color(0xFFF59E0B)
val WackErrorRed = Color(0xFFEF4444)
val WackTextPrimary = Color(0xFFF8FAFC)
val WackTextMuted = Color(0xFF94A3B8)

private val WackColorScheme = darkColorScheme(
    primary = WackCyanNeon,
    onPrimary = WackBgDark,
    secondary = WackPurpleNeon,
    onSecondary = WackTextPrimary,
    background = WackBgDark,
    onBackground = WackTextPrimary,
    surface = WackSurface,
    onSurface = WackTextPrimary,
    surfaceVariant = WackSurfaceElevated,
    onSurfaceVariant = WackTextMuted,
    outline = WackBorderSubtle,
    error = WackErrorRed
)

private val WackTypography = Typography(
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
)

@Composable
fun WackClientTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = WackColorScheme, typography = WackTypography, content = content)
}

// --- COMPONENTES ---
@Composable
fun WackNeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color = WackBorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WackSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun WackLogoBadge() {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(WackCyanNeon.copy(alpha = 0.22f), WackPurpleNeon.copy(alpha = 0.22f)))),
        contentAlignment = Alignment.Center
    ) {
        Text("W", color = WackCyanNeon, fontSize = 24.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun ModuleSwitchCard(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    accent: Color = WackCyanNeon,
    onCheckedChange: (Boolean) -> Unit
) {
    WackNeonCard(borderColor = if (checked) accent.copy(alpha = 0.45f) else WackBorderSubtle) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (checked) accent.copy(alpha = 0.16f) else WackSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = if (checked) accent else WackTextMuted, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = WackTextPrimary)
                Text(description, fontSize = 12.sp, color = WackTextMuted)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = WackBgDark,
                    checkedTrackColor = accent,
                    uncheckedThumbColor = WackTextMuted,
                    uncheckedTrackColor = WackSurfaceElevated
                )
            )
        }
    }
}

@Composable
fun ModuleSliderCard(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    accent: Color = WackCyanNeon,
    onValueChange: (Float) -> Unit
) {
    WackNeonCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
            Text(valueLabel, color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = WackSurfaceElevated)
        )
    }
}

private fun Float.toPercentText(): String = "${(this * 100f).roundToInt()}%"

// --- APP PRINCIPAL & ABAS ---
private enum class WackTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Inicio", Icons.Rounded.Home),
    MODULES("Modulos", Icons.Rounded.Tune),
    HUD_EDITOR("Editor HUD", Icons.Rounded.OpenWith),
    PROFILES("Perfis", Icons.Rounded.Folder)
}

@Composable
fun WackClientApp(viewModel: WackViewModel = viewModel()) {
    var currentTab by remember { mutableStateOf(WackTab.DASHBOARD) }
    val config by viewModel.activeConfig.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val mcInstalled by viewModel.isMinecraftInstalled.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        containerColor = WackBgDark,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = WackSurface, contentColor = WackTextPrimary) {
                WackTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = WackCyanNeon,
                            selectedTextColor = WackCyanNeon,
                            indicatorColor = WackCyanNeon.copy(alpha = 0.14f),
                            unselectedIconColor = WackTextMuted,
                            unselectedTextColor = WackTextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                WackTab.DASHBOARD -> DashboardScreen(
                    config = config,
                    isMinecraftInstalled = mcInstalled,
                    isExporting = isExporting,
                    onExportClick = { viewModel.exportAndImportMcpack() },
                    onLaunchMinecraftClick = { viewModel.launchMinecraft() },
                    onOpenHudEditor = { currentTab = WackTab.HUD_EDITOR }
                )
                WackTab.MODULES -> ModulesScreen(
                    config = config,
                    onUpdate = { viewModel.updateActiveConfig(it) }
                )
                WackTab.HUD_EDITOR -> HudEditorScreen(
                    config = config,
                    onDragModule = { mod, dx, dy -> viewModel.dragHudModule(mod, dx, dy) },
                    onUpdateConfig = { viewModel.updateActiveConfig(it) },
                    onResetPositions = { viewModel.resetHudPositions() },
                    onExportNow = { viewModel.exportAndImportMcpack() }
                )
                WackTab.PROFILES -> ProfilesScreen(
                    profiles = profiles,
                    activeProfileId = config.id,
                    onSelectProfile = { viewModel.selectProfile(it) },
                    onCreateProfile = { viewModel.createNewProfile(it) },
                    onRenameProfile = { id, name -> viewModel.renameProfile(id, name) },
                    onDeleteProfile = { viewModel.deleteProfile(it) },
                    onExportProfile = { viewModel.exportAndImportMcpack(it) }
                )
            }
        }
    }
}

// --- TELA 1: DASHBOARD ---
@Composable
fun DashboardScreen(
    config: ClientConfig,
    isMinecraftInstalled: Boolean,
    isExporting: Boolean,
    onExportClick: () -> Unit,
    onLaunchMinecraftClick: () -> Unit,
    onOpenHudEditor: () -> Unit
) {
    val activeHudCount = listOf(
        config.fpsEnabled, config.cpsEnabled, config.keystrokesEnabled,
        config.coordsEnabled, config.armorEnabled, config.crosshairEnabled
    ).count { it }

    val fpsBoostText = when (config.fpsBoostLevel) {
        2 -> "ULTRA FPS"
        1 -> "BALANCEADO"
        else -> "DESLIGADO"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WackLogoBadge()
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("WackClient", style = MaterialTheme.typography.headlineSmall, color = WackTextPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(color = WackCyanNeon.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                        Text("v1.0.0", color = WackCyanNeon, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Text("Cliente Legitimo PvP & Otimizacao Bedrock", fontSize = 12.sp, color = WackTextMuted)
            }
        }

        WackNeonCard(borderColor = if (isMinecraftInstalled) WackGreenSuccess.copy(alpha = 0.35f) else WackWarningAmber.copy(alpha = 0.45f)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isMinecraftInstalled) WackGreenSuccess else WackWarningAmber)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isMinecraftInstalled) "Minecraft Bedrock detectado (com.mojang.minecraftpe)" else "Minecraft Bedrock nao detectado",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WackTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = WackBorderSubtle)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("PERFIL ATIVO", fontSize = 11.sp, color = WackTextMuted)
                    Text(config.profileName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WackCyanNeon)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("TEMA IN-GAME", fontSize = 11.sp, color = WackTextMuted)
                    Text(config.accentTheme.displayName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = WackPurpleNeon)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Modifier.weight(1f), "FPS BOOST", fpsBoostText, Icons.Rounded.Bolt, WackCyanNeon)
            StatTile(Modifier.weight(1f), "MODULOS HUD", "$activeHudCount / 6 ON", Icons.Rounded.Tune, WackPurpleNeon)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Modifier.weight(1f), "AUTO SPRINT", if (config.autoSprintEnabled) "PVP ATIVO" else "MANUAL", Icons.Rounded.DirectionsRun, if (config.autoSprintEnabled) WackGreenSuccess else WackTextMuted)
            StatTile(Modifier.weight(1f), "INVENTARIO", if (config.inventoryUtilityEnabled) "UTIL ON" else "VANILLA", Icons.Rounded.Inventory2, if (config.inventoryUtilityEnabled) WackCyanNeon else WackTextMuted)
        }

        WackNeonCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = WackPurpleNeon)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Editor Visual de Layout", fontWeight = FontWeight.Bold, color = WackTextPrimary)
                    Text("Arraste FPS, CPS, Keystrokes e Armadura na tela", fontSize = 12.sp, color = WackTextMuted)
                }
                TextButton(onClick = onOpenHudEditor) {
                    Text("ABRIR", color = WackCyanNeon, fontWeight = FontWeight.Bold)
                }
            }
        }

        OutlinedButton(
            onClick = onExportClick,
            enabled = !isExporting,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(WackCyanNeon, WackPurpleNeon)))
        ) {
            if (isExporting) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WackCyanNeon, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("GERANDO .MCPACK...", color = WackTextPrimary, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = WackCyanNeon)
                Spacer(modifier = Modifier.width(8.dp))
                Text("APLICAR CONFIGS (.MCPACK)", color = WackTextPrimary, fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = onLaunchMinecraftClick,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(WackCyanNeon, WackPurpleNeon))),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = WackBgDark, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("INICIAR MINECRAFT", color = WackBgDark, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, title: String, value: String, icon: ImageVector, accent: Color) {
    WackNeonCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, fontSize = 11.sp, color = WackTextMuted, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = WackTextPrimary)
    }
}

// --- TELA 2: GERENCIADOR DE MODULOS ---
private enum class ModuleCategory(val title: String) {
    ALL("Todos"), HUD("HUD"), PVP("PvP"), OPT("Otimizacao")
}

@Composable
fun ModulesScreen(config: ClientConfig, onUpdate: ((ClientConfig) -> ClientConfig) -> Unit) {
    var selectedCategory by remember { mutableStateOf(ModuleCategory.ALL) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(12.dp))
        Text("Gerenciador de Modulos", style = MaterialTheme.typography.headlineSmall)
        Text("Configure recursos de PvP, HUD e FPS antes de abrir o jogo", fontSize = 12.sp, color = WackTextMuted)
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModuleCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.title, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WackCyanNeon.copy(alpha = 0.2f),
                        selectedLabelColor = WackCyanNeon
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedCategory == ModuleCategory.ALL || selectedCategory == ModuleCategory.HUD) {
                SectionHeader("MODULOS DE HUD")
                ModuleSwitchCard("Contador de FPS", "Mostra quadros por segundo", Icons.Rounded.Speed, config.fpsEnabled) { v -> onUpdate { it.copy(fpsEnabled = v) } }
                ModuleSwitchCard("Contador de CPS", "Cliques por segundo no PvP", Icons.Rounded.TouchApp, config.cpsEnabled, WackPurpleNeon) { v -> onUpdate { it.copy(cpsEnabled = v) } }
                ModuleSwitchCard("Keystrokes", "Teclas WASD e ATK/USE", Icons.Rounded.Gamepad, config.keystrokesEnabled) { v -> onUpdate { it.copy(keystrokesEnabled = v) } }
                ModuleSwitchCard("Coordenadas Clean", "Card minimalista XYZ", Icons.Rounded.LocationOn, config.coordsEnabled) { v -> onUpdate { it.copy(coordsEnabled = v) } }
                ModuleSwitchCard("Status de Armadura", "Paperdoll e protecao", Icons.Rounded.Shield, config.armorEnabled, WackPurpleNeon) { v -> onUpdate { it.copy(armorEnabled = v) } }
                ModuleSliderCard("Opacidade do HUD", config.hudOpacity.toPercentText(), config.hudOpacity, 0.50f..0.95f) { v -> onUpdate { it.copy(hudOpacity = v) } }
                ModuleSliderCard("Opacidade do Mod Menu", config.menuOpacity.toPercentText(), config.menuOpacity, 0.65f..0.98f, accent = WackPurpleNeon) { v -> onUpdate { it.copy(menuOpacity = v) } }
            }

            if (selectedCategory == ModuleCategory.ALL || selectedCategory == ModuleCategory.PVP) {
                SectionHeader("MODULOS DE PVP")
                ModuleSwitchCard("Auto Sprint (PvP)", "Modo Sprint PvP + badge no HUD", Icons.Rounded.DirectionsRun, config.autoSprintEnabled, WackGreenSuccess) { v -> onUpdate { it.copy(autoSprintEnabled = v) } }
                ModuleSwitchCard("Inventario Util", "Visual dark PvP no inventario", Icons.Rounded.Inventory2, config.inventoryUtilityEnabled, WackCyanNeon) { v -> onUpdate { it.copy(inventoryUtilityEnabled = v) } }
                ModuleSwitchCard("Mira Personalizada", "Crosshair fina minimalista", Icons.Rounded.CenterFocusStrong, config.crosshairEnabled) { v -> onUpdate { it.copy(crosshairEnabled = v) } }
                ModuleSwitchCard("ViewModel Clean", "Espada menor e mais limpa na mao", Icons.Rounded.ViewInAr, config.viewModelCleanEnabled, WackPurpleNeon) { v -> onUpdate { it.copy(viewModelCleanEnabled = v) } }
                if (config.viewModelCleanEnabled) {
                    ModuleSliderCard("Escala do ViewModel", config.viewModelScale.toPercentText(), config.viewModelScale, 0.45f..1.0f, accent = WackPurpleNeon) { v -> onUpdate { it.copy(viewModelScale = v) } }
                    ModuleSliderCard("Posicao X do ViewModel", "${(config.viewModelOffsetX * 10).roundToInt() / 10f}", config.viewModelOffsetX, -3.0f..5.0f, accent = WackPurpleNeon) { v -> onUpdate { it.copy(viewModelOffsetX = v) } }
                }
                ModuleSwitchCard("Low Fire (Fogo Baixo)", "Abaixa chamas na tela", Icons.Rounded.LocalFireDepartment, config.lowFireEnabled, WackWarningAmber) { v -> onUpdate { it.copy(lowFireEnabled = v) } }
                if (config.lowFireEnabled) {
                    ModuleSliderCard("Altura do Low Fire", config.lowFireHeight.toPercentText(), config.lowFireHeight, 0.20f..0.65f, accent = WackWarningAmber) { v -> onUpdate { it.copy(lowFireHeight = v) } }
                }
            }

            if (selectedCategory == ModuleCategory.ALL || selectedCategory == ModuleCategory.OPT) {
                SectionHeader("OTIMIZACAO & FPS BOOST")
                WackNeonCard {
                    val levelDesc = when (config.fpsBoostLevel) {
                        2 -> "Ultra FPS (Remove particulas pesadas)"
                        1 -> "Balanceado (Limpa chuva/fumaca)"
                        else -> "Desligado (Padrao)"
                    }
                    Text("Nivel de FPS Boost", style = MaterialTheme.typography.titleMedium)
                    Text(levelDesc, fontSize = 12.sp, color = WackCyanNeon)
                    Slider(
                        value = config.fpsBoostLevel.toFloat(),
                        onValueChange = { v -> onUpdate { it.copy(fpsBoostLevel = v.roundToInt()) } },
                        valueRange = 0f..2f, steps = 1,
                        colors = SliderDefaults.colors(thumbColor = WackCyanNeon, activeTrackColor = WackCyanNeon)
                    )
                }
                ModuleSwitchCard("No Fog (Sem Neblina)", "Visibilidade limpa a distancia", Icons.Rounded.WbSunny, config.noFogEnabled) { v -> onUpdate { it.copy(noFogEnabled = v) } }
                ModuleSwitchCard("Clear Water (Agua Limpa)", "Visao nitida debaixo d'agua", Icons.Rounded.WaterDrop, config.clearWaterEnabled) { v -> onUpdate { it.copy(clearWaterEnabled = v) } }
                ModuleSwitchCard("Remover Vinheta", "Remove borda escura da tela", Icons.Rounded.VisibilityOff, config.hideVignette) { v -> onUpdate { it.copy(hideVignette = v) } }
                ModuleSwitchCard("Ocultar Icones de Pocao", "Limpa efeitos da lateral direita", Icons.Rounded.Science, config.hidePotionEffects) { v -> onUpdate { it.copy(hidePotionEffects = v) } }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = WackTextMuted, letterSpacing = 1.sp, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
}

// --- TELA 3: EDITOR VISUAL DE HUD ---
@Composable
fun HudEditorScreen(
    config: ClientConfig,
    onDragModule: (HudModuleType, Float, Float) -> Unit,
    onUpdateConfig: ((ClientConfig) -> ClientConfig) -> Unit,
    onResetPositions: () -> Unit,
    onExportNow: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "chroma")
    val chromaColor by infiniteTransition.animateColor(
        initialValue = WackCyanNeon,
        targetValue = WackPurpleNeon,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "chroma_c"
    )
    val activeAccent = when (config.accentTheme) {
        AccentTheme.CYAN -> WackCyanNeon
        AccentTheme.PURPLE -> WackPurpleNeon
        AccentTheme.WHITE -> WackTextPrimary
        AccentTheme.CHROMA -> chromaColor
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Editor Visual de HUD", style = MaterialTheme.typography.headlineSmall)
                Text("Arraste os modulos na tela simulada", fontSize = 12.sp, color = WackTextMuted)
            }
            IconButton(onClick = onResetPositions) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Resetar", tint = WackCyanNeon)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1A293D), Color(0xFF121B28), Color(0xFF0E141D))))
                .border(1.dp, activeAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            Box(modifier = Modifier.size(10.dp).align(Alignment.Center).border(1.5f.dp, activeAccent.copy(alpha = 0.8f), CircleShape))

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .width(150.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("HOTBAR MINECRAFT", fontSize = 7.sp, color = Color.White.copy(alpha = 0.55f))
            }

            val visibleModules = buildList {
                if (config.fpsEnabled) add(HudModuleType.FPS)
                if (config.cpsEnabled) add(HudModuleType.CPS)
                if (config.coordsEnabled) add(HudModuleType.COORDS)
                if (config.armorEnabled) add(HudModuleType.ARMOR)
                if (config.keystrokesEnabled) add(HudModuleType.KEYSTROKES)
                add(HudModuleType.MENU_BUTTON)
            }

            visibleModules.forEach { module ->
                val pos = config.positions[module] ?: HudPosition(0.1f, 0.1f)
                val xPx = (pos.xNorm * widthPx).roundToInt()
                val yPx = (pos.yNorm * heightPx).roundToInt()
                val scale = config.hudScaleMode.factor

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .pointerInput(module) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDragModule(module, dragAmount.x / widthPx, dragAmount.y / heightPx)
                            }
                        },
                    shape = RoundedCornerShape(6.dp),
                    color = WackBgDark.copy(alpha = config.hudOpacity),
                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.85f))
                ) {
                    val txt = when (module) {
                        HudModuleType.FPS -> "FPS 120"
                        HudModuleType.CPS -> "CPS 14"
                        HudModuleType.COORDS -> "XYZ 124, 64, -80"
                        HudModuleType.ARMOR -> "ARMOR"
                        HudModuleType.KEYSTROKES -> "W A S D"
                        HudModuleType.MENU_BUTTON -> "W"
                    }
                    Text(
                        text = txt, color = activeAccent, fontSize = (9.5f * scale).sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = (7 * scale).dp, vertical = (4 * scale).dp)
                    )
                }
            }
        }

        WackNeonCard {
            Text("Esquema de Cores", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = config.accentTheme == theme,
                        onClick = { onUpdateConfig { it.copy(accentTheme = theme) } },
                        label = { Text(theme.displayName, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = activeAccent.copy(alpha = 0.22f), selectedLabelColor = activeAccent)
                    )
                }
            }
        }

        WackNeonCard {
            Text("Tamanho do HUD", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudScaleMode.entries.forEach { mode ->
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = config.hudScaleMode == mode,
                        onClick = { onUpdateConfig { it.copy(hudScaleMode = mode) } },
                        label = { Text(mode.displayName, fontSize = 12.sp) }
                    )
                }
            }
        }

        WackNeonCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Transparencia do Fundo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(config.hudOpacity.toPercentText(), color = activeAccent, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = config.hudOpacity,
                onValueChange = { v -> onUpdateConfig { it.copy(hudOpacity = v) } },
                valueRange = 0.50f..0.95f,
                colors = SliderDefaults.colors(thumbColor = activeAccent, activeTrackColor = activeAccent)
            )
        }

        Button(
            onClick = onExportNow,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WackCyanNeon, contentColor = WackBgDark)
        ) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("SALVAR LAYOUT & EXPORTAR .MCPACK", fontWeight = FontWeight.ExtraBold)
        }
    }
}

// --- TELA 4: PERFIS JSON ---
@Composable
fun ProfilesScreen(
    profiles: List<ClientConfig>,
    activeProfileId: String,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (String) -> Unit,
    onRenameProfile: (String, String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onExportProfile: (ClientConfig) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ClientConfig?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Perfis (Configs JSON)", style = MaterialTheme.typography.headlineSmall)
                Text("Alterne entre Ranked, BedWars e Ultra FPS", fontSize = 12.sp, color = WackTextMuted)
            }
            FilledIconButton(
                onClick = { showCreateDialog = true },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = WackCyanNeon, contentColor = WackBgDark)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo Perfil")
            }
        }

        profiles.forEach { profile ->
            val isActive = profile.id == activeProfileId
            WackNeonCard(borderColor = if (isActive) WackCyanNeon else WackBorderSubtle) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.profileName, style = MaterialTheme.typography.titleMedium, color = if (isActive) WackCyanNeon else WackTextPrimary)
                            if (isActive) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Ativo", tint = WackGreenSuccess, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tema: ${profile.accentTheme.displayName} • FPS Boost: Nivel ${profile.fpsBoostLevel}", fontSize = 12.sp, color = WackTextMuted)
                    }
                    IconButton(onClick = { renameTarget = profile }) { Icon(Icons.Rounded.Edit, contentDescription = "Renomear", tint = WackTextMuted) }
                    IconButton(onClick = { onDeleteProfile(profile.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir", tint = WackErrorRed) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSelectProfile(profile.id) }, modifier = Modifier.weight(1f), enabled = !isActive, shape = RoundedCornerShape(10.dp)) {
                        Text(if (isActive) "ATIVO" else "CARREGAR", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onExportProfile(profile) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WackPurpleNeon, contentColor = WackTextPrimary)
                    ) {
                        Text("EXPORTAR", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ProfileNameDialog("Novo Perfil WackClient", "Minha Config PvP", { showCreateDialog = false }) { name ->
            onCreateProfile(name)
            showCreateDialog = false
        }
    }
    renameTarget?.let { target ->
        ProfileNameDialog("Renomear Perfil", target.profileName, { renameTarget = null }) { newName ->
            onRenameProfile(target.id, newName)
            renameTarget = null
        }
    }
}

@Composable
private fun ProfileNameDialog(title: String, initialName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WackSurface,
        title = { Text(title, color = WackTextPrimary, fontWeight = FontWeight.Bold) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Nome do perfil") }) },
        confirmButton = {
            Button(onClick = { onConfirm(text) }, colors = ButtonDefaults.buttonColors(containerColor = WackCyanNeon, contentColor = WackBgDark)) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = WackTextMuted) } }
    )
}