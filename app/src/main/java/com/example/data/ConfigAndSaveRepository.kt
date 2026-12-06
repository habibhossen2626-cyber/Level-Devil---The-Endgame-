package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.*
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ConfigAndSaveRepository(
  private val context: Context,
  private val provisioningProvider: OwnerProvisioningProvider = BuildConfigOwnerProvisioningProvider,
) {

  val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
    isLenient = true
  }

  private val devConfigFile = File(context.filesDir, "developer_config.json")
  private val playerSaveFile = File(context.filesDir, "player_save.json")
  private val backupsFile = File(context.filesDir, "config_backups.json")
  private val customAssetsDir = File(context.filesDir, "custom_assets").apply { mkdirs() }

  fun isOwnerProvisioned(): Boolean =
    provisioningProvider.provisionedSecurity().hasProvisionedCredential()

  fun provisionedSecurity(): AdminSecurityConfig =
    provisioningProvider.provisionedSecurity()

  suspend fun loadDeveloperConfig(): DeveloperConfig =
    withContext(Dispatchers.IO) {
      if (!devConfigFile.exists()) {
        val defaults = enforceOwnerSecurity(DefaultConfigs.createDefaultDeveloperConfig())
        saveDeveloperConfig(defaults)
        return@withContext defaults
      }
      return@withContext try {
        val parsed = json.decodeFromString<DeveloperConfig>(devConfigFile.readText())
        val normalized = enforceOwnerSecurity(ensureAll20LevelsAndPages(parsed))
        if (normalized.adminSecurity != parsed.adminSecurity) {
          saveDeveloperConfig(normalized)
        }
        normalized
      } catch (_: Exception) {
        val defaults = enforceOwnerSecurity(DefaultConfigs.createDefaultDeveloperConfig())
        saveDeveloperConfig(defaults)
        defaults
      }
    }

  fun enforceOwnerSecurity(cfg: DeveloperConfig): DeveloperConfig {
    val provisioned = provisioningProvider.provisionedSecurity()
    if (!provisioned.hasProvisionedCredential()) {
      // If build has no provisioned owner credential, never trust any on-disk admin hash.
      return cfg.copy(adminSecurity = AdminSecurityConfig())
    }
    val current = cfg.adminSecurity
    val effective =
      if (current.hasProvisionedCredential()) current
      else provisioned.copy(
        failedAttempts = current.failedAttempts,
        lockoutUntilEpochMs = current.lockoutUntilEpochMs,
      )
    return cfg.copy(adminSecurity = effective)
  }

  private fun ensureAll20LevelsAndPages(cfg: DeveloperConfig): DeveloperConfig {
    val defaultLevels = DefaultLevels.createAll20Levels()
    val levels =
      if (cfg.levels.size == 20) cfg.levels
      else {
        val byNum = cfg.levels.associateBy { it.number }
        defaultLevels.map { byNum[it.number] ?: it }
      }
    val defaultPages = DefaultConfigs.createDefaultUiConfig().pages
    val mergedPages = defaultPages + cfg.ui.pages
    val defaultAssets = DefaultConfigs.createDefaultAssets()
    val mergedAssets = defaultAssets + cfg.assets
    return cfg.copy(
      levels = levels,
      ui = cfg.ui.copy(pages = mergedPages),
      assets = mergedAssets,
    )
  }

  suspend fun saveDeveloperConfig(config: DeveloperConfig) =
    withContext(Dispatchers.IO) {
      val tmp = File(context.filesDir, "developer_config.tmp")
      tmp.writeText(json.encodeToString(DeveloperConfig.serializer(), config))
      tmp.renameTo(devConfigFile)
    }

  suspend fun loadPlayerSave(): PlayerSaveData =
    withContext(Dispatchers.IO) {
      if (!playerSaveFile.exists()) {
        val initial = PlayerSaveData()
        savePlayerSave(initial)
        return@withContext initial
      }
      return@withContext try {
        json.decodeFromString<PlayerSaveData>(playerSaveFile.readText())
      } catch (_: Exception) {
        PlayerSaveData()
      }
    }

  suspend fun savePlayerSave(saveData: PlayerSaveData) =
    withContext(Dispatchers.IO) {
      val tmp = File(context.filesDir, "player_save.tmp")
      tmp.writeText(json.encodeToString(PlayerSaveData.serializer(), saveData))
      tmp.renameTo(playerSaveFile)
    }

  suspend fun loadBackups(): List<ConfigBackupEntry> =
    withContext(Dispatchers.IO) {
      if (!backupsFile.exists()) return@withContext emptyList()
      return@withContext try {
        json.decodeFromString<List<ConfigBackupEntry>>(backupsFile.readText())
      } catch (_: Exception) {
        emptyList()
      }
    }

  suspend fun saveBackups(entries: List<ConfigBackupEntry>) =
    withContext(Dispatchers.IO) {
      backupsFile.writeText(json.encodeToString(entries))
    }

  suspend fun createBackup(label: String, config: DeveloperConfig): List<ConfigBackupEntry> {
    val current = loadBackups().toMutableList()
    current.add(
      0,
      ConfigBackupEntry(
        id = UUID.randomUUID().toString().take(8),
        label = label.ifBlank { "Backup ${current.size + 1}" },
        createdAtMs = System.currentTimeMillis(),
        developerConfig = config,
      ),
    )
    val trimmed = current.take(15)
    saveBackups(trimmed)
    return trimmed
  }

  suspend fun copyUriToInternalAsset(uri: Uri, slotKey: String): Pair<String, String>? =
    withContext(Dispatchers.IO) {
      return@withContext try {
        val originalName = queryDisplayName(uri) ?: "custom_${slotKey.lowercase()}"
        val ext = originalName.substringAfterLast('.', "bin").lowercase()
        val dest = File(customAssetsDir, "${slotKey.lowercase()}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
          dest.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        dest.absolutePath to originalName
      } catch (_: Exception) {
        null
      }
    }

  private fun queryDisplayName(uri: Uri): String? {
    return try {
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
      }
    } catch (_: Exception) {
      null
    }
  }

  fun exportDeveloperConfigJson(config: DeveloperConfig): String =
    json.encodeToString(DeveloperConfig.serializer(), config.copy(adminSecurity = AdminSecurityConfig()))

  fun exportFullBundleJson(config: DeveloperConfig, saveData: PlayerSaveData): String =
    json.encodeToString(
      FullExportBundle.serializer(),
      FullExportBundle(
        exportedAtMs = System.currentTimeMillis(),
        developerConfig = config.copy(adminSecurity = AdminSecurityConfig()),
        playerSaveData = saveData,
      ),
    )

  fun parseImportedJson(raw: String): Result<FullExportBundle> =
    runCatching {
      try {
        json.decodeFromString<FullExportBundle>(raw)
      } catch (_: Exception) {
        val devOnly = json.decodeFromString<DeveloperConfig>(raw)
        FullExportBundle(
          exportedAtMs = System.currentTimeMillis(),
          developerConfig = ensureAll20LevelsAndPages(devOnly),
          playerSaveData = null,
        )
      }
    }

  // --- Owner Authentication Utilities ---

  fun isValidPin(pin: String): Boolean =
    pin.length in 4..8 && pin.all(Char::isDigit)

  fun createSaltedSecurity(pin: String, hint: String): AdminSecurityConfig {
    val saltBytes = ByteArray(16)
    SecureRandom().nextBytes(saltBytes)
    val salt = saltBytes.joinToString("") { "%02x".format(it) }
    val hash = hashPin(pin, salt)
    return AdminSecurityConfig(
      pinHash = hash,
      pinSalt = salt,
      recoveryHint = hint.trim(),
      failedAttempts = 0,
      lockoutUntilEpochMs = 0L,
    )
  }

  fun verifyPin(pin: String, security: AdminSecurityConfig): Boolean {
    if (security.pinHash.isEmpty() || security.pinSalt.isEmpty()) return false
    val candidate = hashPin(pin, security.pinSalt)
    return MessageDigest.isEqual(candidate.toByteArray(), security.pinHash.toByteArray())
  }

  private fun hashPin(pin: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    var bytes = "$salt:$pin".toByteArray(Charsets.UTF_8)
    repeat(4096) {
      bytes = digest.digest(bytes)
    }
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
