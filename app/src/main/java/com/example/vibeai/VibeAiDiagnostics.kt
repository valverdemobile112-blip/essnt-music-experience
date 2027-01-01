package com.example.vibeai

import android.content.Context
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLException

enum class VibeAiErrorCategory(val label: String) {
    NONE("Operativo"),
    CONNECTIVITY("Conectividad"),
    FIREBASE_INIT("Inicialización de Firebase"),
    APP_CHECK_UNCONFIGURED("App Check sin configurar"),
    APP_CHECK_DEBUG_UNREGISTERED("Token debug no registrado"),
    APP_CHECK_INVALID_TOKEN("Token de App Check inválido"),
    APP_CHECK_ATTESTATION_FAILED("Validación de App Check fallida"),
    APP_CHECK_THROTTLED("Reintentos bloqueados temporalmente"),
    AUTH_ERROR("Autenticación"),
    MODEL_UNAVAILABLE("Modelo no disponible"),
    QUOTA_LIMIT("Límite temporal / cuota"),
    TIMEOUT("Tiempo de espera"),
    SERVER_TRANSIENT("Servicio temporalmente saturado"),
    TOOL_ERROR("Herramienta VIBEATS"),
    EMPTY_RESPONSE("Respuesta vacía del modelo"),
    UNKNOWN("Error inesperado")
}

enum class VibeAiCheckLevel {
    OK, WARN, ERROR, PENDING
}

data class VibeAiDiagnosticCheck(
    val id: String,
    val label: String,
    val level: VibeAiCheckLevel,
    val detail: String
)

data class VibeAiDiagnosticSnapshot(
    val appCheckProvider: String = "Sin inicializar",
    val appCheckReady: Boolean = false,
    val isDebugBuild: Boolean = false,
    val debugTokenFromIntent: Boolean = false,
    val localDebugToken: String = "",
    val projectId: String = "",
    val signingCertSha1: String = "",
    val lastRealAppCheckError: String = "",
    val appCheckCooldownUntilMs: Long = 0L,
    val lastCategory: VibeAiErrorCategory = VibeAiErrorCategory.NONE,
    val lastStatusSummary: String = "Sin verificar aún",
    val lastLatencyMs: Long? = null,
    val lastTokenRefreshCount: Int = 0,
    val lastUpdatedMs: Long = 0L
)

data class VibeAiDiagnosticReport(
    val checks: List<VibeAiDiagnosticCheck>,
    val overallLevel: VibeAiCheckLevel,
    val summary: String,
    val generatedAtMs: Long = System.currentTimeMillis()
)

class VibeAiDiagnosticException(
    val category: VibeAiErrorCategory,
    val userMessage: String,
    val sanitizedDetail: String,
    cause: Throwable? = null
) : Exception(sanitizedDetail, cause)

/**
 * Internal VIBE AI diagnostics, error classification, secret redaction, and live health checks.
 * NEVER stores, logs, or returns tokens, API keys, JWTs, or private credentials.
 */
object VibeAiDiagnostics {
    private val JWT_REGEX = Regex("""eyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{6,}""")
    private val GOOGLE_API_KEY_REGEX = Regex("""AIza[0-9A-Za-z_-]{20,}""")
    private val BEARER_REGEX = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]{8,}""")
    private val TOKEN_KV_REGEX = Regex("""(?i)\b(token|api_?key|secret|password|authorization|debug_secret)\s*[:=]\s*["']?[A-Za-z0-9._~+/=-]{12,}["']?""")
    private val LONG_HEX_OR_B64_REGEX = Regex("""\b[A-Za-z0-9_-]{48,}\b""")

    private val _snapshot = MutableStateFlow(VibeAiDiagnosticSnapshot())
    val snapshot: StateFlow<VibeAiDiagnosticSnapshot> = _snapshot.asStateFlow()

    private val refreshAttemptsTotal = AtomicInteger(0)

    fun sanitizeSensitiveText(raw: String, maxLen: Int = 260): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(JWT_REGEX, "[jwt_redacted]")
            .replace(GOOGLE_API_KEY_REGEX, "[key_redacted]")
            .replace(BEARER_REGEX, "Bearer [redacted]")
            .replace(TOKEN_KV_REGEX) { match -> "${match.groupValues[1]}=[redacted]" }
            .replace(LONG_HEX_OR_B64_REGEX, "[secret_redacted]")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(maxLen)
    }

    fun updateAppCheckStatus(status: VibeAiAppCheckStatus) {
        val current = _snapshot.value
        _snapshot.value = current.copy(
            appCheckProvider = status.providerName,
            appCheckReady = status.providerInstalled && status.configValid,
            isDebugBuild = status.isDebugBuild,
            debugTokenFromIntent = status.debugTokenProvidedViaIntent,
            localDebugToken = if (status.isDebugBuild) status.localDebugToken else "",
            projectId = status.projectId.ifBlank { current.projectId },
            signingCertSha1 = status.signingCertSha1.ifBlank { current.signingCertSha1 },
            lastStatusSummary = if (status.lastError.isNotBlank()) status.lastError else status.providerName,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun recordAppCheckFailure(
        category: VibeAiErrorCategory,
        detail: String,
        cooldownMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val safe = sanitizeSensitiveText(detail, 200)
        val isThrottleText = "too many attempts" in safe.lowercase() ||
            "throttled" in safe.lowercase() ||
            category == VibeAiErrorCategory.APP_CHECK_THROTTLED
        val current = _snapshot.value
        val nextRootError = if (!isThrottleText && safe.isNotBlank()) {
            safe
        } else {
            current.lastRealAppCheckError
        }
        val nextCooldownUntil = if (cooldownMs > 0L) {
            maxOf(current.appCheckCooldownUntilMs, nowMs + cooldownMs)
        } else {
            current.appCheckCooldownUntilMs
        }
        _snapshot.value = current.copy(
            lastRealAppCheckError = nextRootError,
            appCheckCooldownUntilMs = nextCooldownUntil,
            lastCategory = category,
            lastStatusSummary = if (safe.isNotBlank()) "${category.label}: $safe" else category.label,
            lastUpdatedMs = nowMs
        )
    }

    fun clearAppCheckError(nowMs: Long = System.currentTimeMillis()) {
        val current = _snapshot.value
        _snapshot.value = current.copy(
            lastRealAppCheckError = "",
            appCheckCooldownUntilMs = 0L,
            lastUpdatedMs = nowMs
        )
    }

    fun isAppCheckInCooldown(nowMs: Long = System.currentTimeMillis()): Boolean =
        _snapshot.value.appCheckCooldownUntilMs > nowMs

    fun appCheckCooldownRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Long =
        ((_snapshot.value.appCheckCooldownUntilMs - nowMs) / 1_000L).coerceAtLeast(0L)

    fun resolveDiagnosticDetailWithRootCause(
        category: VibeAiErrorCategory,
        sanitizedDetail: String
    ): String {
        if (category == VibeAiErrorCategory.APP_CHECK_THROTTLED) {
            val root = _snapshot.value.lastRealAppCheckError
            if (root.isNotBlank() && !sanitizedDetail.contains(root)) {
                val base = sanitizedDetail.ifBlank { "Too many attempts." }
                return "$base (Causa previa: $root)"
            }
        }
        return sanitizedDetail
    }

    fun resetSnapshotForTests() {
        _snapshot.value = VibeAiDiagnosticSnapshot()
    }

    fun recordTurnSuccess(latencyMs: Long, modelId: String) {
        val current = _snapshot.value
        _snapshot.value = current.copy(
            lastCategory = VibeAiErrorCategory.NONE,
            lastRealAppCheckError = "",
            appCheckCooldownUntilMs = 0L,
            lastStatusSummary = "Conectado · $modelId (${latencyMs} ms)",
            lastLatencyMs = latencyMs,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun recordTurnFailure(category: VibeAiErrorCategory, detail: String) {
        val safe = sanitizeSensitiveText(detail, 180)
        val current = _snapshot.value
        _snapshot.value = current.copy(
            lastCategory = category,
            lastStatusSummary = if (safe.isNotBlank()) "${category.label}: $safe" else category.label,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun recordTokenRefresh() {
        val count = refreshAttemptsTotal.incrementAndGet()
        _snapshot.value = _snapshot.value.copy(
            lastTokenRefreshCount = count,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    /**
     * Only attempt an immediate forced token refresh when a previously obtained token was rejected
     * as stale/invalid by Gemini. Never force-refresh immediately after a provider exchange failure
     * or while Firebase App Check's RetryManager is throttling requests.
     */
    fun isAppCheckRecoverableByRefresh(category: VibeAiErrorCategory): Boolean =
        category == VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN

    fun isAppCheckCategory(category: VibeAiErrorCategory): Boolean =
        category == VibeAiErrorCategory.APP_CHECK_UNCONFIGURED ||
            category == VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED ||
            category == VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN ||
            category == VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED ||
            category == VibeAiErrorCategory.APP_CHECK_THROTTLED

    fun classifyThrowable(
        throwable: Throwable,
        isDebugBuild: Boolean = _snapshot.value.isDebugBuild,
        debugTokenFromIntent: Boolean = _snapshot.value.debugTokenFromIntent,
        appCheckConfigValid: Boolean = _snapshot.value.appCheckReady
    ): VibeAiErrorCategory {
        if (throwable is VibeAiDiagnosticException) return throwable.category
        return classifyError(
            rawMessage = buildString {
                append(throwable.message.orEmpty())
                var cause = throwable.cause
                var depth = 0
                while (cause != null && depth < 3) {
                    append(" | ")
                    append(cause.message.orEmpty())
                    cause = cause.cause
                    depth++
                }
            },
            className = throwable::class.java.simpleName,
            isNetworkCause = hasNetworkCause(throwable),
            isTimeoutCause = throwable is SocketTimeoutException ||
                throwable::class.java.simpleName.contains("Timeout", ignoreCase = true),
            isDebugBuild = isDebugBuild,
            debugTokenFromIntent = debugTokenFromIntent,
            appCheckConfigValid = appCheckConfigValid
        )
    }

    fun classifyError(
        rawMessage: String,
        className: String = "",
        isNetworkCause: Boolean = false,
        isTimeoutCause: Boolean = false,
        isDebugBuild: Boolean = false,
        debugTokenFromIntent: Boolean = true,
        appCheckConfigValid: Boolean = true
    ): VibeAiErrorCategory {
        val m = rawMessage.lowercase()
        val c = className.lowercase()

        if (isNetworkCause || "unknownhost" in m || "unable to resolve host" in m ||
            "failed to connect" in m || "network is unreachable" in m || "no internet" in m
        ) {
            return VibeAiErrorCategory.CONNECTIVITY
        }
        if ("default firebaseapp is not initialized" in m || "firebaseapp" in m && "not initialized" in m) {
            return VibeAiErrorCategory.FIREBASE_INIT
        }
        if ("too many attempts" in m || "appcheck/throttled" in m || "initial-throttle" in m) {
            return VibeAiErrorCategory.APP_CHECK_THROTTLED
        }
        val mentionsAppCheck = "app check" in m || "appcheck" in m || "app check" in c ||
            "recaptcha" in m || "attestation" in m || "exchangerecaptchaenterprisetoken" in m ||
            "error returned from api." in m || ("token is invalid" in m && "403" in m) ||
            "firebase app check token is invalid" in m || "app check token" in m

        if (mentionsAppCheck) {
            if (!appCheckConfigValid) return VibeAiErrorCategory.APP_CHECK_UNCONFIGURED
            if (isDebugBuild && !debugTokenFromIntent) {
                return VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED
            }
            if ("error returned from api." in m || "attestation" in m || "recaptcha" in m) {
                return VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED
            }
            if ("invalid" in m || "expired" in m || "malformed" in m || "placeholder" in m) {
                return VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN
            }
            return VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED
        }
        if ("403" in m || "permission_denied" in m) {
            return if (!appCheckConfigValid) {
                VibeAiErrorCategory.APP_CHECK_UNCONFIGURED
            } else if (isDebugBuild && !debugTokenFromIntent) {
                VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED
            } else {
                VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED
            }
        }
        if ("401" in m || "unauthenticated" in m || "invalid authentication" in m) {
            return VibeAiErrorCategory.AUTH_ERROR
        }
        if ("404" in m || ("model" in m && "not found" in m)) {
            return VibeAiErrorCategory.MODEL_UNAVAILABLE
        }
        if ("429" in m || "quota" in m || "rate limit" in m || "resource_exhausted" in m || "too many requests" in m) {
            return VibeAiErrorCategory.QUOTA_LIMIT
        }
        if (isTimeoutCause || "timeout" in m || "deadline exceeded" in m || "504" in m) {
            return VibeAiErrorCategory.TIMEOUT
        }
        if ("503" in m || "unavailable" in m || "overloaded" in m || "high demand" in m) {
            return VibeAiErrorCategory.SERVER_TRANSIENT
        }
        if ("respuesta vacía" in m || "empty response" in m) {
            return VibeAiErrorCategory.EMPTY_RESPONSE
        }
        return VibeAiErrorCategory.UNKNOWN
    }

    private fun hasNetworkCause(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur is UnknownHostException || cur is ConnectException || cur is SSLException) {
                return true
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    fun buildUserFriendlyError(
        category: VibeAiErrorCategory,
        sanitizedDetail: String = "",
        isDebugBuild: Boolean = _snapshot.value.isDebugBuild
    ): String = when (category) {
        VibeAiErrorCategory.CONNECTIVITY ->
            "No hay conexión a internet estable para contactar con Gemini. Verifica tus datos o Wi-Fi e intenta de nuevo."
        VibeAiErrorCategory.FIREBASE_INIT ->
            "Firebase no terminó de inicializarse correctamente en esta sesión. Cierra y vuelve a abrir VIBEATS para reintentar."
        VibeAiErrorCategory.APP_CHECK_UNCONFIGURED ->
            "A esta compilación le falta la validación de seguridad de Firebase App Check, así que Gemini no acepta sus solicitudes. Pega tu clave de reCAPTCHA Enterprise en el campo «recaptchaSiteKey» de firebase-applet-config.json y vuelve a compilar, o instala una versión debug y autoriza su token debug una sola vez en Firebase Console → App Check."
        VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED ->
            "Esta versión personal (debug) necesita autorizar su token de dispositivo una sola vez: toca «Copiar token debug» aquí abajo, abre Firebase Console → App Check → Android (`com.aistudio.essntmusic.xqkwmr`) → Administrar tokens de depuración, pégalo y guarda."
        VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN ->
            if (isDebugBuild) {
                "Firebase rechazó el token debug de App Check en este teléfono. Registra el token mostrado abajo en Firebase Console → App Check (Administrar tokens de depuración) o verifica la fecha/hora automática."
            } else {
                "Firebase rechazó la validación de seguridad de App Check. Revisa el detalle técnico, la fecha/hora automática del dispositivo y Google Play Services."
            }
        VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED ->
            if (sanitizedDetail.contains("code:", ignoreCase = true)) {
                "Firebase App Check rechazó el intercambio de seguridad (${sanitizedDetail}). Verifica que el proyecto Firebase tenga habilitado reCAPTCHA Enterprise y Firebase App Check API para este paquete/firma."
            } else {
                "No se pudo completar la verificación de seguridad (App Check / reCAPTCHA) para Gemini. Verifica tu conexión, Google Play Services y la fecha/hora automática del dispositivo."
            }
        VibeAiErrorCategory.APP_CHECK_THROTTLED -> {
            val root = _snapshot.value.lastRealAppCheckError
            if (root.isNotBlank()) {
                "Firebase App Check pausó temporalmente los reintentos tras un fallo previo ($root). No presiones Reintentar seguidamente; revisa Conectores → Ejecutar diagnóstico."
            } else {
                "Firebase App Check pausó temporalmente los reintentos tras un rechazo previo (`Too many attempts`). Espera unos minutos o reinicia la app tras verificar conexión, fecha/hora automática y la configuración de App Check / reCAPTCHA Enterprise en Firebase."
            }
        }
        VibeAiErrorCategory.AUTH_ERROR ->
            "No se pudo autenticar la solicitud con Firebase AI Logic. Intenta nuevamente en unos segundos."
        VibeAiErrorCategory.MODEL_UNAVAILABLE ->
            "El modelo Gemini seleccionado no está disponible en este momento. Cambia de modelo en el selector superior e intenta de nuevo."
        VibeAiErrorCategory.QUOTA_LIMIT ->
            "Se alcanzó el límite temporal de solicitudes a Gemini. Espera unos segundos e inténtalo otra vez."
        VibeAiErrorCategory.TIMEOUT ->
            "La respuesta tardó demasiado en llegar. Verifica tu conexión e intenta nuevamente."
        VibeAiErrorCategory.SERVER_TRANSIENT ->
            "El servicio de Gemini está momentáneamente saturado. Intenta de nuevo en unos segundos."
        VibeAiErrorCategory.EMPTY_RESPONSE ->
            "Gemini no devolvió contenido para esta solicitud. Prueba reformular tu mensaje."
        VibeAiErrorCategory.TOOL_ERROR ->
            "No pude completar la operación solicitada en VIBEATS${if (sanitizedDetail.isNotBlank()) " ($sanitizedDetail)" else ""}."
        VibeAiErrorCategory.NONE, VibeAiErrorCategory.UNKNOWN ->
            if (sanitizedDetail.isNotBlank()) {
                "No pude completar la solicitud con Gemini ($sanitizedDetail)."
            } else {
                "No pude completar la solicitud con Gemini. Intenta nuevamente."
            }
    }

    /**
     * Runs real, non-destructive runtime diagnostics for connectivity, Firebase, App Check provider,
     * Play Services availability, and token validity/renewal without ever printing token values.
     */
    suspend fun runLiveDiagnostics(
        context: Context,
        forceTokenRefresh: Boolean = false
    ): VibeAiDiagnosticReport {
        val checks = mutableListOf<VibeAiDiagnosticCheck>()

        // 1. Connectivity
        val netConnected = VibeAiAppCheckManager.hasInternetConnection(context)
        val netValidated = VibeAiAppCheckManager.hasValidatedInternet(context)
        checks.add(
            when {
                netValidated -> VibeAiDiagnosticCheck(
                    id = "connectivity",
                    label = "Conectividad a internet",
                    level = VibeAiCheckLevel.OK,
                    detail = "Red activa y validada"
                )
                netConnected -> VibeAiDiagnosticCheck(
                    id = "connectivity",
                    label = "Conectividad a internet",
                    level = VibeAiCheckLevel.WARN,
                    detail = "Red conectada pero sin validación completa (posible portal cautivo o señal débil)"
                )
                else -> VibeAiDiagnosticCheck(
                    id = "connectivity",
                    label = "Conectividad a internet",
                    level = VibeAiCheckLevel.ERROR,
                    detail = "Sin conexión a internet disponible"
                )
            }
        )

        // 2. Firebase initialization & project
        val firebaseApp = runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
            FirebaseApp.getInstance()
        }.getOrNull()

        checks.add(
            if (firebaseApp != null) {
                val pid = firebaseApp.options.projectId.orEmpty().ifBlank { "sin_id" }
                VibeAiDiagnosticCheck(
                    id = "firebase",
                    label = "Firebase Core",
                    level = VibeAiCheckLevel.OK,
                    detail = "Inicializado · proyecto $pid"
                )
            } else {
                VibeAiDiagnosticCheck(
                    id = "firebase",
                    label = "Firebase Core",
                    level = VibeAiCheckLevel.ERROR,
                    detail = "No se pudo inicializar FirebaseApp"
                )
            }
        )

        // 3. Google Play Services (required by reCAPTCHA Enterprise on release builds)
        val gmsStatus = VibeAiAppCheckManager.checkPlayServicesStatus(context)
        checks.add(
            VibeAiDiagnosticCheck(
                id = "play_services",
                label = "Google Play Services",
                level = if (gmsStatus.ok) VibeAiCheckLevel.OK else VibeAiCheckLevel.WARN,
                detail = gmsStatus.detail
            )
        )

        // 4. Installed APK signing certificate (public SHA-1 identity check)
        val installedSha1 = VibeAiAppCheckManager.getInstalledSigningCertSha1(context)
        if (installedSha1.isNotBlank()) {
            val matchesRegistered = installedSha1.equals(VibeAiAppCheckManager.EXPECTED_CERT_SHA1, ignoreCase = true)
            checks.add(
                VibeAiDiagnosticCheck(
                    id = "apk_signature",
                    label = "Firma del APK instalado",
                    level = if (matchesRegistered) VibeAiCheckLevel.OK else VibeAiCheckLevel.WARN,
                    detail = if (matchesRegistered) {
                        "Coincide con el certificado registrado (${installedSha1.take(8)}…${installedSha1.takeLast(6)})"
                    } else {
                        "Diferente al registrado (${installedSha1.take(8)}…${installedSha1.takeLast(6)})"
                    }
                )
            )
        }

        // 5. App Check provider config
        val status = VibeAiAppCheckManager.status
        val providerCheckLevel = when {
            !status.providerInstalled || !status.configValid -> VibeAiCheckLevel.ERROR
            status.isDebugBuild && !status.debugTokenProvidedViaIntent -> VibeAiCheckLevel.WARN
            else -> VibeAiCheckLevel.OK
        }
        val providerDetail = when {
            !status.configValid -> status.lastError.ifBlank { "Configuración incompleta de App Check" }
            !status.providerInstalled -> status.lastError.ifBlank { "Proveedor de App Check no instalado" }
            status.isDebugBuild && !status.debugTokenProvidedViaIntent ->
                "Debug App Check activo (requiere autorizar el token de este dispositivo en Firebase Console)"
            else -> "${status.providerName} listo (${if (status.isDebugBuild) "debug" else "release"})"
        }
        checks.add(
            VibeAiDiagnosticCheck(
                id = "app_check_provider",
                label = "Proveedor App Check",
                level = providerCheckLevel,
                detail = providerDetail
            )
        )

        // 6. Live App Check token check (defaults to non-forced so diagnostics don't trigger RetryManager lockout)
        val tokenResult = if (firebaseApp != null && status.providerInstalled && netConnected) {
            withTimeoutOrNull(11_000L) {
                VibeAiAppCheckManager.acquireValidAppCheckToken(forceRefresh = forceTokenRefresh, timeoutMs = 10_000L)
            } ?: VibeAiTokenCheckResult.Failure(
                category = VibeAiErrorCategory.TIMEOUT,
                sanitizedDetail = "Tiempo de espera agotado al solicitar token"
            )
        } else {
            VibeAiTokenCheckResult.Failure(
                category = when {
                    !netConnected -> VibeAiErrorCategory.CONNECTIVITY
                    firebaseApp == null -> VibeAiErrorCategory.FIREBASE_INIT
                    else -> VibeAiErrorCategory.APP_CHECK_UNCONFIGURED
                },
                sanitizedDetail = "Verificación omitida por requisito previo no disponible"
            )
        }

        checks.add(
            when (tokenResult) {
                is VibeAiTokenCheckResult.Valid -> {
                    val remainingMin = ((tokenResult.expireTimeMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0L)
                    VibeAiDiagnosticCheck(
                        id = "app_check_token",
                        label = "Validación de token App Check",
                        level = VibeAiCheckLevel.OK,
                        detail = if (forceTokenRefresh) {
                            "Token renovado correctamente (~$remainingMin min de vigencia)"
                        } else {
                            "Token válido en sesión (~$remainingMin min de vigencia)"
                        }
                    )
                }
                is VibeAiTokenCheckResult.Failure -> VibeAiDiagnosticCheck(
                    id = "app_check_token",
                    label = "Validación de token App Check",
                    level = VibeAiCheckLevel.ERROR,
                    detail = resolveDiagnosticDetailWithRootCause(tokenResult.category, tokenResult.sanitizedDetail)
                )
            }
        )

        // 6. Last Gemini turn state
        val snap = _snapshot.value
        checks.add(
            VibeAiDiagnosticCheck(
                id = "gemini",
                label = "Último estado de Gemini",
                level = when {
                    snap.lastCategory == VibeAiErrorCategory.NONE && snap.lastLatencyMs != null -> VibeAiCheckLevel.OK
                    snap.lastCategory == VibeAiErrorCategory.NONE -> VibeAiCheckLevel.PENDING
                    else -> VibeAiCheckLevel.WARN
                },
                detail = snap.lastStatusSummary
            )
        )

        val overall = when {
            checks.any { it.level == VibeAiCheckLevel.ERROR } -> VibeAiCheckLevel.ERROR
            checks.any { it.level == VibeAiCheckLevel.WARN } -> VibeAiCheckLevel.WARN
            else -> VibeAiCheckLevel.OK
        }
        val summary = when (overall) {
            VibeAiCheckLevel.OK -> "Todos los servicios de VIBE AI están validados y listos."
            VibeAiCheckLevel.WARN -> "VIBE AI funciona con advertencias; revisa los detalles abajo."
            VibeAiCheckLevel.ERROR -> "Se detectó un problema que requiere atención en la conexión o validación."
            VibeAiCheckLevel.PENDING -> "Diagnóstico en curso."
        }
        return VibeAiDiagnosticReport(checks = checks, overallLevel = overall, summary = summary)
    }
}
