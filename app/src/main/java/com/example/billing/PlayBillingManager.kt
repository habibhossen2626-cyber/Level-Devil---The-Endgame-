package com.example.billing

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.model.PurchaseRecord
import com.example.model.PurchaseStatus
import com.example.model.RealMoneyProductConfig
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Collections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed interface BillingUiState {
  data object Idle : BillingUiState
  data object Connecting : BillingUiState
  data object Ready : BillingUiState
  data class OfflineOrUnavailable(val message: String) : BillingUiState
  data class PurchasePending(val productId: String) : BillingUiState
  data class PurchaseSuccess(val productId: String, val message: String) : BillingUiState
  data class PurchaseError(val message: String) : BillingUiState
}

class PlayBillingManager(
  private val context: Context,
  private val onEntitlementGranted: (productId: String, record: PurchaseRecord) -> Unit,
  private val onPurchaseStatusUpdated: (PurchaseRecord) -> Unit,
) : PurchasesUpdatedListener {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private val _billingState = MutableStateFlow<BillingUiState>(BillingUiState.Idle)
  val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

  private val _productDetailsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
  val productDetailsMap: StateFlow<Map<String, ProductDetails>> = _productDetailsMap.asStateFlow()

  private var verificationEndpoint: String = ""
  private var configuredProducts: List<RealMoneyProductConfig> = emptyList()
  private val inFlightTokens = Collections.synchronizedSet(mutableSetOf<String>())

  private val billingClient: BillingClient =
    BillingClient.newBuilder(context)
      .setListener(this)
      .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
      .enableAutoServiceReconnection()
      .build()

  fun configure(products: List<RealMoneyProductConfig>, backendVerifyUrl: String) {
    configuredProducts = products
    val candidate = backendVerifyUrl.trim()
    verificationEndpoint = if (isValidVerificationUrl(candidate)) candidate else ""
  }

  fun hasValidVerificationEndpoint(): Boolean = isValidVerificationUrl(verificationEndpoint)

  fun isNetworkAvailable(): Boolean {
    return try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
      false
    }
  }

  fun connectAndQuery() {
    if (!isNetworkAvailable()) {
      _billingState.value =
        BillingUiState.OfflineOrUnavailable("Internet connection required for Google Play purchases.")
      return
    }
    if (billingClient.isReady) {
      queryProducts()
      restorePurchases()
      return
    }
    _billingState.value = BillingUiState.Connecting
    billingClient.startConnection(
      object : BillingClientStateListener {
        override fun onBillingSetupFinished(result: BillingResult) {
          if (result.responseCode == BillingResponseCode.OK) {
            _billingState.value = BillingUiState.Ready
            queryProducts()
            restorePurchases()
          } else {
            _billingState.value =
              BillingUiState.OfflineOrUnavailable(
                "Google Play Billing unavailable (${result.debugMessage.ifBlank { "code ${result.responseCode}" }})."
              )
          }
        }

        override fun onBillingServiceDisconnected() {
          // Automatic service reconnection is enabled in BillingClient.Builder
        }
      }
    )
  }

  fun queryProducts() {
    if (!billingClient.isReady || configuredProducts.isEmpty()) return
    val productList =
      configuredProducts.map {
        QueryProductDetailsParams.Product.newBuilder()
          .setProductId(it.productId)
          .setProductType(ProductType.INAPP)
          .build()
      }
    val params = QueryProductDetailsParams.newBuilder().setProductList(productList).build()
    billingClient.queryProductDetailsAsync(params) { result, detailsResult ->
      if (result.responseCode == BillingResponseCode.OK) {
        val mapped = detailsResult.productDetailsList.associateBy { it.productId }
        _productDetailsMap.value = mapped
      }
    }
  }

  fun launchPurchase(activity: Activity, product: RealMoneyProductConfig) {
    if (!isValidVerificationUrl(verificationEndpoint)) {
      _billingState.value =
        BillingUiState.PurchaseError(
          "Purchase verification endpoint (HTTPS) is not configured. Checkout is disabled until a verification server is set."
        )
      return
    }
    if (!isNetworkAvailable()) {
      _billingState.value =
        BillingUiState.OfflineOrUnavailable("Real-money purchases require an active internet connection.")
      return
    }
    if (!billingClient.isReady) {
      _billingState.value =
        BillingUiState.PurchaseError("Google Play Billing service is not connected yet. Please try again.")
      connectAndQuery()
      return
    }
    val details = _productDetailsMap.value[product.productId]
    if (details == null) {
      _billingState.value =
        BillingUiState.PurchaseError(
          "Product '${product.productId}' is not yet configured in Google Play Console."
        )
      return
    }
    val offerToken = details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
    val productParamsBuilder =
      BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
    if (!offerToken.isNullOrBlank()) {
      productParamsBuilder.setOfferToken(offerToken)
    }
    val flowParams =
      BillingFlowParams.newBuilder()
        .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
        .build()

    val launchResult = billingClient.launchBillingFlow(activity, flowParams)
    if (launchResult.responseCode != BillingResponseCode.OK) {
      _billingState.value =
        BillingUiState.PurchaseError(
          "Could not start Play checkout: ${launchResult.debugMessage}"
        )
    }
  }

  fun restorePurchases() {
    if (!billingClient.isReady) {
      connectAndQuery()
      return
    }
    val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
    billingClient.queryPurchasesAsync(params) { result, purchases ->
      if (result.responseCode == BillingResponseCode.OK) {
        purchases.forEach { handlePurchase(it) }
      }
    }
  }

  override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
    when (billingResult.responseCode) {
      BillingResponseCode.OK -> {
        purchases?.forEach { handlePurchase(it) }
      }
      BillingResponseCode.USER_CANCELED -> {
        _billingState.value = BillingUiState.PurchaseError("Purchase canceled.")
      }
      else -> {
        _billingState.value =
          BillingUiState.PurchaseError(
            "Purchase failed (${billingResult.responseCode}): ${billingResult.debugMessage}"
          )
      }
    }
  }

  private fun handlePurchase(purchase: Purchase) {
    val productId = purchase.products.firstOrNull() ?: return
    val orderId = purchase.orderId ?: "GP-${purchase.purchaseToken.take(10)}"

    when (purchase.purchaseState) {
      Purchase.PurchaseState.PENDING -> {
        val pendingRecord =
          PurchaseRecord(
            orderId = orderId,
            productId = productId,
            purchaseToken = purchase.purchaseToken,
            status = PurchaseStatus.PENDING,
            verifiedServerSide = false,
            timestampMs = purchase.purchaseTime,
          )
        onPurchaseStatusUpdated(pendingRecord)
        _billingState.value = BillingUiState.PurchasePending(productId)
      }

      Purchase.PurchaseState.PURCHASED -> {
        val token = purchase.purchaseToken
        val config = configuredProducts.firstOrNull { it.productId == productId }
        if (config == null) {
          _billingState.value = BillingUiState.PurchaseError("Unknown product '$productId' rejected.")
          return
        }
        if (token.isBlank() || !inFlightTokens.add(token)) {
          return
        }
        scope.launch {
          try {
            val verified = verifyPurchaseWithBackend(productId, token, orderId)
            if (!verified) {
              _billingState.value =
                BillingUiState.PurchaseError(
                  if (verificationEndpoint.isBlank()) {
                    "Purchase verification endpoint (HTTPS) not configured; purchase not granted."
                  } else {
                    "Server verification failed for $productId."
                  }
                )
              return@launch
            }
            val isConsumable = config.isConsumable

            if (isConsumable) {
              val consumeParams =
                ConsumeParams.newBuilder().setPurchaseToken(token).build()
              billingClient.consumeAsync(consumeParams) { res, _ ->
                if (res.responseCode == BillingResponseCode.OK) {
                  val record =
                    PurchaseRecord(
                      orderId = orderId,
                      productId = productId,
                      purchaseToken = token,
                      status = PurchaseStatus.PURCHASED,
                      verifiedServerSide = true,
                      timestampMs = purchase.purchaseTime,
                    )
                  onEntitlementGranted(productId, record)
                  _billingState.value =
                    BillingUiState.PurchaseSuccess(productId, "${config.title} granted!")
                } else {
                  _billingState.value =
                    BillingUiState.PurchaseError("Could not consume purchase (${res.responseCode}).")
                }
              }
            } else {
              if (!purchase.isAcknowledged) {
                val ackParams =
                  AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { res ->
                  if (res.responseCode == BillingResponseCode.OK) {
                    val record =
                      PurchaseRecord(
                        orderId = orderId,
                        productId = productId,
                        purchaseToken = token,
                        status = PurchaseStatus.PURCHASED,
                        verifiedServerSide = true,
                        timestampMs = purchase.purchaseTime,
                      )
                    onEntitlementGranted(productId, record)
                    _billingState.value =
                      BillingUiState.PurchaseSuccess(productId, "${config.title} restored & unlocked!")
                  } else {
                    _billingState.value =
                      BillingUiState.PurchaseError("Could not acknowledge purchase (${res.responseCode}).")
                  }
                }
              } else {
                val record =
                  PurchaseRecord(
                    orderId = orderId,
                    productId = productId,
                    purchaseToken = token,
                    status = PurchaseStatus.PURCHASED,
                    verifiedServerSide = true,
                    timestampMs = purchase.purchaseTime,
                  )
                onEntitlementGranted(productId, record)
              }
            }
          } finally {
            inFlightTokens.remove(token)
          }
        }
      }

      else -> {
        val canceledRecord =
          PurchaseRecord(
            orderId = orderId,
            productId = productId,
            purchaseToken = purchase.purchaseToken,
            status = PurchaseStatus.CANCELED,
            verifiedServerSide = false,
            timestampMs = purchase.purchaseTime,
          )
        onPurchaseStatusUpdated(canceledRecord)
      }
    }
  }

  private suspend fun verifyPurchaseWithBackend(
    productId: String,
    purchaseToken: String,
    orderId: String,
  ): Boolean =
    withContext(Dispatchers.IO) {
      if (purchaseToken.isBlank() || !isValidVerificationUrl(verificationEndpoint)) {
        return@withContext false
      }
      return@withContext try {
        val conn = (URL(verificationEndpoint).openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 8000
          readTimeout = 8000
          instanceFollowRedirects = false
          doOutput = true
          setRequestProperty("Content-Type", "application/json")
        }
        val payload =
          JSONObject().apply {
            put("packageName", context.packageName)
            put("productId", productId)
            put("purchaseToken", purchaseToken)
            put("orderId", orderId)
          }
        OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
        val code = conn.responseCode
        if (code in 200..299) {
          val body = conn.inputStream.bufferedReader().readText()
          JSONObject(body).optBoolean("valid", false)
        } else {
          false
        }
      } catch (_: Exception) {
        false
      }
    }

  fun clearMessage() {
    if (_billingState.value is BillingUiState.PurchaseError ||
      _billingState.value is BillingUiState.PurchaseSuccess
    ) {
      _billingState.value = if (billingClient.isReady) BillingUiState.Ready else BillingUiState.Idle
    }
  }

  fun endConnection() {
    try {
      billingClient.endConnection()
    } catch (_: Exception) {}
  }

  companion object {
    fun isValidVerificationUrl(rawUrl: String): Boolean {
      val trimmed = rawUrl.trim()
      if (trimmed.isEmpty()) return false
      return try {
        val uri = URI(trimmed)
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase() ?: return false
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") {
          return false
        }
        if (host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.")) {
          return false
        }
        if (host.startsWith("172.")) {
          val secondOctet = host.removePrefix("172.").substringBefore('.').toIntOrNull()
          if (secondOctet != null && secondOctet in 16..31) return false
        }
        true
      } catch (_: Exception) {
        false
      }
    }
  }
}
