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
    val projectId: String = "",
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
            projectId = status.projectId.ifBlank { current.projectId },
            lastStatusSummary = if (status.lastError.isNotBlank()) status.lastError else status.providerName,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun recordTurnSuccess(latencyMs: Long, modelId: String) {
        val current = _snapshot.value
        _snapshot.value = current.copy(
            lastCategory = VibeAiErrorCategory.NONE,
            lastStatusSummary = "Conectado · $modelId (${latencyMs} ms)",
            lastLatencyMs = latencyMs,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun recordTurnFailure(category: VibeAiErrorCategory, detail: String) {
        val safe = sanitizeSensitiveText(detail, 140)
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

    fun isAppCheckRecoverableByRefresh(category: VibeAiErrorCategory): Boolean =
        category == VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN ||
            category == VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED

    fun isAppCheckCategory(category: VibeAiErrorCategory): Boolean =
        category == VibeAiErrorCategory.APP_CHECK_UNCONFIGURED ||
            category == VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED ||
            category == VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN ||
            category == VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED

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
        val mentionsAppCheck = "app check" in m || "appcheck" in m || "app check" in c ||
            "recaptcha" in m || "attestation" in m || ("token is invalid" in m && "403" in m) ||
            "firebase app check token is invalid" in m || "app check token" in m

        if (mentionsAppCheck) {
            if (!appCheckConfigValid) return VibeAiErrorCategory.APP_CHECK_UNCONFIGURED
            if (isDebugBuild && !debugTokenFromIntent) {
                return VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED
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
            "La validación de seguridad de Firebase App Check no está configurada correctamente en esta compilación. Actualiza a la versión oficial de VIBEATS."
        VibeAiErrorCategory.APP_CHECK_DEBUG_UNREGISTERED ->
            "Esta compilación de depuración (debug) no tiene un token de App Check autorizado en este teléfono. Instala la versión oficial de lanzamiento (`VIBEATS-v17.1.0.apk`) o registra el token de depuración en Firebase."
        VibeAiErrorCategory.APP_CHECK_INVALID_TOKEN ->
            if (isDebugBuild) {
                "Firebase rechazó el token de App Check de esta compilación debug. Usa el APK oficial de lanzamiento (`VIBEATS-v17.1.0.apk`) o verifica que la fecha/hora del teléfono sea automática."
            } else {
                "Firebase rechazó la validación de seguridad de App Check incluso tras renovar el token. Comprueba que la fecha y hora del dispositivo estén en modo automático, que Google Play Services esté actualizado y que tengas conexión estable."
            }
        VibeAiErrorCategory.APP_CHECK_ATTESTATION_FAILED ->
            "No se pudo completar la verificación de seguridad (App Check / reCAPTCHA) para Gemini. Verifica tu conexión, Google Play Services y la fecha/hora automática del dispositivo."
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
        forceTokenRefresh: Boolean = true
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

        // 4. App Check provider config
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
                "Variante debug sin token por Intent (requiere registro manual en Firebase)"
            else -> "${status.providerName} listo"
        }
        checks.add(
            VibeAiDiagnosticCheck(
                id = "app_check_provider",
                label = "Proveedor App Check",
                level = providerCheckLevel,
                detail = providerDetail
            )
        )

        // 5. Live App Check token acquisition / refresh (token value is NEVER exposed or logged)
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
                    detail = tokenResult.sanitizedDetail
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
