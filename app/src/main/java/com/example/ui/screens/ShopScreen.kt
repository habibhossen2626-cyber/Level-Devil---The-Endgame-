package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.example.billing.BillingUiState
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun ShopScreen(
  shopConfig: ShopConfig,
  playerSave: PlayerSaveData,
  billingState: BillingUiState,
  productDetailsMap: Map<String, ProductDetails>,
  isServerVerificationConfigured: Boolean = false,
  onConnectBilling: () -> Unit,
  onBuyVirtualItem: (VirtualShopItem) -> Unit,
  onBuyRealMoneyProduct: (Activity, RealMoneyProductConfig) -> Unit,
  onRestorePurchases: () -> Unit,
  onClearBillingMessage: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val activity = context as? Activity

  var activeTab by remember { mutableIntStateOf(0) } // 0 = Coins, 1 = Real Money, 2 = History
  var selectedCategory by remember { mutableStateOf<ShopCategory?>(null) }

  LaunchedEffect(activeTab) {
    if (activeTab == 1) onConnectBilling()
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(TrapObsidian)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("shop_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TrapCream)
        }
        Text("SHOP", style = MaterialTheme.typography.headlineLarge, color = TrapAmber)
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(
          selected = activeTab == 0,
          onClick = { activeTab = 0 },
          label = { Text("Virtual Coins", style = MaterialTheme.typography.labelLarge) },
          modifier = Modifier.testTag("shop_tab_virtual"),
        )
        FilterChip(
          selected = activeTab == 1,
          onClick = { activeTab = 1 },
          label = { Text("Store (Play Billing)", style = MaterialTheme.typography.labelLarge) },
          modifier = Modifier.testTag("shop_tab_real"),
        )
        FilterChip(
          selected = activeTab == 2,
          onClick = { activeTab = 2 },
          label = { Text("History", style = MaterialTheme.typography.labelLarge) },
          modifier = Modifier.testTag("shop_tab_history"),
        )
        Surface(color = TrapCharcoal, shape = RoundedCornerShape(10.dp)) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TrapGold, modifier = Modifier.size(18.dp))
            Text("${playerSave.coinsBalance}", style = MaterialTheme.typography.labelLarge, color = TrapGold)
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    when (activeTab) {
      0 -> {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All") },
          )
          ShopCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
              label = { Text(cat.label) },
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        val items = remember(shopConfig.virtualItems, selectedCategory) {
          shopConfig.virtualItems
            .filter { it.available && (selectedCategory == null || it.category == selectedCategory) }
            .sortedByDescending { it.featured }
        }
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 230.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(items, key = { it.id }) { item ->
            val owned = item.id in playerSave.ownedShopItemIds
            val equipped = item.id == playerSave.equippedSkinId ||
              item.id == playerSave.equippedColorId ||
              item.id == playerSave.equippedThemeId ||
              item.id == playerSave.equippedTrailId ||
              item.id == playerSave.equippedDeathEffectId ||
              item.id == playerSave.equippedSpecialFxId

            Card(
              colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.border(
                width = if (item.featured || equipped) 2.dp else 1.dp,
                color = if (equipped) TrapAmber else if (item.featured) TrapTerracotta else TrapSlate,
                shape = RoundedCornerShape(14.dp),
              ),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(parseHexColor(item.previewHex))
                        .border(2.dp, parseHexColor(item.secondaryHex), RoundedCornerShape(8.dp)),
                    )
                    Column {
                      Text(item.name, style = MaterialTheme.typography.titleMedium, color = TrapCream)
                      Text(item.category.label, style = MaterialTheme.typography.labelSmall, color = TrapAmber)
                    }
                  }
                  if (item.featured) {
                    Surface(color = TrapAmber, shape = RoundedCornerShape(6.dp)) {
                      Text("FEATURED", style = MaterialTheme.typography.labelSmall, color = TrapObsidian, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                  }
                }
                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TrapCream.copy(alpha = 0.75f))
                Button(
                  onClick = { onBuyVirtualItem(item) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                      equipped -> TrapSage
                      owned -> TrapSlate
                      playerSave.coinsBalance >= item.priceCoins -> TrapAmber
                      else -> TrapSlate
                    },
                    contentColor = if (!owned && playerSave.coinsBalance >= item.priceCoins) TrapObsidian else TrapCream,
                  ),
                  modifier = Modifier.fillMaxWidth().height(44.dp).testTag("buy_virtual_${item.id}"),
                ) {
                  Text(
                    text = when {
                      equipped -> "EQUIPPED"
                      owned -> "EQUIP"
                      else -> "BUY · ${item.priceCoins} COINS"
                    },
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
            }
          }
        }
      }

      1 -> {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          // Billing Status Banner
          val statusMsg = when (billingState) {
            is BillingUiState.OfflineOrUnavailable -> billingState.message
            is BillingUiState.PurchasePending -> "Purchase pending confirmation for ${billingState.productId}..."
            is BillingUiState.PurchaseSuccess -> billingState.message
            is BillingUiState.PurchaseError -> billingState.message
            BillingUiState.Connecting -> "Connecting to Google Play Billing..."
            BillingUiState.Ready -> if (isServerVerificationConfigured) {
              "Google Play Billing connected. HTTPS server purchase verification active."
            } else {
              "Google Play Billing connected. Real-money purchases are blocked until an HTTPS verification server is configured."
            }
            BillingUiState.Idle -> "Checking Google Play connection..."
          }
          Surface(
            color = if (billingState is BillingUiState.PurchaseError || billingState is BillingUiState.OfflineOrUnavailable) TrapCrimsonDark else TrapCharcoal,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, TrapAmber, RoundedCornerShape(10.dp)),
          ) {
            Row(
              modifier = Modifier.padding(10.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(statusMsg, style = MaterialTheme.typography.bodyMedium, color = TrapCream, modifier = Modifier.weight(1f))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = onRestorePurchases,
                  modifier = Modifier.height(40.dp).testTag("restore_purchases_button"),
                ) {
                  Text("RESTORE", style = MaterialTheme.typography.labelSmall, color = TrapAmber)
                }
                if (billingState is BillingUiState.PurchaseError || billingState is BillingUiState.PurchaseSuccess) {
                  TextButton(onClick = onClearBillingMessage) { Text("OK", color = TrapCream) }
                }
              }
            }
          }

          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 250.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(shopConfig.realMoneyProducts, key = { it.productId }) { product ->
              val playDetails = productDetailsMap[product.productId]
              val priceLabel =
                playDetails?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
                  ?: product.fallbackPriceLabel
              val alreadyUnlocked =
                (!product.isConsumable && product.grantsPremiumUnlock && playerSave.premiumUnlocked) ||
                  (!product.isConsumable && product.grantsAdRemoval && !product.grantsPremiumUnlock && playerSave.adsRemoved) ||
                  (!product.isConsumable && product.grantsSkinIds.isNotEmpty() && product.grantsSkinIds.all { it in playerSave.ownedShopItemIds })

              Card(
                colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(2.dp, if (product.featured) TrapAmber else TrapSlate, RoundedCornerShape(14.dp)),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(playDetails?.name ?: product.title, style = MaterialTheme.typography.titleMedium, color = TrapAmber)
                    Text(priceLabel, style = MaterialTheme.typography.labelLarge, color = TrapGold)
                  }
                  Text(playDetails?.description ?: product.description, style = MaterialTheme.typography.bodyMedium, color = TrapCream.copy(alpha = 0.8f))
                  Button(
                    enabled = !alreadyUnlocked && activity != null,
                    onClick = { activity?.let { onBuyRealMoneyProduct(it, product) } },
                    colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("buy_iap_${product.productId}"),
                  ) {
                    Text(
                      text = if (alreadyUnlocked) "OWNED" else "BUY ($priceLabel)",
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                }
              }
            }
          }
        }
      }

      2 -> {
        if (playerSave.purchaseHistory.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = TrapSlate, modifier = Modifier.size(48.dp))
              Text("No Google Play transactions yet.", style = MaterialTheme.typography.bodyLarge, color = TrapCream.copy(alpha = 0.7f))
            }
          }
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(playerSave.purchaseHistory, key = { it.orderId + it.timestampMs }) { rec ->
              Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(rec.productId, style = MaterialTheme.typography.titleMedium, color = TrapCream)
                    Text("Order: ${rec.orderId} · Server Verified: ${rec.verifiedServerSide}", style = MaterialTheme.typography.labelSmall, color = TrapCream.copy(alpha = 0.65f))
                  }
                  Surface(
                    color = when (rec.status) {
                      PurchaseStatus.PURCHASED -> TrapSage
                      PurchaseStatus.PENDING -> TrapAmber
                      else -> TrapCrimson
                    },
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      rec.status.name,
                      style = MaterialTheme.typography.labelSmall,
                      color = TrapObsidian,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
