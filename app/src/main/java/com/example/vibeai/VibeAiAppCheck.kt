package com.example.vibeai

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PLACEHOLDER_SITE_KEY = "recaptcha-site-key-pending-publish"
private const val TOKEN_MIN_REMAINING_MS = 5_000L

data class VibeAiAppCheckStatus(
    val firebaseInitialized: Boolean = false,
    val providerInstalled: Boolean = false,
    val configValid: Boolean = false,
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
    val debugTokenProvidedViaIntent: Boolean = false,
    val providerName: String = "Sin inicializar",
    val projectId: String = "",
    val lastError: String = ""
)

data class VibeAiPlayServicesStatus(
    val ok: Boolean,
    val detail: String
)

sealed interface VibeAiTokenCheckResult {
    data class Valid(val expireTimeMillis: Long, val refreshed: Boolean) : VibeAiTokenCheckResult
    data class Failure(val category: VibeAiErrorCategory, val sanitizedDetail: String) : VibeAiTokenCheckResult
}

object VibeAiAppCheckManager {
    private val providerInstalledFlag = AtomicBoolean(false)

    @Volatile
    var status: VibeAiAppCheckStatus = VibeAiAppCheckStatus()
        private set

    fun configure(context: Context, intent: Intent?) {
        try {
            val app = if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            } else {
                FirebaseApp.getInstance()
            }
            if (app == null) {
                val err = "FirebaseApp no se pudo inicializar"
                status = VibeAiAppCheckStatus(
                    firebaseInitialized = false,
                    providerInstalled = false,
                    configValid = false,
                    isDebugBuild = BuildConfig.DEBUG,
                    providerName = "Error de inicialización",
                    lastError = err
                )
                VibeAiDiagnostics.updateAppCheckStatus(status)
                VibeAiErrorLog.record("app_check", err)
                Log.e(TAG, err)
                return
            }

            val projectId = app.options.projectId.orEmpty()
            val appCheck = FirebaseAppCheck.getInstance(app)

            if (BuildConfig.DEBUG) {
                val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                val hasIntentToken = !debugToken.isNullOrBlank()
                if (hasIntentToken) {
                    val persistenceKey = app.persistenceKey
                    val prefs = context.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    )
                    // Synchronous commit() avoids DebugAppCheckProviderFactory reading an empty store.
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret configured from launch Intent.")
                } else {
                    Log.w(TAG, "No FIREBASE_APPCHECK_DEBUG_TOKEN found in launch Intent (debug build).")
                }

                if (providerInstalledFlag.compareAndSet(false, true)) {
                    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                    appCheck.setTokenAutoRefreshEnabled(true)
                    Log.d(TAG, "DebugAppCheckProviderFactory installed with auto-refresh enabled.")
                }

                status = VibeAiAppCheckStatus(
                    firebaseInitialized = true,
                    providerInstalled = true,
                    configValid = true,
                    isDebugBuild = true,
                    debugTokenProvidedViaIntent = hasIntentToken || status.debugTokenProvidedViaIntent,
                    providerName = "Debug App Check",
                    projectId = projectId,
                    lastError = if (!hasIntentToken && !status.debugTokenProvidedViaIntent) {
                        "Variante debug sin token por Intent"
                    } else ""
                )
            } else {
                val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
                val siteKey = if (resId != 0) context.getString(resId).trim() else ""
                when {
                    resId == 0 -> {
                        val err = "Recurso recaptcha_site_key no encontrado"
                        status = VibeAiAppCheckStatus(
                            firebaseInitialized = true,
                            providerInstalled = false,
                            configValid = false,
                            isDebugBuild = false,
                            providerName = "reCAPTCHA sin configurar",
                            projectId = projectId,
                            lastError = err
                        )
                        VibeAiErrorLog.record("app_check", err)
                        Log.e(TAG, err)
                    }
                    siteKey.isBlank() || siteKey == PLACEHOLDER_SITE_KEY -> {
                        val err = "recaptcha_site_key vacío o pendiente de publicación"
                        status = VibeAiAppCheckStatus(
                            firebaseInitialized = true,
                            providerInstalled = false,
                            configValid = false,
                            isDebugBuild = false,
                            providerName = "reCAPTCHA pendiente",
                            projectId = projectId,
                            lastError = err
                        )
                        VibeAiErrorLog.record("app_check", err)
                        Log.e(TAG, err)
                    }
                    else -> {
                        if (providerInstalledFlag.compareAndSet(false, true)) {
                            appCheck.installAppCheckProviderFactory(
                                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                            )
                            appCheck.setTokenAutoRefreshEnabled(true)
                            Log.d(TAG, "RecaptchaAppCheckProviderFactory installed with auto-refresh enabled.")
                        }
                        status = VibeAiAppCheckStatus(
                            firebaseInitialized = true,
                            providerInstalled = true,
                            configValid = true,
                            isDebugBuild = false,
                            providerName = "reCAPTCHA Enterprise",
                            projectId = projectId,
                            lastError = ""
                        )
                    }
                }
            }
            VibeAiDiagnostics.updateAppCheckStatus(status)
        } catch (e: Exception) {
            val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
            status = status.copy(lastError = safe)
            VibeAiDiagnostics.updateAppCheckStatus(status)
            VibeAiErrorLog.record("app_check", "Init failed: $safe")
            Log.e(TAG, "Failed to initialize Firebase App Check", e)
        }
    }

    /**
     * Fetches or forcibly renews an App Check token safely with a bounded timeout.
     * NEVER logs or exposes the token string itself.
     */
    suspend fun acquireValidAppCheckToken(
        forceRefresh: Boolean,
        timeoutMs: Long = 10_000L
    ): VibeAiTokenCheckResult {
        val currentStatus = status
        if (!currentStatus.firebaseInitialized) {
            return VibeAiTokenCheckResult.Failure(
                category = VibeAiErrorCategory.FIREBASE_INIT,
                sanitizedDetail = "FirebaseApp no está inicializado."
            )
        }
        if (!currentStatus.configValid || !currentStatus.providerInstalled) {
            return VibeAiTokenCheckResult.Failure(
                category = VibeAiErrorCategory.APP_CHECK_UNCONFIGURED,
                sanitizedDetail = currentStatus.lastError.ifBlank { "App Check no está configurado." }
            )
        }
        if (forceRefresh) {
            VibeAiDiagnostics.recordTokenRefresh()
        }

        val outcome = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<VibeAiTokenCheckResult> { cont ->
                try {
                    FirebaseAppCheck.getInstance()
                        .getAppCheckToken(forceRefresh)
                        .addOnSuccessListener { result ->
                            if (!cont.isActive) return@addOnSuccessListener
                            val hasToken = result.token.isNotBlank()
                            val notExpired = result.expireTimeMillis > (System.currentTimeMillis() + TOKEN_MIN_REMAINING_MS)
                            if (hasToken && notExpired) {
                                cont.resume(
                                    VibeAiTokenCheckResult.Valid(
                                        expireTimeMillis = result.expireTimeMillis,
                                        refreshed = forceRefresh
                                    )
                                )
                            } else {
                                val reason = if (!hasToken) "Token vacío" else "Token expirado o reloj desincronizado"
                                VibeAiErrorLog.record("app_check_token", reason)
                                cont.resume(
                                    VibeAiTokenCheckResult.Failure(
                                        category = VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN,
                                        sanitizedDetail = reason
                                    )
                                )
                            }
                        }
                        .addOnFailureListener { err ->
                            if (!cont.isActive) return@addOnFailureListener
                            val safe = VibeAiDiagnostics.sanitizeSensitiveText(err.message ?: err::class.java.simpleName)
                            val cat = VibeAiDiagnostics.classifyThrowable(
                                throwable = err,
                                isDebugBuild = currentStatus.isDebugBuild,
                                debugTokenFromIntent = currentStatus.debugTokenProvidedViaIntent,
                                appCheckConfigValid = currentStatus.configValid
                            )
                            val resolvedCategory = if (cat == VibeAiErrorCategory.UNKNOWN) {
                                VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED
                            } else cat
                            VibeAiErrorLog.record("app_check_token", "Token failure (${resolvedCategory.name}): $safe")
                            cont.resume(
                                VibeAiTokenCheckResult.Failure(
                                    category = resolvedCategory,
                                    sanitizedDetail = safe.ifBlank { resolvedCategory.label }
                                )
                            )
                        }
                } catch (e: Exception) {
                    if (cont.isActive) {
                        val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
                        VibeAiErrorLog.record("app_check_token", "Exception: $safe")
                        cont.resume(
                            VibeAiTokenCheckResult.Failure(
                                category = VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED,
                                sanitizedDetail = safe.ifBlank { "No se pudo solicitar el token de App Check" }
                            )
                        )
                    }
                }
            }
        }

        return outcome ?: run {
            VibeAiErrorLog.record("app_check_token", "Token request timed out after ${timeoutMs}ms")
            VibeAiTokenCheckResult.Failure(
                category = VibeAiErrorCategory.TIMEOUT,
                sanitizedDetail = "Tiempo de espera agotado al validar App Check."
            )
        }
    }

    fun hasInternetConnection(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    fun hasValidatedInternet(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(true)

    fun checkPlayServicesStatus(context: Context): VibeAiPlayServicesStatus = runCatching {
        val api = GoogleApiAvailability.getInstance()
        val code = api.isGooglePlayServicesAvailable(context)
        if (code == ConnectionResult.SUCCESS) {
            VibeAiPlayServicesStatus(ok = true, detail = "Disponible y actualizado")
        } else {
            VibeAiPlayServicesStatus(ok = false, detail = "Estado: ${api.getErrorString(code)}")
        }
    }.getOrElse {
        VibeAiPlayServicesStatus(ok = false, detail = "No se pudo verificar Google Play Services")
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    VibeAiAppCheckManager.configure(context, intent)
}
