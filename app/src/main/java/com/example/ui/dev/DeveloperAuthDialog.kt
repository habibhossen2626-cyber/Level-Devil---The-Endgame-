package com.example.ui.dev

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.viewmodel.AuthResult

@Composable
fun DeveloperAuthDialog(
  isOwnerProvisioned: Boolean,
  recoveryHint: String,
  onVerifyPin: (pin: String) -> AuthResult,
  onDismiss: () -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  BackHandler(onBack = onDismiss)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xCC0E0E11))
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            awaitPointerEvent()
          }
        }
      }
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier
        .widthIn(max = 440.dp)
        .fillMaxWidth()
        .heightIn(max = 360.dp)
        .border(2.dp, TrapAmber, RoundedCornerShape(18.dp)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (isOwnerProvisioned) Icons.Default.Lock else Icons.Default.Security,
            contentDescription = null,
            tint = if (isOwnerProvisioned) TrapAmber else TrapCrimson,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = if (isOwnerProvisioned) "Owner Authentication" else "Developer Mode Locked",
            style = MaterialTheme.typography.headlineSmall,
            color = if (isOwnerProvisioned) TrapAmber else TrapCrimson,
          )
        }

        if (!isOwnerProvisioned) {
          Text(
            text = "Owner provisioning is not configured for this build. Unauthenticated PIN claiming is disabled so players cannot claim administrative access.",
            style = MaterialTheme.typography.bodyMedium,
            color = TrapCream,
            modifier = Modifier.testTag("dev_unprovisioned_notice"),
          )
          Text(
            text = "To enable Developer Mode, configure TRAPCRAFT_OWNER_PIN (or TRAPCRAFT_OWNER_PIN_HASH + TRAPCRAFT_OWNER_PIN_SALT) in build secrets before building.",
            style = MaterialTheme.typography.labelSmall,
            color = TrapAmber,
          )
        } else {
          Text(
            text = "Enter the provisioned Owner PIN to unlock Level, Asset, UI, Physics, and Shop Editors.",
            style = MaterialTheme.typography.bodyMedium,
            color = TrapCream,
          )

          OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
            label = { Text("Owner PIN (4–8 digits)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dev_pin_input"),
          )

          if (recoveryHint.isNotBlank()) {
            Text("Hint: $recoveryHint", style = MaterialTheme.typography.labelSmall, color = TrapAmber)
          }
        }

        errorMsg?.let { err ->
          Text(err, style = MaterialTheme.typography.bodyMedium, color = TrapCrimson)
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.height(48.dp).testTag("dev_auth_cancel"),
          ) {
            Text(if (isOwnerProvisioned) "CANCEL" else "CLOSE", color = TrapCream)
          }
          if (isOwnerProvisioned) {
            Spacer(Modifier.width(10.dp))
            Button(
              onClick = {
                when (val res = onVerifyPin(pin)) {
                  AuthResult.Success -> {}
                  AuthResult.NotProvisioned -> errorMsg = "Owner provisioning missing for this build."
                  is AuthResult.Failed -> errorMsg = "Incorrect PIN. ${res.remainingAttempts} attempts left."
                  is AuthResult.LockedOut -> errorMsg = "Locked out for ${res.secondsRemaining}s."
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
              modifier = Modifier.height(48.dp).testTag("dev_auth_submit"),
            ) {
              Text("UNLOCK", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}
