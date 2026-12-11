package com.wackclient.app

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
enum class AccentTheme(val displayName: String) {
    CYAN("Ciano Neon"),
    PURPLE("Roxo Neon"),
    WHITE("Branco Clean"),
    CHROMA("RGB / Chroma")
}

@Serializable
enum class HudScaleMode(val displayName: String, val factor: Float) {
    SMALL("Pequeno", 0.85f),
    NORMAL("Normal", 1.0f),
    LARGE("Grande", 1.18f)
}

@Serializable
enum class HudPositionMode(val displayName: String) {
    CUSTOM("Personalizado (Editor)"),
    TOP_LEFT("Superior Esquerdo"),
    TOP_RIGHT("Superior Direito"),
    BOTTOM_LEFT("Inferior Esquerdo"),
    BOTTOM_RIGHT("Inferior Direito")
}

@Serializable
enum class HudModuleType(val label: String) {
    FPS("FPS"),
    CPS("CPS"),
    COORDS("XYZ Coords"),
    ARMOR("Armor HUD"),
    KEYSTROKES("Keystrokes"),
    MENU_BUTTON("Wack Btn")
}

@Serializable
data class HudPosition(
    val xNorm: Float,
    val yNorm: Float
)

@Serializable
data class ClientConfig(
    val id: String,
    val profileName: String,
    val fpsEnabled: Boolean = true,
    val cpsEnabled: Boolean = true,
    val keystrokesEnabled: Boolean = true,
    val coordsEnabled: Boolean = true,
    val armorEnabled: Boolean = true,
    val crosshairEnabled: Boolean = true,
    val autoSprintEnabled: Boolean = true,
    val inventoryUtilityEnabled: Boolean = true,
    val viewModelCleanEnabled: Boolean = true,
    val viewModelScale: Float = 0.72f,
    val viewModelOffsetX: Float = 2.2f,
    val viewModelOffsetY: Float = -2.5f,
    val lowFireEnabled: Boolean = true,
    val lowFireHeight: Float = 0.35f,
    val cleanScoreboard: Boolean = true,
    val noFogEnabled: Boolean = true,
    val clearWaterEnabled: Boolean = true,
    val fpsBoostLevel: Int = 2,
    val hideVignette: Boolean = true,
    val hidePotionEffects: Boolean = false,
    val hudOpacity: Float = 0.80f,
    val menuOpacity: Float = 0.92f,
    val hudScaleMode: HudScaleMode = HudScaleMode.NORMAL,
    val accentTheme: AccentTheme = AccentTheme.CYAN,
    val positionMode: HudPositionMode = HudPositionMode.CUSTOM,
    val positions: Map<HudModuleType, HudPosition> = defaultPositions()
) {
    companion object {
        fun defaultPositions(): Map<HudModuleType, HudPosition> = mapOf(
            HudModuleType.FPS to HudPosition(0.02f, 0.03f),
            HudModuleType.CPS to HudPosition(0.02f, 0.12f),
            HudModuleType.COORDS to HudPosition(0.02f, 0.21f),
            HudModuleType.ARMOR to HudPosition(0.02f, 0.78f),
            HudModuleType.KEYSTROKES to HudPosition(0.86f, 0.68f),
            HudModuleType.MENU_BUTTON to HudPosition(0.94f, 0.03f)
        )
    }
}

object WackDefaultPresets {
    fun all(): List<ClientConfig> = listOf(
        ClientConfig(
            id = "preset_pvp_ranked",
            profileName = "Config PvP Ranked",
            fpsEnabled = true,
            cpsEnabled = true,
            keystrokesEnabled = true,
            coordsEnabled = false,
            armorEnabled = true,
            crosshairEnabled = true,
            autoSprintEnabled = true,
            inventoryUtilityEnabled = true,
            viewModelCleanEnabled = true,
            viewModelScale = 0.68f,
            viewModelOffsetX = 2.6f,
            viewModelOffsetY = -2.8f,
            lowFireEnabled = true,
            lowFireHeight = 0.30f,
            fpsBoostLevel = 1,
            accentTheme = AccentTheme.CYAN
        ),
        ClientConfig(
            id = "preset_bedwars",
            profileName = "Config BedWars",
            fpsEnabled = true,
            cpsEnabled = true,
            keystrokesEnabled = true,
            coordsEnabled = true,
            armorEnabled = true,
            crosshairEnabled = true,
            autoSprintEnabled = true,
            inventoryUtilityEnabled = true,
            viewModelCleanEnabled = true,
            viewModelScale = 0.75f,
            lowFireEnabled = true,
            lowFireHeight = 0.35f,
            fpsBoostLevel = 1,
            accentTheme = AccentTheme.PURPLE
        ),
        ClientConfig(
            id = "preset_ultra_fps",
            profileName = "Config Celular Fraco / Ultra FPS",
            fpsEnabled = true,
            cpsEnabled = false,
            keystrokesEnabled = false,
            coordsEnabled = true,
            armorEnabled = false,
            crosshairEnabled = true,
            autoSprintEnabled = true,
            inventoryUtilityEnabled = true,
            viewModelCleanEnabled = true,
            viewModelScale = 0.62f,
            lowFireEnabled = true,
            lowFireHeight = 0.25f,
            fpsBoostLevel = 2,
            hideVignette = true,
            hidePotionEffects = true,
            hudOpacity = 0.55f,
            hudScaleMode = HudScaleMode.SMALL,
            accentTheme = AccentTheme.WHITE,
            positionMode = HudPositionMode.TOP_LEFT
        )
    )
}

@Serializable
data class ProfilesEnvelope(
    val activeProfileId: String,
    val profiles: List<ClientConfig>
)

class ProfileRepository(context: Context) {
    private val storageFile = File(context.filesDir, "wackclient_profiles.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadAll(): ProfilesEnvelope {
        if (!storageFile.exists()) {
            val defaults = WackDefaultPresets.all()
            val initial = ProfilesEnvelope(defaults.first().id, defaults)
            saveAll(initial)
            return initial
        }
        return runCatching {
            json.decodeFromString<ProfilesEnvelope>(storageFile.readText())
        }.getOrElse {
            val defaults = WackDefaultPresets.all()
            ProfilesEnvelope(defaults.first().id, defaults)
        }
    }

    fun saveAll(envelope: ProfilesEnvelope) {
        storageFile.writeText(json.encodeToString(envelope))
    }
}