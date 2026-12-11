package com.wackclient.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.*
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

sealed class ExportResult {
    data class Success(val file: File, val launchedMinecraft: Boolean) : ExportResult()
    data class Error(val message: String) : ExportResult()
}

object WackTextureGenerator {

    fun generatePackIcon(outFile: File) {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(13, 15, 20))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                Color.rgb(0, 229, 255),
                Color.rgb(168, 85, 247),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(6f, 6f, size - 6f, size - 6f), 20f, 20f, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textSize = 68f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val yPos = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText("W", size / 2f, yPos, textPaint)
        savePng(bmp, outFile)
    }

    fun generatePanelBg(outFile: File) {
        val size = 24
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 5f, 5f, paint)
        savePng(bmp, outFile)
    }

    fun generateMinimalCrosshair(outFile: File) {
        val size = 24
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        canvas.drawRect(11f, 3f, 13f, 9f, paint)
        canvas.drawRect(11f, 15f, 13f, 21f, paint)
        canvas.drawRect(3f, 11f, 9f, 13f, paint)
        canvas.drawRect(15f, 11f, 21f, 13f, paint)
        savePng(bmp, outFile)
    }

    fun generateLowFireTexture(outFile: File, heightFraction: Float, frameIndex: Int) {
        val width = 16
        val height = 16
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val clamped = heightFraction.coerceIn(0.18f, 0.90f)
        val activeRows = (height * clamped).toInt().coerceAtLeast(3)
        val startY = height - activeRows

        for (y in 0 until height) {
            for (x in 0 until width) {
                if (y < startY) {
                    bmp.setPixel(x, y, Color.TRANSPARENT)
                } else {
                    val progress = (y - startY).toFloat() / activeRows.toFloat()
                    val wave = ((x + frameIndex * 2) % 3 == 0)
                    val px = when {
                        progress < 0.25f && wave -> Color.TRANSPARENT
                        progress < 0.45f -> Color.argb(215, 255, 190, 40)
                        progress < 0.75f -> Color.argb(235, 255, 115, 15)
                        else -> Color.argb(250, 235, 55, 10)
                    }
                    bmp.setPixel(x, y, px)
                }
            }
        }
        savePng(bmp, outFile)
    }

    fun generateDigitTexture(outFile: File, digit: Int) {
        val w = 16
        val h = 24
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val yPos = (h / 2f) - ((paint.descent() + paint.ascent()) / 2f)
        canvas.drawText(digit.toString(), w / 2f, yPos, paint)
        savePng(bmp, outFile)
    }

    private fun savePng(bmp: Bitmap, outFile: File) {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
    }
}

object WackPackTemplates {

    private val prettyJson = Json { prettyPrint = true }

    fun buildManifest(config: ClientConfig): String {
        val headerUuid = UUID.nameUUIDFromBytes("wackclient_header_${config.id}".toByteArray()).toString()
        val moduleUuid = UUID.nameUUIDFromBytes("wackclient_module_${config.id}".toByteArray()).toString()
        val root = buildJsonObject {
            put("format_version", 2)
            putJsonObject("header") {
                put("name", "§bWack§fClient §7(${config.profileName})")
                put("description", "§7Cliente Legitimo PvP & FPS Boost\n§bGerado pelo App WackClient")
                put("uuid", headerUuid)
                putJsonArray("version") { add(1); add(0); add(0) }
                putJsonArray("min_engine_version") { add(1); add(21); add(0) }
            }
            putJsonArray("modules") {
                addJsonObject {
                    put("description", "WackClient Resources")
                    put("type", "resources")
                    put("uuid", moduleUuid)
                    putJsonArray("version") { add(1); add(0); add(0) }
                }
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    fun buildGlobalVariables(config: ClientConfig): String {
        val accentRgb = when (config.accentTheme) {
            AccentTheme.CYAN -> listOf(0.0, 0.898, 1.0)
            AccentTheme.PURPLE -> listOf(0.659, 0.333, 0.969)
            AccentTheme.WHITE -> listOf(0.973, 0.980, 0.988)
            AccentTheme.CHROMA -> listOf(0.0, 0.898, 1.0)
        }

        val fpsPos = config.positions[HudModuleType.FPS] ?: HudPosition(0.02f, 0.03f)
        val cpsPos = config.positions[HudModuleType.CPS] ?: HudPosition(0.02f, 0.12f)
        val coordsPos = config.positions[HudModuleType.COORDS] ?: HudPosition(0.02f, 0.21f)
        val armorPos = config.positions[HudModuleType.ARMOR] ?: HudPosition(0.02f, 0.78f)
        val keysPos = config.positions[HudModuleType.KEYSTROKES] ?: HudPosition(0.86f, 0.68f)
        val menuPos = config.positions[HudModuleType.MENU_BUTTON] ?: HudPosition(0.94f, 0.03f)

        fun topLeftOffset(p: HudPosition) = listOf((p.xNorm * 540f).toInt(), (p.yNorm * 320f).toInt())
        fun bottomLeftOffset(p: HudPosition) = listOf((p.xNorm * 540f).toInt(), -((1f - p.yNorm) * 320f).toInt())
        fun bottomRightOffset(p: HudPosition) = listOf(-((1f - p.xNorm) * 560f).toInt(), -((1f - p.yNorm) * 320f).toInt())
        fun topRightOffset(p: HudPosition) = listOf(-((1f - p.xNorm) * 600f).toInt(), (p.yNorm * 320f).toInt())

        val obj = buildJsonObject {
            put("\$wack_version", "WackClient v1.0")
            putJsonArray("\$wack_bg_color") { add(0.051); add(0.059); add(0.078) }
            putJsonArray("\$wack_surface_color") { add(0.086); add(0.102); add(0.141) }
            putJsonArray("\$wack_accent_color") { accentRgb.forEach { add(it) } }
            putJsonArray("\$wack_secondary_accent") { add(0.659); add(0.333); add(0.969) }
            putJsonArray("\$wack_text_primary") { add(0.973); add(0.980); add(0.988) }
            putJsonArray("\$wack_text_muted") { add(0.580); add(0.639); add(0.722) }

            put("\$wack_bg_alpha", config.hudOpacity)
            put("\$wack_menu_alpha", config.menuOpacity)

            putJsonArray("\$wack_menu_btn_offset") { topRightOffset(menuPos).forEach { add(it) } }
            putJsonArray("\$wack_fps_offset") { topLeftOffset(fpsPos).forEach { add(it) } }
            putJsonArray("\$wack_cps_offset") { topLeftOffset(cpsPos).forEach { add(it) } }
            putJsonArray("\$wack_coords_offset") { topLeftOffset(coordsPos).forEach { add(it) } }
            putJsonArray("\$wack_armor_offset") { bottomLeftOffset(armorPos).forEach { add(it) } }
            putJsonArray("\$wack_keystrokes_offset") { bottomRightOffset(keysPos).forEach { add(it) } }
            putJsonArray("\$wack_sprint_offset") { add(8); add(-22) }

            put("\$wack_fps_default", config.fpsEnabled)
            put("\$wack_cps_default", config.cpsEnabled)
            put("\$wack_coords_default", config.coordsEnabled)
            put("\$wack_keystrokes_default", config.keystrokesEnabled)
            put("\$wack_armor_default", config.armorEnabled)
            put("\$wack_crosshair_default", config.crosshairEnabled)
            put("\$wack_autosprint_default", config.autoSprintEnabled)
            put("\$wack_inv_util_default", config.inventoryUtilityEnabled)

            put("\$wack_hide_vignette_default", config.hideVignette)
            put("\$wack_hide_effects_default", config.hidePotionEffects)
            put("\$wack_clean_scoreboard_default", config.cleanScoreboard)

            put("\$wack_pos_custom_default", config.positionMode == HudPositionMode.CUSTOM)
            put("\$wack_pos_tl_default", config.positionMode == HudPositionMode.TOP_LEFT)
            put("\$wack_pos_tr_default", config.positionMode == HudPositionMode.TOP_RIGHT)
            put("\$wack_pos_bl_default", config.positionMode == HudPositionMode.BOTTOM_LEFT)
            put("\$wack_pos_br_default", config.positionMode == HudPositionMode.BOTTOM_RIGHT)

            put("\$wack_scale_small_default", config.hudScaleMode == HudScaleMode.SMALL)
            put("\$wack_scale_normal_default", config.hudScaleMode == HudScaleMode.NORMAL)
            put("\$wack_scale_large_default", config.hudScaleMode == HudScaleMode.LARGE)

            put("\$wack_opacity_low_default", config.hudOpacity <= 0.65f)
            put("\$wack_opacity_med_default", config.hudOpacity > 0.65f && config.hudOpacity < 0.88f)
            put("\$wack_opacity_high_default", config.hudOpacity >= 0.88f)

            put("\$wack_theme_cyan_default", config.accentTheme == AccentTheme.CYAN)
            put("\$wack_theme_purple_default", config.accentTheme == AccentTheme.PURPLE)
            put("\$wack_theme_white_default", config.accentTheme == AccentTheme.WHITE)
            put("\$wack_theme_chroma_default", config.accentTheme == AccentTheme.CHROMA)
        }
        return prettyJson.encodeToString(JsonObject.serializer(), obj)
    }

    fun buildViewModelAnimation(config: ClientConfig): String {
        val scale = if (config.viewModelCleanEnabled) config.viewModelScale else 1.0f
        val offX = if (config.viewModelCleanEnabled) config.viewModelOffsetX else 0.0f
        val offY = if (config.viewModelCleanEnabled) config.viewModelOffsetY else 0.0f
        val offZ = if (config.viewModelCleanEnabled) -1.8f else 0.0f

        val obj = buildJsonObject {
            put("format_version", "1.8.0")
            putJsonObject("animations") {
                putJsonObject("animation.wack.viewmodel_clean") {
                    put("loop", true)
                    putJsonObject("bones") {
                        putJsonObject("rightItem") {
                            putJsonArray("position") { add(offX); add(offY); add(offZ) }
                            putJsonArray("rotation") { add(0.0); add(-4.0); add(2.0) }
                            putJsonArray("scale") { add(scale); add(scale); add(scale) }
                        }
                        putJsonObject("leftItem") {
                            putJsonArray("position") { add(-offX); add(offY); add(offZ) }
                            putJsonArray("scale") { add(scale * 0.95f); add(scale * 0.95f); add(scale * 0.95f) }
                        }
                    }
                }
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), obj)
    }

    fun buildFog(identifier: String, airStart: Double, airEnd: Double, waterStart: Double, waterEnd: Double): String {
        val obj = buildJsonObject {
            put("format_version", "1.16.100")
            putJsonObject("minecraft:fog_settings") {
                putJsonObject("description") { put("identifier", identifier) }
                putJsonObject("distance") {
                    putJsonObject("air") {
                        put("fog_start", airStart)
                        put("fog_end", airEnd)
                        put("fog_color", "#ABD2FF")
                        put("render_distance_type", "fixed")
                    }
                    putJsonObject("water") {
                        put("fog_start", waterStart)
                        put("fog_end", waterEnd)
                        put("fog_color", "#2E7CF6")
                        put("render_distance_type", "fixed")
                    }
                }
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), obj)
    }

    fun buildParticle(identifier: String, count: Int): String {
        val obj = buildJsonObject {
            put("format_version", "1.10.0")
            putJsonObject("particle_effect") {
                putJsonObject("description") {
                    put("identifier", identifier)
                    putJsonObject("basic_render_parameters") {
                        put("material", "particles_alpha")
                        put("texture", "textures/particle/particles")
                    }
                }
                putJsonObject("components") {
                    putJsonObject("minecraft:emitter_rate_instant") { put("num_particles", count) }
                    putJsonObject("minecraft:emitter_lifetime_once") { put("active_time", 0.05) }
                }
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), obj)
    }

    // __D__ e substituido por $ em tempo de execucao para manter JSON UI limpo
    val uiDefsJson: String = """
        {
          "ui_defs": [
            "ui/wack_theme.json",
            "ui/wack_hud_modules.json",
            "ui/wack_mod_menu.json"
          ]
        }
    """.trimIndent()

    val flipbookTexturesJson: String = """
        [
          {"flipbook_texture": "textures/blocks/fire_0", "atlas_tile": "fire_0", "ticks_per_frame": 2},
          {"flipbook_texture": "textures/blocks/fire_1", "atlas_tile": "fire_1", "ticks_per_frame": 2}
        ]
    """.trimIndent()

    val wackDigitsGeoJson: String = """
        {
          "format_version": "1.12.0",
          "minecraft:geometry": [{
            "description": {
              "identifier": "geometry.wack.hud_digits",
              "texture_width": 16,
              "texture_height": 16,
              "visible_bounds_width": 2,
              "visible_bounds_height": 2,
              "visible_bounds_offset": [0, 1, 0]
            },
            "bones": [{
              "name": "wack_hud_root",
              "pivot": [0, 24, 0],
              "cubes": [{"origin": [-3, 25, -8], "size": [2, 3, 0], "uv": [0, 0]}]
            }]
          }]
        }
    """.trimIndent()

    val wackRenderControllerJson: String = """
        {
          "format_version": "1.10.0",
          "render_controllers": {
            "controller.render.wack_fps_digit": {
              "arrays": {
                "textures": {
                  "Array.digits": [
                    "Texture.w_d0","Texture.w_d1","Texture.w_d2","Texture.w_d3","Texture.w_d4",
                    "Texture.w_d5","Texture.w_d6","Texture.w_d7","Texture.w_d8","Texture.w_d9"
                  ]
                }
              },
              "geometry": "Geometry.wack_digits",
              "materials": [{"*": "Material.wack_hud_mat"}],
              "textures": ["Array.digits[math.clamp(math.floor(math.mod(v.wack_fps, 10)), 0, 9)]"]
            }
          }
        }
    """.trimIndent()

    val playerEntityJson: String = """
        {
          "format_version": "1.10.0",
          "minecraft:client_entity": {
            "description": {
              "identifier": "minecraft:player",
              "materials": {
                "default": "entity_alphatest",
                "cape": "entity_alphatest",
                "animated": "player_animated",
                "spectator": "player_spectator",
                "wack_hud_mat": "entity_alphatest"
              },
              "textures": {
                "default": "textures/entity/steve",
                "cape": "textures/entity/cape_invisible",
                "w_d0": "textures/wack/digits/d0","w_d1": "textures/wack/digits/d1",
                "w_d2": "textures/wack/digits/d2","w_d3": "textures/wack/digits/d3",
                "w_d4": "textures/wack/digits/d4","w_d5": "textures/wack/digits/d5",
                "w_d6": "textures/wack/digits/d6","w_d7": "textures/wack/digits/d7",
                "w_d8": "textures/wack/digits/d8","w_d9": "textures/wack/digits/d9"
              },
              "geometry": {
                "default": "geometry.humanoid.custom",
                "cape": "geometry.cape",
                "wack_digits": "geometry.wack.hud_digits"
              },
              "scripts": {
                "scale": "0.9375",
                "initialize": [
                  "variable.is_holding_right = 0.0;","variable.is_blinking = 0.0;",
                  "variable.last_blink_time = 0.0;","variable.hand_bob = 0.0;",
                  "variable.wack_fps = 60.0;","variable.wack_cps = 0.0;",
                  "variable.wack_swing_acc = 0.0;","variable.wack_timer = 0.0;",
                  "variable.wack_prev_attack = 0.0;"
                ],
                "pre_animation": [
                  "variable.helmet_layer_visible = 1.0;","variable.leg_layer_visible = 1.0;",
                  "variable.boot_layer_visible = 1.0;","variable.chest_layer_visible = 1.0;",
                  "variable.attack_body_rot_y = Math.sin(360*Math.sqrt(variable.attack_time)) * 5.0;",
                  "variable.tcos0 = (Math.cos(query.modified_distance_moved * 38.17) * query.modified_move_speed / variable.gliding_speed_value) * 57.3;",
                  "variable.first_person_rotation_factor = math.sin((1 - variable.attack_time) * 180.0);",
                  "variable.hand_bob = query.life_time < 0.01 ? 0.0 : variable.hand_bob + ((query.is_on_ground && query.is_alive ? math.clamp(math.sqrt(math.pow(query.position_delta(0), 2.0) + math.pow(query.position_delta(2), 2.0)), 0.0, 0.1) : 0.0) - variable.hand_bob) * 0.02;",
                  "variable.wack_fps = variable.wack_fps * 0.90 + (1.0 / math.max(query.delta_time, 0.001)) * 0.10;",
                  "variable.wack_timer = variable.wack_timer + query.delta_time;",
                  "variable.wack_swing_acc = variable.wack_swing_acc + ((variable.attack_time > 0.0 && variable.wack_prev_attack == 0.0) ? 1.0 : 0.0);",
                  "variable.wack_prev_attack = variable.attack_time;",
                  "variable.wack_cps = variable.wack_timer >= 1.0 ? variable.wack_swing_acc : variable.wack_cps;",
                  "variable.wack_swing_acc = variable.wack_timer >= 1.0 ? 0.0 : variable.wack_swing_acc;",
                  "variable.wack_timer = variable.wack_timer >= 1.0 ? 0.0 : variable.wack_timer;"
                ],
                "animate": [
                  "root",
                  {"wack_viewmodel": "variable.is_first_person && !variable.map_face_icon"}
                ]
              },
              "animations": {
                "root": "controller.animation.player.root",
                "base_controller": "controller.animation.player.base",
                "hudplayer": "controller.animation.player.hudplayer",
                "humanoid_base_pose": "animation.humanoid.base_pose",
                "look_at_target": "controller.animation.humanoid.look_at_target",
                "look_at_target_ui": "animation.player.look_at_target.ui",
                "look_at_target_default": "animation.humanoid.look_at_target.default",
                "look_at_target_gliding": "animation.humanoid.look_at_target.gliding",
                "look_at_target_swimming": "animation.humanoid.look_at_target.swimming",
                "look_at_target_inverted": "animation.player.look_at_target.inverted",
                "cape": "animation.player.cape",
                "swimming.legs": "animation.player.swim.legs",
                "riding.arms": "animation.player.riding.arms",
                "riding.legs": "animation.player.riding.legs",
                "holding": "animation.player.holding",
                "brandish_spear": "animation.humanoid.brandish_spear",
                "holding_spyglass": "animation.humanoid.holding_spyglass",
                "charging": "animation.humanoid.charging",
                "bob": "animation.player.bob",
                "damage_nearby_mobs": "animation.humanoid.damage_nearby_mobs",
                "bow_and_arrow": "animation.humanoid.bow_and_arrow",
                "use_item_progress": "animation.humanoid.use_item_progress",
                "skeleton_attack": "animation.skeleton.attack",
                "sleeping": "animation.player.sleeping",
                "first_person_base_pose": "animation.player.first_person.base_pose",
                "first_person_empty_hand": "animation.player.first_person.empty_hand",
                "first_person_swap_item": "animation.player.first_person.swap_item",
                "first_person_shield_block": "animation.player.first_person.shield_block",
                "first_person_attack_controller": "controller.animation.player.first_person_attack",
                "first_person_attack_rotation": "animation.player.first_person.attack_rotation",
                "first_person_vr_attack_rotation": "animation.player.first_person.vr_attack_rotation",
                "first_person_walk": "animation.player.first_person.walk",
                "first_person_map_controller": "controller.animation.player.first_person_map",
                "first_person_map_hold": "animation.player.first_person.map_hold",
                "first_person_map_hold_attack": "animation.player.first_person.map_hold_attack",
                "first_person_map_hold_off_hand": "animation.player.first_person.map_hold_off_hand",
                "first_person_map_hold_main_hand": "animation.player.first_person.map_hold_main_hand",
                "first_person_crossbow_equipped": "animation.player.first_person.crossbow_equipped",
                "third_person_crossbow_equipped": "animation.player.crossbow_equipped",
                "third_person_bow_equipped": "animation.player.bow_equipped",
                "crossbow_hold": "animation.player.crossbow_hold",
                "crossbow_controller": "controller.animation.player.crossbow",
                "shield_block_main_hand": "animation.player.shield_block_main_hand",
                "shield_block_off_hand": "animation.player.shield_block_off_hand",
                "blink": "controller.animation.player.blink",
                "wack_viewmodel": "animation.wack.viewmodel_clean"
              },
              "render_controllers": [
                {"controller.render.player.first_person": "variable.is_first_person"},
                {"controller.render.player.third_person": "!variable.is_first_person && !variable.map_face_icon"},
                {"controller.render.player.map": "variable.map_face_icon"},
                {"controller.render.wack_fps_digit": "variable.is_first_person"}
              ],
              "enable_attachables": true
            }
          }
        }
    """.trimIndent()

    val wackThemeJson: String = """
        {
          "namespace": "wack_theme",
          "chroma_cyan_to_purple": {"anim_type": "color", "duration": 1.6, "from": [0.0,0.898,1.0], "to": [0.659,0.333,0.969], "next": "@wack_theme.chroma_purple_to_pink"},
          "chroma_purple_to_pink": {"anim_type": "color", "duration": 1.6, "from": [0.659,0.333,0.969], "to": [1.0,0.25,0.55], "next": "@wack_theme.chroma_pink_to_cyan"},
          "chroma_pink_to_cyan": {"anim_type": "color", "duration": 1.6, "from": [1.0,0.25,0.55], "to": [0.0,0.898,1.0], "next": "@wack_theme.chroma_cyan_to_purple"},
          "dynamic_accent_bar": {
            "type": "panel", "__D__bar_size": ["100%", 2], "size": "__D__bar_size",
            "controls": [
              {"accent_cyan": {"type": "image", "texture": "textures/ui/White", "color": [0.0,0.898,1.0], "size": ["100%","100%"], "bindings": [{"binding_type": "view", "source_control_name": "theme_cyan_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"accent_purple": {"type": "image", "texture": "textures/ui/White", "color": [0.659,0.333,0.969], "size": ["100%","100%"], "bindings": [{"binding_type": "view", "source_control_name": "theme_purple_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"accent_white": {"type": "image", "texture": "textures/ui/White", "color": [0.973,0.980,0.988], "size": ["100%","100%"], "bindings": [{"binding_type": "view", "source_control_name": "theme_white_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"accent_chroma": {"type": "image", "texture": "textures/ui/White", "size": ["100%","100%"], "anims": ["@wack_theme.chroma_cyan_to_purple"], "bindings": [{"binding_type": "view", "source_control_name": "theme_chroma_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}}
            ]
          },
          "dynamic_opacity_bg": {
            "type": "panel", "size": ["100%","100%"],
            "controls": [
              {"bg_low": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 4, "color": "__D__wack_bg_color", "alpha": 0.55, "size": ["100%","100%"], "bindings": [{"binding_type": "view", "source_control_name": "opacity_low_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"bg_med": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 4, "color": "__D__wack_bg_color", "alpha": 0.80, "size": ["100%","100%"], "bindings": [{"binding_type": "view", "source_control_name": "opacity_med_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"bg_high": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 4, "color": "__D__wack_bg_color", "alpha": 0.95, "size": ["100%","100%"], "bindings": [{"binding_type": "view", "source_control_name": "opacity_high_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}}
            ]
          },
          "dynamic_scale_label": {
            "type": "panel", "__D__label_text": "", "__D__label_color": "__D__wack_text_primary", "size": ["100%c","100%c"],
            "controls": [
              {"lbl_small": {"type": "label", "text": "__D__label_text", "color": "__D__label_color", "font_scale_factor": 0.85, "bindings": [{"binding_type": "view", "source_control_name": "scale_small_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"lbl_normal": {"type": "label", "text": "__D__label_text", "color": "__D__label_color", "font_scale_factor": 1.0, "bindings": [{"binding_type": "view", "source_control_name": "scale_normal_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"lbl_large": {"type": "label", "text": "__D__label_text", "color": "__D__label_color", "font_scale_factor": 1.2, "bindings": [{"binding_type": "view", "source_control_name": "scale_large_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}}
            ]
          },
          "switch_visual": {
            "type": "panel", "size": ["100%","100%"], "__D__is_checked": false, "__D__is_hover": false,
            "controls": [
              {"card_bg": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 4, "color": "__D__wack_surface_color", "alpha": 0.92, "size": ["100%","100%"]}},
              {"hover_tint": {"type": "image", "texture": "textures/ui/White", "color": [1.0,1.0,1.0], "alpha": 0.08, "visible": "__D__is_hover", "size": ["100%","100%"]}},
              {"content_row": {
                "type": "stack_panel", "orientation": "horizontal", "size": ["100% - 12px","100%"], "anchor_from": "center", "anchor_to": "center",
                "controls": [
                  {"text_col": {"type": "stack_panel", "orientation": "vertical", "size": ["fill","100%c"], "controls": [
                    {"title": {"type": "label", "text": "__D__module_title", "color": "__D__wack_text_primary", "font_scale_factor": 0.92, "size": ["100%","default"]}},
                    {"subtitle": {"type": "label", "text": "__D__module_desc", "color": "__D__wack_text_muted", "font_scale_factor": 0.72, "size": ["100%","default"]}}
                  ]}},
                  {"pill_holder": {"type": "panel", "size": [30,"100%"], "controls": [
                    {"pill_track": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 3, "size": [28,14], "anchor_from": "center", "anchor_to": "center", "color": [0.16,0.19,0.25], "controls": [
                      {"pill_active_fill": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 3, "visible": "__D__is_checked", "color": "__D__wack_accent_color", "alpha": 0.85, "size": ["100%","100%"]}},
                      {"pill_knob_off": {"type": "image", "texture": "textures/ui/White", "visible": "(not __D__is_checked)", "color": [0.75,0.80,0.88], "size": [10,10], "offset": [2,0], "anchor_from": "left_middle", "anchor_to": "left_middle"}},
                      {"pill_knob_on": {"type": "image", "texture": "textures/ui/White", "visible": "__D__is_checked", "color": [1.0,1.0,1.0], "size": [10,10], "offset": [-2,0], "anchor_from": "right_middle", "anchor_to": "right_middle"}}
                    ]}}
                  ]}}
                ]
              }}
            ]
          },
          "module_switch@common.toggle": {
            "size": ["100%", 34], "__D__module_title": "Module", "__D__module_desc": "Desc", "__D__toggle_default_state": false, "__D__toggle_binding_type": "global",
            "__D__checked_control": "wack_theme.switch_checked", "__D__unchecked_control": "wack_theme.switch_unchecked",
            "__D__checked_hover_control": "wack_theme.switch_checked_hover", "__D__unchecked_hover_control": "wack_theme.switch_unchecked_hover",
            "__D__checked_locked_control": "wack_theme.switch_checked", "__D__unchecked_locked_control": "wack_theme.switch_unchecked",
            "__D__checked_locked_hover_control": "wack_theme.switch_checked", "__D__unchecked_locked_hover_control": "wack_theme.switch_unchecked"
          },
          "switch_checked@wack_theme.switch_visual": {"__D__is_checked": true, "__D__is_hover": false},
          "switch_unchecked@wack_theme.switch_visual": {"__D__is_checked": false, "__D__is_hover": false},
          "switch_checked_hover@wack_theme.switch_visual": {"__D__is_checked": true, "__D__is_hover": true},
          "switch_unchecked_hover@wack_theme.switch_visual": {"__D__is_checked": false, "__D__is_hover": true},
          "chip_visual": {
            "type": "panel", "size": ["100%","100%"], "__D__chip_checked": false, "__D__chip_hover": false,
            "controls": [
              {"bg": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 3, "color": "__D__wack_surface_color", "alpha": 0.9, "size": ["100%","100%"]}},
              {"active_border": {"type": "image", "texture": "textures/ui/White", "visible": "__D__chip_checked", "color": "__D__wack_accent_color", "alpha": 0.25, "size": ["100%","100%"]}},
              {"active_bar": {"type": "image", "texture": "textures/ui/White", "visible": "__D__chip_checked", "color": "__D__wack_accent_color", "size": ["100%",2], "anchor_from": "bottom_middle", "anchor_to": "bottom_middle"}},
              {"label": {"type": "label", "text": "__D__chip_text", "color": "__D__wack_text_primary", "font_scale_factor": 0.82, "anchor_from": "center", "anchor_to": "center"}}
            ]
          },
          "radio_chip@common.toggle": {
            "size": ["fill", 22], "__D__chip_text": "Option", "__D__radio_toggle_group": true, "__D__toggle_binding_type": "global",
            "__D__checked_control": "wack_theme.chip_checked", "__D__unchecked_control": "wack_theme.chip_unchecked",
            "__D__checked_hover_control": "wack_theme.chip_checked_hover", "__D__unchecked_hover_control": "wack_theme.chip_unchecked_hover",
            "__D__checked_locked_control": "wack_theme.chip_checked", "__D__unchecked_locked_control": "wack_theme.chip_unchecked",
            "__D__checked_locked_hover_control": "wack_theme.chip_checked", "__D__unchecked_locked_hover_control": "wack_theme.chip_unchecked"
          },
          "chip_checked@wack_theme.chip_visual": {"__D__chip_checked": true, "__D__chip_hover": false},
          "chip_unchecked@wack_theme.chip_visual": {"__D__chip_checked": false, "__D__chip_hover": false},
          "chip_checked_hover@wack_theme.chip_visual": {"__D__chip_checked": true, "__D__chip_hover": true},
          "chip_unchecked_hover@wack_theme.chip_visual": {"__D__chip_checked": false, "__D__chip_hover": true}
        }
    """.trimIndent().replace("__D__", "$")

    val wackHudModulesJson: String = """
        {
          "namespace": "wack_hud",
          "hud_card_shell": {
            "type": "panel", "__D__card_w": 74, "__D__card_h": 24, "size": ["__D__card_w","__D__card_h"],
            "controls": [
              {"bg@wack_theme.dynamic_opacity_bg": {}},
              {"top_accent@wack_theme.dynamic_accent_bar": {"__D__bar_size": ["100% - 6px", 1.5], "anchor_from": "top_middle", "anchor_to": "top_middle", "offset": [0, 1]}},
              {"card_content": {"type": "panel", "size": ["100% - 8px","100% - 6px"], "anchor_from": "center", "anchor_to": "center", "controls": "__D__card_controls"}}
            ]
          },
          "fps_module@wack_hud.hud_card_shell": {
            "__D__card_w": 76, "__D__card_h": 24,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_fps_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "__D__card_controls": [{"row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%","100%"], "controls": [
              {"tag@wack_theme.dynamic_scale_label": {"__D__label_text": "FPS", "__D__label_color": "__D__wack_accent_color", "anchor_from": "left_middle", "anchor_to": "left_middle"}},
              {"sp": {"type": "panel", "size": ["fill","100%"]}},
              {"b@wack_theme.dynamic_scale_label": {"__D__label_text": "LIVE", "__D__label_color": "__D__wack_text_muted", "anchor_from": "right_middle", "anchor_to": "right_middle"}}
            ]}}]
          },
          "cps_module@wack_hud.hud_card_shell": {
            "__D__card_w": 76, "__D__card_h": 24,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_cps_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "__D__card_controls": [{"row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%","100%"], "controls": [
              {"tag@wack_theme.dynamic_scale_label": {"__D__label_text": "CPS", "__D__label_color": "__D__wack_secondary_accent", "anchor_from": "left_middle", "anchor_to": "left_middle"}},
              {"sp": {"type": "panel", "size": ["fill","100%"]}},
              {"b@wack_theme.dynamic_scale_label": {"__D__label_text": "SWING", "__D__label_color": "__D__wack_text_muted", "anchor_from": "right_middle", "anchor_to": "right_middle"}}
            ]}}]
          },
          "autosprint_badge@wack_hud.hud_card_shell": {
            "__D__card_w": 84, "__D__card_h": 20,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_autosprint_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "__D__card_controls": [{"row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%","100%"], "controls": [
              {"tag@wack_theme.dynamic_scale_label": {"__D__label_text": "SPRINT", "__D__label_color": "__D__wack_accent_color", "anchor_from": "left_middle", "anchor_to": "left_middle"}},
              {"sp": {"type": "panel", "size": ["fill","100%"]}},
              {"b@wack_theme.dynamic_scale_label": {"__D__label_text": "[PVP]", "__D__label_color": [0.133,0.773,0.369], "anchor_from": "right_middle", "anchor_to": "right_middle"}}
            ]}}]
          },
          "coords_module@wack_hud.hud_card_shell": {
            "__D__card_w": 116, "__D__card_h": 24,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_coords_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "__D__card_controls": [{"row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%","100%"], "controls": [
              {"xyz": {"type": "label", "text": "XYZ", "color": "__D__wack_accent_color", "font_scale_factor": 0.82, "size": [22,"default"], "anchor_from": "left_middle", "anchor_to": "left_middle"}},
              {"pos": {"type": "label", "text": "#text", "color": "__D__wack_text_primary", "font_scale_factor": 0.85, "anchor_from": "left_middle", "anchor_to": "left_middle", "bindings": [{"binding_name": "#player_position_text", "binding_name_override": "#text", "binding_type": "global"}]}}
            ]}}]
          },
          "keystroke_key": {
            "type": "panel", "__D__key_text": "W", "__D__key_w": 20, "__D__key_h": 20, "size": ["__D__key_w","__D__key_h"],
            "controls": [
              {"bg@wack_theme.dynamic_opacity_bg": {}},
              {"lbl": {"type": "label", "text": "__D__key_text", "color": "__D__wack_text_primary", "font_scale_factor": 0.82, "anchor_from": "center", "anchor_to": "center"}}
            ]
          },
          "keystrokes_module": {
            "type": "stack_panel", "orientation": "vertical", "size": [66,66],
            "bindings": [{"binding_type": "view", "source_control_name": "wack_keystrokes_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [
              {"r1": {"type": "panel", "size": [66,21], "controls": [{"kw@wack_hud.keystroke_key": {"__D__key_text": "W", "anchor_from": "center", "anchor_to": "center"}}]}},
              {"r2": {"type": "stack_panel", "orientation": "horizontal", "size": [66,21], "controls": [
                {"ka@wack_hud.keystroke_key": {"__D__key_text": "A"}}, {"s1": {"type": "panel", "size": [3,20]}},
                {"ks@wack_hud.keystroke_key": {"__D__key_text": "S"}}, {"s2": {"type": "panel", "size": [3,20]}},
                {"kd@wack_hud.keystroke_key": {"__D__key_text": "D"}}
              ]}},
              {"r3": {"type": "stack_panel", "orientation": "horizontal", "size": [66,21], "controls": [
                {"kl@wack_hud.keystroke_key": {"__D__key_text": "ATK", "__D__key_w": 31, "__D__key_h": 18}}, {"s3": {"type": "panel", "size": [4,18]}},
                {"kr@wack_hud.keystroke_key": {"__D__key_text": "USE", "__D__key_w": 31, "__D__key_h": 18}}
              ]}}
            ]
          },
          "armor_module@wack_hud.hud_card_shell": {
            "__D__card_w": 92, "__D__card_h": 34,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_armor_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "__D__card_controls": [{"row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%","100%"], "controls": [
              {"doll": {"type": "custom", "renderer": "hud_player_renderer", "size": [22,26], "offset": [0,14], "layer": 10}},
              {"col": {"type": "stack_panel", "orientation": "vertical", "size": ["fill","100%"], "controls": [
                {"t": {"type": "label", "text": "ARMOR HUD", "color": "__D__wack_accent_color", "font_scale_factor": 0.72}},
                {"bars@hud.armor_rend": {"size": ["100%",10]}}
              ]}}
            ]}}]
          },
          "custom_crosshair_overlay": {
            "type": "panel", "size": [14,14], "anchor_from": "center", "anchor_to": "center", "layer": 50,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_crosshair_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [{"sprite": {"type": "image", "texture": "textures/wack/crosshair_custom", "color": "__D__wack_accent_color", "size": [12,12], "anchor_from": "center", "anchor_to": "center"}}]
          },
          "hud_stack_modules": {
            "type": "stack_panel", "orientation": "vertical", "size": ["100%c","100%c"],
            "controls": [
              {"fps@wack_hud.fps_module": {}}, {"p1": {"type": "panel", "size": [1,4]}},
              {"cps@wack_hud.cps_module": {}}, {"p2": {"type": "panel", "size": [1,4]}},
              {"coords@wack_hud.coords_module": {}}, {"p3": {"type": "panel", "size": [1,4]}},
              {"sprint@wack_hud.autosprint_badge": {}}, {"p4": {"type": "panel", "size": [1,4]}},
              {"armor@wack_hud.armor_module": {}}, {"p5": {"type": "panel", "size": [1,4]}},
              {"keys@wack_hud.keystrokes_module": {}}
            ]
          },
          "hud_master_layer": {
            "type": "panel", "size": ["100%","100%"], "layer": 5,
            "controls": [
              {"crosshair@wack_hud.custom_crosshair_overlay": {}},
              {"custom_layout_canvas": {
                "type": "panel", "size": ["100%","100%"],
                "bindings": [{"binding_type": "view", "source_control_name": "pos_custom_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
                "controls": [
                  {"fps_free@wack_hud.fps_module": {"anchor_from": "top_left", "anchor_to": "top_left", "offset": "__D__wack_fps_offset"}},
                  {"cps_free@wack_hud.cps_module": {"anchor_from": "top_left", "anchor_to": "top_left", "offset": "__D__wack_cps_offset"}},
                  {"coords_free@wack_hud.coords_module": {"anchor_from": "top_left", "anchor_to": "top_left", "offset": "__D__wack_coords_offset"}},
                  {"sprint_free@wack_hud.autosprint_badge": {"anchor_from": "bottom_left", "anchor_to": "bottom_left", "offset": "__D__wack_sprint_offset"}},
                  {"armor_free@wack_hud.armor_module": {"anchor_from": "bottom_left", "anchor_to": "bottom_left", "offset": "__D__wack_armor_offset"}},
                  {"keys_free@wack_hud.keystrokes_module": {"anchor_from": "bottom_right", "anchor_to": "bottom_right", "offset": "__D__wack_keystrokes_offset"}}
                ]
              }},
              {"dock_tl@wack_hud.hud_stack_modules": {"anchor_from": "top_left", "anchor_to": "top_left", "offset": [8,8], "bindings": [{"binding_type": "view", "source_control_name": "pos_tl_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"dock_tr@wack_hud.hud_stack_modules": {"anchor_from": "top_right", "anchor_to": "top_right", "offset": [-8,34], "bindings": [{"binding_type": "view", "source_control_name": "pos_tr_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"dock_bl@wack_hud.hud_stack_modules": {"anchor_from": "bottom_left", "anchor_to": "bottom_left", "offset": [8,-8], "bindings": [{"binding_type": "view", "source_control_name": "pos_bl_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}},
              {"dock_br@wack_hud.hud_stack_modules": {"anchor_from": "bottom_right", "anchor_to": "bottom_right", "offset": [-8,-8], "bindings": [{"binding_type": "view", "source_control_name": "pos_br_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}]}}
            ]
          }
        }
    """.trimIndent().replace("__D__", "$")

    val wackModMenuJson: String = """
        {
          "namespace": "wack_menu",
          "floating_btn_visual": {
            "type": "panel", "size": [24,24], "__D__btn_active": false,
            "controls": [
              {"bg": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 4, "color": "__D__wack_bg_color", "alpha": 0.78, "size": ["100%","100%"]}},
              {"glow": {"type": "image", "texture": "textures/ui/White", "visible": "__D__btn_active", "color": "__D__wack_accent_color", "alpha": 0.28, "size": ["100%","100%"]}},
              {"icon_w": {"type": "label", "text": "W", "color": "__D__wack_accent_color", "font_scale_factor": 1.05, "anchor_from": "center", "anchor_to": "center"}}
            ]
          },
          "floating_menu_toggle@common.toggle": {
            "size": [24,24], "anchor_from": "top_right", "anchor_to": "top_right", "offset": "__D__wack_menu_btn_offset", "layer": 120,
            "__D__toggle_name": "wack_menu_toggle", "__D__toggle_view_binding_name": "wack_menu_open_state", "__D__toggle_default_state": false, "__D__toggle_binding_type": "global",
            "__D__checked_control": "wack_menu.btn_on", "__D__unchecked_control": "wack_menu.btn_off",
            "__D__checked_hover_control": "wack_menu.btn_on", "__D__unchecked_hover_control": "wack_menu.btn_off",
            "__D__checked_locked_control": "wack_menu.btn_off", "__D__unchecked_locked_control": "wack_menu.btn_off",
            "__D__checked_locked_hover_control": "wack_menu.btn_off", "__D__unchecked_locked_hover_control": "wack_menu.btn_off"
          },
          "btn_on@wack_menu.floating_btn_visual": {"__D__btn_active": true},
          "btn_off@wack_menu.floating_btn_visual": {"__D__btn_active": false},
          "tab_hud_content": {
            "type": "stack_panel", "orientation": "vertical", "size": ["100%","100%c"],
            "bindings": [{"binding_type": "view", "source_control_name": "tab_hud_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [
              {"sw_fps@wack_theme.module_switch": {"__D__module_title": "FPS Counter", "__D__module_desc": "Exibe FPS em tempo real", "__D__toggle_name": "wack_fps_toggle", "__D__toggle_view_binding_name": "wack_fps_toggle_state", "__D__toggle_default_state": "__D__wack_fps_default"}},
              {"s1": {"type": "panel", "size": [1,4]}},
              {"sw_cps@wack_theme.module_switch": {"__D__module_title": "CPS Counter", "__D__module_desc": "Cliques por segundo no PvP", "__D__toggle_name": "wack_cps_toggle", "__D__toggle_view_binding_name": "wack_cps_toggle_state", "__D__toggle_default_state": "__D__wack_cps_default"}},
              {"s2": {"type": "panel", "size": [1,4]}},
              {"sw_keys@wack_theme.module_switch": {"__D__module_title": "Keystrokes", "__D__module_desc": "Teclas WASD e ATK/USE", "__D__toggle_name": "wack_keystrokes_toggle", "__D__toggle_view_binding_name": "wack_keystrokes_toggle_state", "__D__toggle_default_state": "__D__wack_keystrokes_default"}},
              {"s3": {"type": "panel", "size": [1,4]}},
              {"sw_coords@wack_theme.module_switch": {"__D__module_title": "Coordenadas Clean", "__D__module_desc": "Card minimalista XYZ", "__D__toggle_name": "wack_coords_toggle", "__D__toggle_view_binding_name": "wack_coords_toggle_state", "__D__toggle_default_state": "__D__wack_coords_default"}},
              {"s4": {"type": "panel", "size": [1,4]}},
              {"sw_armor@wack_theme.module_switch": {"__D__module_title": "Armor & Paperdoll", "__D__module_desc": "Status da armadura equipada", "__D__toggle_name": "wack_armor_toggle", "__D__toggle_view_binding_name": "wack_armor_toggle_state", "__D__toggle_default_state": "__D__wack_armor_default"}}
            ]
          },
          "tab_pvp_content": {
            "type": "stack_panel", "orientation": "vertical", "size": ["100%","100%c"],
            "bindings": [{"binding_type": "view", "source_control_name": "tab_pvp_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [
              {"sw_sprint@wack_theme.module_switch": {"__D__module_title": "Auto Sprint (PvP)", "__D__module_desc": "Badge [SPRINT PVP] no HUD", "__D__toggle_name": "wack_autosprint_toggle", "__D__toggle_view_binding_name": "wack_autosprint_toggle_state", "__D__toggle_default_state": "__D__wack_autosprint_default"}},
              {"s0": {"type": "panel", "size": [1,4]}},
              {"sw_inv@wack_theme.module_switch": {"__D__module_title": "Inventario Util", "__D__module_desc": "Visual dark PvP no inventario", "__D__toggle_name": "wack_inv_util_toggle", "__D__toggle_view_binding_name": "wack_inv_util_toggle_state", "__D__toggle_default_state": "__D__wack_inv_util_default"}},
              {"s1": {"type": "panel", "size": [1,4]}},
              {"sw_cross@wack_theme.module_switch": {"__D__module_title": "Mira Customizada", "__D__module_desc": "Crosshair minimalista", "__D__toggle_name": "wack_crosshair_toggle", "__D__toggle_view_binding_name": "wack_crosshair_toggle_state", "__D__toggle_default_state": "__D__wack_crosshair_default"}},
              {"s2": {"type": "panel", "size": [1,4]}},
              {"sw_score@wack_theme.module_switch": {"__D__module_title": "Scoreboard Minimalista", "__D__module_desc": "Limpa numeros laterais", "__D__toggle_name": "wack_scoreboard_toggle", "__D__toggle_view_binding_name": "wack_scoreboard_toggle_state", "__D__toggle_default_state": "__D__wack_clean_scoreboard_default"}}
            ]
          },
          "tab_opt_content": {
            "type": "stack_panel", "orientation": "vertical", "size": ["100%","100%c"],
            "bindings": [{"binding_type": "view", "source_control_name": "tab_opt_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [
              {"sw_vig@wack_theme.module_switch": {"__D__module_title": "Remover Vinheta", "__D__module_desc": "Remove borda escura", "__D__toggle_name": "wack_vignette_toggle", "__D__toggle_view_binding_name": "wack_vignette_toggle_state", "__D__toggle_default_state": "__D__wack_hide_vignette_default"}},
              {"s1": {"type": "panel", "size": [1,4]}},
              {"sw_fx@wack_theme.module_switch": {"__D__module_title": "Ocultar Icones de Pocao", "__D__module_desc": "Limpa lateral direita", "__D__toggle_name": "wack_effects_toggle", "__D__toggle_view_binding_name": "wack_effects_toggle_state", "__D__toggle_default_state": "__D__wack_hide_effects_default"}},
              {"s2": {"type": "panel", "size": [1,4]}},
              {"info": {"type": "label", "text": "No Fog, Clear Water & Particulas FPS Boost ativos.", "color": "__D__wack_accent_color", "font_scale_factor": 0.74, "size": ["100%","default"]}}
            ]
          },
          "tab_settings_content": {
            "type": "stack_panel", "orientation": "vertical", "size": ["100%","100%c"],
            "bindings": [{"binding_type": "view", "source_control_name": "tab_settings_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [
              {"lp": {"type": "label", "text": "POSICAO DO HUD", "color": "__D__wack_text_muted", "font_scale_factor": 0.72}},
              {"pos_row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%",24], "controls": [
                {"pc@wack_theme.radio_chip": {"__D__chip_text": "App", "__D__toggle_name": "hud_pos_group", "__D__toggle_view_binding_name": "pos_custom_state", "__D__toggle_group_forced_index": 0, "__D__toggle_default_state": "__D__wack_pos_custom_default"}}, {"g1": {"type": "panel", "size": [3,1]}},
                {"p1@wack_theme.radio_chip": {"__D__chip_text": "Sup.E", "__D__toggle_name": "hud_pos_group", "__D__toggle_view_binding_name": "pos_tl_state", "__D__toggle_group_forced_index": 1, "__D__toggle_default_state": "__D__wack_pos_tl_default"}}, {"g2": {"type": "panel", "size": [3,1]}},
                {"p2@wack_theme.radio_chip": {"__D__chip_text": "Sup.D", "__D__toggle_name": "hud_pos_group", "__D__toggle_view_binding_name": "pos_tr_state", "__D__toggle_group_forced_index": 2, "__D__toggle_default_state": "__D__wack_pos_tr_default"}}, {"g3": {"type": "panel", "size": [3,1]}},
                {"p3@wack_theme.radio_chip": {"__D__chip_text": "Inf.E", "__D__toggle_name": "hud_pos_group", "__D__toggle_view_binding_name": "pos_bl_state", "__D__toggle_group_forced_index": 3, "__D__toggle_default_state": "__D__wack_pos_bl_default"}}, {"g4": {"type": "panel", "size": [3,1]}},
                {"p4@wack_theme.radio_chip": {"__D__chip_text": "Inf.D", "__D__toggle_name": "hud_pos_group", "__D__toggle_view_binding_name": "pos_br_state", "__D__toggle_group_forced_index": 4, "__D__toggle_default_state": "__D__wack_pos_br_default"}}
              ]}},
              {"s1": {"type": "panel", "size": [1,6]}},
              {"ls": {"type": "label", "text": "TAMANHO DA FONTE", "color": "__D__wack_text_muted", "font_scale_factor": 0.72}},
              {"scale_row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%",24], "controls": [
                {"ss@wack_theme.radio_chip": {"__D__chip_text": "Pequeno", "__D__toggle_name": "hud_scale_group", "__D__toggle_view_binding_name": "scale_small_state", "__D__toggle_group_forced_index": 0, "__D__toggle_default_state": "__D__wack_scale_small_default"}}, {"g1": {"type": "panel", "size": [4,1]}},
                {"sn@wack_theme.radio_chip": {"__D__chip_text": "Normal", "__D__toggle_name": "hud_scale_group", "__D__toggle_view_binding_name": "scale_normal_state", "__D__toggle_group_forced_index": 1, "__D__toggle_default_state": "__D__wack_scale_normal_default"}}, {"g2": {"type": "panel", "size": [4,1]}},
                {"sl@wack_theme.radio_chip": {"__D__chip_text": "Grande", "__D__toggle_name": "hud_scale_group", "__D__toggle_view_binding_name": "scale_large_state", "__D__toggle_group_forced_index": 2, "__D__toggle_default_state": "__D__wack_scale_large_default"}}
              ]}},
              {"s2": {"type": "panel", "size": [1,6]}},
              {"lo": {"type": "label", "text": "OPACIDADE DO FUNDO", "color": "__D__wack_text_muted", "font_scale_factor": 0.72}},
              {"op_row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%",24], "controls": [
                {"ol@wack_theme.radio_chip": {"__D__chip_text": "55%", "__D__toggle_name": "hud_opacity_group", "__D__toggle_view_binding_name": "opacity_low_state", "__D__toggle_group_forced_index": 0, "__D__toggle_default_state": "__D__wack_opacity_low_default"}}, {"g1": {"type": "panel", "size": [4,1]}},
                {"om@wack_theme.radio_chip": {"__D__chip_text": "80%", "__D__toggle_name": "hud_opacity_group", "__D__toggle_view_binding_name": "opacity_med_state", "__D__toggle_group_forced_index": 1, "__D__toggle_default_state": "__D__wack_opacity_med_default"}}, {"g2": {"type": "panel", "size": [4,1]}},
                {"oh@wack_theme.radio_chip": {"__D__chip_text": "95%", "__D__toggle_name": "hud_opacity_group", "__D__toggle_view_binding_name": "opacity_high_state", "__D__toggle_group_forced_index": 2, "__D__toggle_default_state": "__D__wack_opacity_high_default"}}
              ]}},
              {"s3": {"type": "panel", "size": [1,6]}},
              {"lt": {"type": "label", "text": "ESQUEMA DE CORES", "color": "__D__wack_text_muted", "font_scale_factor": 0.72}},
              {"th_row": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%",24], "controls": [
                {"tc@wack_theme.radio_chip": {"__D__chip_text": "Ciano", "__D__toggle_name": "hud_theme_group", "__D__toggle_view_binding_name": "theme_cyan_state", "__D__toggle_group_forced_index": 0, "__D__toggle_default_state": "__D__wack_theme_cyan_default"}}, {"g1": {"type": "panel", "size": [3,1]}},
                {"tp@wack_theme.radio_chip": {"__D__chip_text": "Roxo", "__D__toggle_name": "hud_theme_group", "__D__toggle_view_binding_name": "theme_purple_state", "__D__toggle_group_forced_index": 1, "__D__toggle_default_state": "__D__wack_theme_purple_default"}}, {"g2": {"type": "panel", "size": [3,1]}},
                {"tw@wack_theme.radio_chip": {"__D__chip_text": "Clean", "__D__toggle_name": "hud_theme_group", "__D__toggle_view_binding_name": "theme_white_state", "__D__toggle_group_forced_index": 2, "__D__toggle_default_state": "__D__wack_theme_white_default"}}, {"g3": {"type": "panel", "size": [3,1]}},
                {"tr@wack_theme.radio_chip": {"__D__chip_text": "RGB", "__D__toggle_name": "hud_theme_group", "__D__toggle_view_binding_name": "theme_chroma_state", "__D__toggle_group_forced_index": 3, "__D__toggle_default_state": "__D__wack_theme_chroma_default"}}
              ]}}
            ]
          },
          "mod_menu_window": {
            "type": "input_panel", "consume_event": true, "size": ["100%","100%"], "layer": 110,
            "bindings": [{"binding_type": "view", "source_control_name": "wack_menu_open_state", "source_property_name": "#toggle_state", "target_property_name": "#visible"}],
            "controls": [
              {"dim": {"type": "image", "texture": "textures/ui/White", "color": [0.0,0.0,0.0], "alpha": 0.45, "size": ["100%","100%"]}},
              {"frame": {"type": "panel", "size": [310,238], "anchor_from": "center", "anchor_to": "center", "controls": [
                {"bg": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 6, "color": "__D__wack_bg_color", "alpha": "__D__wack_menu_alpha", "size": ["100%","100%"]}},
                {"top_bar@wack_theme.dynamic_accent_bar": {"__D__bar_size": ["100% - 12px", 2], "anchor_from": "top_middle", "anchor_to": "top_middle", "offset": [0,2]}},
                {"inner": {"type": "stack_panel", "orientation": "vertical", "size": ["100% - 16px","100% - 14px"], "anchor_from": "center", "anchor_to": "center", "controls": [
                  {"hdr": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%",20], "controls": [
                    {"brand": {"type": "label", "text": "WACKCLIENT", "color": "__D__wack_accent_color", "font_scale_factor": 0.95}},
                    {"sp": {"type": "panel", "size": ["fill",1]}},
                    {"ver": {"type": "label", "text": "__D__wack_version", "color": "__D__wack_text_muted", "font_scale_factor": 0.8}}
                  ]}},
                  {"tabs": {"type": "stack_panel", "orientation": "horizontal", "size": ["100%",24], "controls": [
                    {"th@wack_theme.radio_chip": {"__D__chip_text": "HUD", "__D__toggle_name": "wack_tab_group", "__D__toggle_view_binding_name": "tab_hud_state", "__D__toggle_group_forced_index": 0, "__D__toggle_default_state": true}}, {"g1": {"type": "panel", "size": [4,1]}},
                    {"tp@wack_theme.radio_chip": {"__D__chip_text": "PvP", "__D__toggle_name": "wack_tab_group", "__D__toggle_view_binding_name": "tab_pvp_state", "__D__toggle_group_forced_index": 1, "__D__toggle_default_state": false}}, {"g2": {"type": "panel", "size": [4,1]}},
                    {"to@wack_theme.radio_chip": {"__D__chip_text": "Otimizacao", "__D__toggle_name": "wack_tab_group", "__D__toggle_view_binding_name": "tab_opt_state", "__D__toggle_group_forced_index": 2, "__D__toggle_default_state": false}}, {"g3": {"type": "panel", "size": [4,1]}},
                    {"tc@wack_theme.radio_chip": {"__D__chip_text": "Menu", "__D__toggle_name": "wack_tab_group", "__D__toggle_view_binding_name": "tab_settings_state", "__D__toggle_group_forced_index": 3, "__D__toggle_default_state": false}}
                  ]}},
                  {"gap": {"type": "panel", "size": [1,6]}},
                  {"scroll@common.scrolling_panel": {"size": ["100%","fill"], "__D__show_background": false, "__D__scrolling_content": "wack_menu.tabs_container"}}
                ]}}
              ]}}
            ]
          },
          "tabs_container": {
            "type": "panel", "size": ["100%","100%c"],
            "controls": [
              {"t1@wack_menu.tab_hud_content": {}},
              {"t2@wack_menu.tab_pvp_content": {}},
              {"t3@wack_menu.tab_opt_content": {}},
              {"t4@wack_menu.tab_settings_content": {}}
            ]
          },
          "mod_menu_root": {
            "type": "panel", "size": ["100%","100%"],
            "controls": [
              {"btn@wack_menu.floating_menu_toggle": {}},
              {"win@wack_menu.mod_menu_window": {}}
            ]
          }
        }
    """.trimIndent().replace("__D__", "$")

    val hudScreenJson: String = """
        {
          "namespace": "hud",
          "vignette_rend": {
            "bindings": [
              {"binding_type": "view", "source_control_name": "wack_vignette_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#wack_hide_vig"},
              {"binding_type": "view", "source_property_name": "(not #wack_hide_vig)", "target_property_name": "#visible"}
            ]
          },
          "mob_effects_renderer": {
            "bindings": [
              {"binding_type": "view", "source_control_name": "wack_effects_toggle_state", "source_property_name": "#toggle_state", "target_property_name": "#wack_hide_fx"},
              {"binding_type": "view", "source_property_name": "(not #wack_hide_fx)", "target_property_name": "#visible"}
            ]
          },
          "root_panel": {
            "modifications": [{
              "array_name": "controls",
              "operation": "insert_front",
              "value": [
                {"wack_hud_layer@wack_hud.hud_master_layer": {}},
                {"wack_mod_menu_layer@wack_menu.mod_menu_root": {}}
              ]
            }]
          }
        }
    """.trimIndent()

    val inventoryScreenJson: String = """
        {
          "namespace": "crafting",
          "inventory_screen_content": {
            "modifications": [{
              "array_name": "controls",
              "operation": "insert_front",
              "value": [{
                "wack_inv_badge": {
                  "type": "panel", "size": [155,18], "anchor_from": "top_middle", "anchor_to": "top_middle", "offset": [0,4],
                  "visible": "__D__wack_inv_util_default",
                  "controls": [
                    {"bg": {"type": "image", "texture": "textures/wack/panel_bg", "nineslice_size": 4, "color": "__D__wack_bg_color", "alpha": 0.85, "size": ["100%","100%"]}},
                    {"lbl": {"type": "label", "text": "WACKCLIENT • INVENTARIO UTIL", "color": "__D__wack_accent_color", "font_scale_factor": 0.72, "anchor_from": "center", "anchor_to": "center"}}
                  ]
                }
              }]
            }]
          }
        }
    """.trimIndent().replace("__D__", "$")
}

class WackPackExporter(private val context: Context) {

    suspend fun exportAndImport(config: ClientConfig): ExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val buildDir = File(context.cacheDir, "wackpack_build").apply {
                deleteRecursively()
                mkdirs()
            }

            fun writeFile(relPath: String, content: String) {
                File(buildDir, relPath).apply {
                    parentFile?.mkdirs()
                    writeText(content)
                }
            }

            // 1. JSONs principais do WackClient
            writeFile("manifest.json", WackPackTemplates.buildManifest(config))
            writeFile("ui/_ui_defs.json", WackPackTemplates.uiDefsJson)
            writeFile("ui/_global_variables.json", WackPackTemplates.buildGlobalVariables(config))
            writeFile("ui/wack_theme.json", WackPackTemplates.wackThemeJson)
            writeFile("ui/wack_hud_modules.json", WackPackTemplates.wackHudModulesJson)
            writeFile("ui/wack_mod_menu.json", WackPackTemplates.wackModMenuJson)
            writeFile("ui/hud_screen.json", WackPackTemplates.hudScreenJson)
            writeFile("ui/inventory_screen.json", WackPackTemplates.inventoryScreenJson)

            // 2. Engine PvP, ViewModel, FPS/CPS Molang
            writeFile("entity/player.entity.json", WackPackTemplates.playerEntityJson)
            writeFile("animations/wack_viewmodel.animation.json", WackPackTemplates.buildViewModelAnimation(config))
            writeFile("render_controllers/wack_hud.render_controllers.json", WackPackTemplates.wackRenderControllerJson)
            writeFile("models/entity/wack_hud_digits.geo.json", WackPackTemplates.wackDigitsGeoJson)
            writeFile("textures/flipbook_textures.json", WackPackTemplates.flipbookTexturesJson)

            // 3. Fogs (No Fog & Clear Water)
            val airS = if (config.noFogEnabled) 512.0 else 64.0
            val airE = if (config.noFogEnabled) 1024.0 else 192.0
            val watS = if (config.clearWaterEnabled) 96.0 else 8.0
            val watE = if (config.clearWaterEnabled) 256.0 else 48.0
            writeFile("fogs/default_fog_settings.json", WackPackTemplates.buildFog("minecraft:fog_default", airS, airE, watS, watE))
            writeFile("fogs/water_fog_settings.json", WackPackTemplates.buildFog("minecraft:fog_water", airS, airE, watS * 1.3, watE))
            writeFile("fogs/nether_fog_settings.json", WackPackTemplates.buildFog("minecraft:fog_hell", airS, airE, watS, watE))
            writeFile("fogs/end_fog_settings.json", WackPackTemplates.buildFog("minecraft:fog_the_end", airS, airE, watS, watE))

            // 4. FPS Boost (Partículas)
            if (config.fpsBoostLevel >= 1) {
                writeFile("particles/rain_splash.json", WackPackTemplates.buildParticle("minecraft:rain_splash_particle", 0))
                writeFile("particles/smoke_puff.json", WackPackTemplates.buildParticle("minecraft:smoke_puff_particle", 0))
            }
            if (config.fpsBoostLevel >= 2) {
                writeFile("particles/explosion_smoke.json", WackPackTemplates.buildParticle("minecraft:explosion_particle", 1))
            }

            // 5. Texturas PNG geradas automaticamente
            WackTextureGenerator.generatePackIcon(File(buildDir, "pack_icon.png"))
            WackTextureGenerator.generatePanelBg(File(buildDir, "textures/wack/panel_bg.png"))
            WackTextureGenerator.generateMinimalCrosshair(File(buildDir, "textures/wack/crosshair_custom.png"))
            for (d in 0..9) {
                WackTextureGenerator.generateDigitTexture(File(buildDir, "textures/wack/digits/d$d.png"), d)
            }
            val fireH = if (config.lowFireEnabled) config.lowFireHeight else 0.90f
            WackTextureGenerator.generateLowFireTexture(File(buildDir, "textures/blocks/fire_0.png"), fireH, 0)
            WackTextureGenerator.generateLowFireTexture(File(buildDir, "textures/blocks/fire_1.png"), fireH, 1)

            // 6. Empacota .mcpack e abre no Minecraft
            val safeName = config.profileName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
            val mcpackFile = File(exportDir, "WackClient_$safeName.mcpack")
            zipDirectory(buildDir, mcpackFile)

            ExportResult.Success(mcpackFile, openMcpackInMinecraft(mcpackFile))
        }.getOrElse {
            ExportResult.Error(it.localizedMessage ?: "Falha ao exportar .mcpack")
        }
    }

    private fun openMcpackInMinecraft(mcpackFile: File): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", mcpackFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.mojang.minecraftpe")
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                val fallback = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/octet-stream")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun zipDirectory(sourceDir: File, outputFile: File) {
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
            val basePath = sourceDir.absolutePath
            sourceDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val entryName = file.absolutePath
                    .removePrefix(basePath)
                    .trimStart(File.separatorChar)
                    .replace(File.separatorChar, '/')
                zos.putNextEntry(ZipEntry(entryName))
                FileInputStream(file).use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }
}