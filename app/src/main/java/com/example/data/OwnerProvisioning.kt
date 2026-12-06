package com.example.data

import com.example.BuildConfig
import com.example.model.AdminSecurityConfig

fun interface OwnerProvisioningProvider {
  fun provisionedSecurity(): AdminSecurityConfig
}

object BuildConfigOwnerProvisioningProvider : OwnerProvisioningProvider {
  override fun provisionedSecurity(): AdminSecurityConfig {
    val hash = BuildConfig.PROVISIONED_OWNER_PIN_HASH.trim()
    val salt = BuildConfig.PROVISIONED_OWNER_PIN_SALT.trim()
    val hint = BuildConfig.PROVISIONED_OWNER_PIN_HINT.trim()
    return if (hash.isNotEmpty() && salt.isNotEmpty()) {
      AdminSecurityConfig(
        pinHash = hash,
        pinSalt = salt,
        recoveryHint = hint,
      )
    } else {
      AdminSecurityConfig()
    }
  }
}

fun AdminSecurityConfig.hasProvisionedCredential(): Boolean =
  pinHash.isNotBlank() && pinSalt.isNotBlank()
