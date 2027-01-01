package com.example.vibeai

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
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
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

enum class VibeAiAppCheckProviderKind {
    RECAPTCHA,
    DEBUG,
    UNCONFIGURED
}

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
    val localDebugToken: String = "",
    val providerName: String = "Sin inicializar",
    val projectId: String = "",
    val signingCertSha1: String = "",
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
    internal const val EXPECTED_CERT_SHA1 = "3dfbb682f8a1d492876c3fd08622b4224033b473"
    const val FIREBASE_APPCHECK_CONSOLE_URL = "https://console.firebase.google.com/project/gen-lang-client-0620879859/appcheck/apps"
    private const val THROTTLE_COOLDOWN_MS = 15_000L
    private const val CONFIG_REJECT_COOLDOWN_MS = 60_000L

    private val providerInstalledFlag = AtomicBoolean(false)

    @Volatile
    var status: VibeAiAppCheckStatus = VibeAiAppCheckStatus()
        private set

    internal fun isValidRecaptchaSiteKey(siteKey: String): Boolean {
        val clean = siteKey.trim()
        return clean.isNotBlank() &&
            clean != PLACEHOLDER_SITE_KEY &&
            clean.startsWith("6L") &&
            clean.length >= 20
    }

    /**
     * Decide qué proveedor de atestación de App Check debe instalar la compilación.
     * Una clave válida de reCAPTCHA Enterprise manda en cualquier tipo de build; si no la hay,
     * las compilaciones debug usan el secreto local y las release quedan sin configurar.
     */
    internal fun selectAppCheckProviderKind(
        siteKey: String,
        isDebugBuild: Boolean
    ): VibeAiAppCheckProviderKind = when {
        isValidRecaptchaSiteKey(siteKey) -> VibeAiAppCheckProviderKind.RECAPTCHA
        isDebugBuild -> VibeAiAppCheckProviderKind.DEBUG
        else -> VibeAiAppCheckProviderKind.UNCONFIGURED
    }

    internal fun resolveOrCreateLocalDebugSecret(
        existingSecret: String?,
        generator: () -> String = { UUID.randomUUID().toString() }
    ): Pair<String, Boolean> {
        val existing = existingSecret?.trim().orEmpty()
        return if (existing.isNotEmpty()) {
            existing to false
        } else {
            generator().trim() to true
        }
    }

    fun configure(context: Context, intent: Intent?) {
        val certSha1 = getInstalledSigningCertSha1(context)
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

            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            val siteKey = if (resId != 0) context.getString(resId).trim() else ""

            // reCAPTCHA Enterprise valida compilaciones debug y release sin registrar
            // dispositivo por dispositivo, así que se usa siempre que exista una clave válida.
            val providerKind = selectAppCheckProviderKind(siteKey, BuildConfig.DEBUG)
            if (providerKind == VibeAiAppCheckProviderKind.RECAPTCHA) {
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
                    isDebugBuild = BuildConfig.DEBUG,
                    providerName = "reCAPTCHA Enterprise",
                    projectId = projectId,
                    signingCertSha1 = certSha1,
                    lastError = ""
                )
            } else if (providerKind == VibeAiAppCheckProviderKind.DEBUG) {
                val persistenceKey = app.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().orEmpty()
                val hasIntentToken = debugToken.isNotEmpty()
                val activeDebugSecret = if (hasIntentToken) {
                    // Synchronous commit() avoids DebugAppCheckProviderFactory reading an empty store.
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret configured from launch Intent.")
                    debugToken
                } else {
                    val (resolvedSecret, generatedNew) = resolveOrCreateLocalDebugSecret(
                        prefs.getString(DEBUG_SECRET_KEY, null)
                    )
                    if (generatedNew) {
                        prefs.edit()
                            .putString(DEBUG_SECRET_KEY, resolvedSecret)
                            .commit()
                    }
                    Log.w(TAG, "Using persistent device App Check debug secret (debug build without Intent token).")
                    resolvedSecret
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
                    localDebugToken = activeDebugSecret,
                    providerName = "Debug App Check",
                    projectId = projectId,
                    signingCertSha1 = certSha1,
                    lastError = ""
                )
            } else {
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
                            signingCertSha1 = certSha1,
                            lastError = err
                        )
                        VibeAiErrorLog.record("app_check", err)
                        Log.e(TAG, err)
                    }
                    !isValidRecaptchaSiteKey(siteKey) -> {
                        val err = if (siteKey.isBlank() || siteKey == PLACEHOLDER_SITE_KEY) {
                            "recaptcha_site_key vacío o pendiente de publicación"
                        } else {
                            "recaptcha_site_key con formato inválido"
                        }
                        status = VibeAiAppCheckStatus(
                            firebaseInitialized = true,
                            providerInstalled = false,
                            configValid = false,
                            isDebugBuild = false,
                            providerName = "reCAPTCHA pendiente",
                            projectId = projectId,
                            signingCertSha1 = certSha1,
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
                            signingCertSha1 = certSha1,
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
     * Fetches or forcibly renews an App Check token safely with a bounded timeout and cooldown guard.
     * Calling with forceRefresh = false first exposes real HTTP/reCAPTCHA errors before Firebase's
     * RetryManager throttles repeated calls with "Too many attempts.".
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
        if (VibeAiDiagnostics.isAppCheckInCooldown()) {
            val secs = VibeAiDiagnostics.appCheckCooldownRemainingSeconds()
            val detail = VibeAiDiagnostics.resolveDiagnosticDetailWithRootCause(
                category = VibeAiErrorCategory.APP_CHECK_THROTTLED,
                sanitizedDetail = if (secs > 0L) {
                    "Too many attempts. (en pausa ~${secs}s)"
                } else {
                    "Too many attempts."
                }
            )
            return VibeAiTokenCheckResult.Failure(
                category = VibeAiErrorCategory.APP_CHECK_THROTTLED,
                sanitizedDetail = detail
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
                                VibeAiDiagnostics.clearAppCheckError()
                                cont.resume(
                                    VibeAiTokenCheckResult.Valid(
                                        expireTimeMillis = result.expireTimeMillis,
                                        refreshed = forceRefresh
                                    )
                                )
                            } else {
                                val reason = if (!hasToken) "Token vacío" else "Token expirado o reloj desincronizado"
                                VibeAiDiagnostics.recordAppCheckFailure(
                                    category = VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN,
                                    detail = reason,
                                    cooldownMs = 0L
                                )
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
                            val lower = safe.lowercase()
                            val cooldownMs = when {
                                resolvedCategory == VibeAiErrorCategory.APP_CHECK_THROTTLED -> THROTTLE_COOLDOWN_MS
                                "code: 400" in lower || "code: 404" in lower -> CONFIG_REJECT_COOLDOWN_MS
                                resolvedCategory == VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED -> THROTTLE_COOLDOWN_MS
                                else -> 0L
                            }
                            VibeAiDiagnostics.recordAppCheckFailure(resolvedCategory, safe, cooldownMs = cooldownMs)
                            val combinedDetail = VibeAiDiagnostics.resolveDiagnosticDetailWithRootCause(
                                category = resolvedCategory,
                                sanitizedDetail = safe.ifBlank { resolvedCategory.label }
                            )
                            VibeAiErrorLog.record("app_check_token", "Token failure (${resolvedCategory.name}): $combinedDetail")
                            cont.resume(
                                VibeAiTokenCheckResult.Failure(
                                    category = resolvedCategory,
                                    sanitizedDetail = combinedDetail
                                )
                            )
                        }
                } catch (e: Exception) {
                    if (cont.isActive) {
                        val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
                        VibeAiDiagnostics.recordAppCheckFailure(
                            category = VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED,
                            detail = safe,
                            cooldownMs = THROTTLE_COOLDOWN_MS
                        )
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

    @Suppress("DEPRECATION")
    fun getInstalledSigningCertSha1(context: Context): String = runCatching {
        val pm = context.packageManager
        val sigBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                ?: info.signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (sigBytes == null) return@runCatching ""
        val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
        digest.joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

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
