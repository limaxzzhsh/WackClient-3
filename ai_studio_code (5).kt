package com.wackclient.app

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class WackViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProfileRepository(application)
    private val exporter = WackPackExporter(application)

    private val _profiles = MutableStateFlow<List<ClientConfig>>(emptyList())
    val profiles: StateFlow<List<ClientConfig>> = _profiles.asStateFlow()

    private val _activeConfig = MutableStateFlow(WackDefaultPresets.all().first())
    val activeConfig: StateFlow<ClientConfig> = _activeConfig.asStateFlow()

    private val _isMinecraftInstalled = MutableStateFlow(false)
    val isMinecraftInstalled: StateFlow<Boolean> = _isMinecraftInstalled.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage = _uiMessage.asSharedFlow()

    init {
        loadProfilesFromDisk()
        refreshMinecraftStatus()
    }

    private fun loadProfilesFromDisk() {
        val envelope = repository.loadAll()
        _profiles.value = envelope.profiles
        val current = envelope.profiles.find { it.id == envelope.activeProfileId }
            ?: envelope.profiles.first()
        _activeConfig.value = current
    }

    fun refreshMinecraftStatus() {
        val pm = getApplication<Application>().packageManager
        val installed = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo("com.mojang.minecraftpe", PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo("com.mojang.minecraftpe", 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
        _isMinecraftInstalled.value = installed
    }

    fun updateActiveConfig(transform: (ClientConfig) -> ClientConfig) {
        val updated = transform(_activeConfig.value)
        _activeConfig.value = updated
        _profiles.update { list ->
            list.map { if (it.id == updated.id) updated else it }
        }
        persistCurrentState()
    }

    fun dragHudModule(module: HudModuleType, deltaXNorm: Float, deltaYNorm: Float) {
        updateActiveConfig { cfg ->
            val current = cfg.positions[module] ?: HudPosition(0.1f, 0.1f)
            val newX = (current.xNorm + deltaXNorm).coerceIn(0.0f, 0.88f)
            val newY = (current.yNorm + deltaYNorm).coerceIn(0.0f, 0.86f)
            cfg.copy(
                positionMode = HudPositionMode.CUSTOM,
                positions = cfg.positions + (module to HudPosition(newX, newY))
            )
        }
    }

    fun resetHudPositions() {
        updateActiveConfig { cfg ->
            cfg.copy(
                positionMode = HudPositionMode.CUSTOM,
                positions = ClientConfig.defaultPositions()
            )
        }
        emitMessage("Posicoes do HUD restauradas!")
    }

    fun selectProfile(profileId: String) {
        val target = _profiles.value.find { it.id == profileId } ?: return
        _activeConfig.value = target
        persistCurrentState()
        emitMessage("Perfil '${target.profileName}' carregado!")
    }

    fun createNewProfile(name: String) {
        val cleanName = name.trim().ifEmpty { "Novo Perfil" }
        val newProfile = _activeConfig.value.copy(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            profileName = cleanName
        )
        _profiles.update { it + newProfile }
        _activeConfig.value = newProfile
        persistCurrentState()
        emitMessage("Perfil '$cleanName' criado!")
    }

    fun renameProfile(profileId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        _profiles.update { list ->
            list.map { if (it.id == profileId) it.copy(profileName = cleanName) else it }
        }
        if (_activeConfig.value.id == profileId) {
            _activeConfig.value = _activeConfig.value.copy(profileName = cleanName)
        }
        persistCurrentState()
        emitMessage("Perfil renomeado para '$cleanName'")
    }

    fun deleteProfile(profileId: String) {
        if (_profiles.value.size <= 1) {
            emitMessage("Mantenha pelo menos 1 perfil salvo.")
            return
        }
        val remaining = _profiles.value.filterNot { it.id == profileId }
        _profiles.value = remaining
        if (_activeConfig.value.id == profileId) {
            _activeConfig.value = remaining.first()
        }
        persistCurrentState()
        emitMessage("Perfil removido.")
    }

    fun exportAndImportMcpack(config: ClientConfig = _activeConfig.value) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            when (val result = exporter.exportAndImport(config)) {
                is ExportResult.Success -> {
                    if (result.launchedMinecraft) {
                        emitMessage("Pacote gerado! Importando no Minecraft...")
                    } else {
                        emitMessage("Salvo em ${result.file.name} (Minecraft nao detectado)")
                    }
                }
                is ExportResult.Error -> {
                    emitMessage("Erro ao exportar: ${result.message}")
                }
            }
            _isExporting.value = false
        }
    }

    fun launchMinecraft() {
        val ctx = getApplication<Application>()
        val intent = ctx.packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        } else {
            emitMessage("Minecraft Bedrock (com.mojang.minecraftpe) nao encontrado!")
        }
    }

    private fun persistCurrentState() {
        repository.saveAll(
            ProfilesEnvelope(
                activeProfileId = _activeConfig.value.id,
                profiles = _profiles.value
            )
        )
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch { _uiMessage.emit(msg) }
    }
}