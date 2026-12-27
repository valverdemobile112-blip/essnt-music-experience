package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val displayName: String = "",
    val email: String = "",
    val favoriteGenres: List<String> = emptyList(),
    val favoriteArtists: List<String> = emptyList(),
    val avatarStyle: String = "monogram",
    val avatarGradientIndex: Long = 0L,
    val avatarIconKey: String = "music",
    val avatarPhotoUrl: String? = null,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSavedTrack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val title: String = "",
    val channelTitle: String = "",
    val thumbnailUrl: String? = null,
    val url: String = "",
    val bucket: String = "liked",
    val playedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserPlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val owner: String = "",
    val trackIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RecoveredUserData(
    val profile: CloudUserProfile,
    val likedTracks: List<YouTubeTrack>,
    val historyTracks: List<YouTubeTrack>,
    val playlists: List<Playlist>
)

class CloudProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google antes de acceder a Firestore.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "item_${System.currentTimeMillis()}" }
    }

    fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuario autenticado distinto al solicitado." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots().map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        )
    }

    suspend fun fetchCurrentUserBundle(): Result<RecoveredUserData?> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            val profileRef = db.collection("users").document(uid)
            currentPath = profileRef.path
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                return Result.success(null)
            }
            val profile = profileSnap.toObject(
                CloudUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.success(null)

            val savedRef = profileRef.collection("saved_tracks")
            currentPath = savedRef.path
            val savedSnap = savedRef.get().await()
            val savedDocs = savedSnap.toObjects(
                CloudSavedTrack::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val liked = savedDocs
                .filter { it.bucket == "liked" }
                .sortedByDescending { it.playedAtMs }
                .map {
                    YouTubeTrack(
                        videoId = it.videoId,
                        title = it.title,
                        channelTitle = it.channelTitle,
                        thumbnailUrl = it.thumbnailUrl,
                        url = it.url
                    )
                }
            val history = savedDocs
                .filter { it.bucket == "history" }
                .sortedByDescending { it.playedAtMs }
                .map {
                    YouTubeTrack(
                        videoId = it.videoId,
                        title = it.title,
                        channelTitle = it.channelTitle,
                        thumbnailUrl = it.thumbnailUrl,
                        url = it.url
                    )
                }

            val playlistsRef = profileRef.collection("playlists")
            currentPath = playlistsRef.path
            val playlistsSnap = playlistsRef.get().await()
            val playlists = playlistsSnap.toObjects(
                CloudUserPlaylist::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { pl ->
                Playlist(
                    id = pl.id,
                    title = pl.title,
                    description = pl.description,
                    owner = pl.owner,
                    trackIds = pl.trackIds,
                    editorial = false
                )
            }

            Result.success(
                RecoveredUserData(
                    profile = profile,
                    likedTracks = liked,
                    historyTracks = history,
                    playlists = playlists
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, currentPath)
            Result.failure(e)
        }
    }

    suspend fun saveOrUpdateProfile(
        firstName: String,
        lastName: String,
        displayName: String,
        email: String,
        favoriteGenres: List<String>,
        favoriteArtists: List<String>,
        avatar: AvatarConfig,
        onboardingCompleted: Boolean
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val cleanFirst = firstName.trim().ifBlank { "Usuario" }.take(60)
            val cleanLast = lastName.trim().take(60)
            val cleanDisplay = displayName.trim().ifBlank {
                listOf(cleanFirst, cleanLast).filter { it.isNotBlank() }.joinToString(" ")
            }.take(120)
            val cleanEmail = email.trim().take(160)
            val cleanGenres = favoriteGenres.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
            val cleanArtists = favoriteArtists.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
            val allowedStyles = setOf("monogram", "wave", "vinyl", "prism", "pulse", "photo")
            val cleanStyle = avatar.style.takeIf { it in allowedStyles } ?: "monogram"
            val cleanGradient = avatar.gradientIndex.coerceIn(0, 11).toLong()
            val allowedIcons = setOf("music", "headphones", "bolt", "flame", "disc", "mic")
            val cleanIcon = avatar.iconKey.takeIf { it in allowedIcons } ?: "music"
            val cleanPhotoUrl = avatar.photoUri?.takeIf { it.isNotBlank() }?.take(500)

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "displayName" to cleanDisplay,
                    "email" to cleanEmail,
                    "favoriteGenres" to cleanGenres,
                    "favoriteArtists" to cleanArtists,
                    "avatarStyle" to cleanStyle,
                    "avatarGradientIndex" to cleanGradient,
                    "avatarIconKey" to cleanIcon,
                    "avatarPhotoUrl" to cleanPhotoUrl,
                    "onboardingCompleted" to onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "displayName" to cleanDisplay,
                    "email" to cleanEmail,
                    "favoriteGenres" to cleanGenres,
                    "favoriteArtists" to cleanArtists,
                    "avatarStyle" to cleanStyle,
                    "avatarGradientIndex" to cleanGradient,
                    "avatarIconKey" to cleanIcon,
                    "avatarPhotoUrl" to cleanPhotoUrl,
                    "onboardingCompleted" to onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSavedTrack(
        track: YouTubeTrack,
        bucket: String,
        playedAtMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        val cleanBucket = if (bucket == "history") "history" else "liked"
        val docId = sanitizeDocId("${cleanBucket}_${track.videoId}")
        var docPath = "users/saved_tracks/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("saved_tracks").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val thumb = track.thumbnailUrl?.takeIf { it.isNotBlank() }?.take(500)
            if (snap.exists()) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "title" to track.title.ifBlank { "Sin título" }.take(200),
                    "channelTitle" to track.channelTitle.take(150),
                    "thumbnailUrl" to thumb,
                    "url" to track.url.ifBlank { "https://www.youtube.com/watch?v=${track.videoId}" }.take(300),
                    "bucket" to cleanBucket,
                    "playedAtMs" to playedAtMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "videoId" to track.videoId.take(64),
                    "title" to track.title.ifBlank { "Sin título" }.take(200),
                    "channelTitle" to track.channelTitle.take(150),
                    "thumbnailUrl" to thumb,
                    "url" to track.url.ifBlank { "https://www.youtube.com/watch?v=${track.videoId}" }.take(300),
                    "bucket" to cleanBucket,
                    "playedAtMs" to playedAtMs.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeSavedTrack(videoId: String, bucket: String): Result<Unit> {
        val cleanBucket = if (bucket == "history") "history" else "liked"
        val docId = sanitizeDocId("${cleanBucket}_${videoId}")
        var docPath = "users/saved_tracks/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("saved_tracks").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertPlaylist(playlist: Playlist): Result<Unit> {
        val docId = sanitizeDocId(playlist.id)
        var docPath = "users/playlists/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("playlists").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val cleanTitle = playlist.title.ifBlank { "Mi playlist" }.take(100)
            val cleanDesc = playlist.description.take(300)
            val cleanOwner = playlist.owner.ifBlank { "Usuario" }.take(120)
            val cleanTrackIds = playlist.trackIds.take(100)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "owner" to cleanOwner,
                        "trackIds" to cleanTrackIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "owner" to cleanOwner,
                        "trackIds" to cleanTrackIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        val docId = sanitizeDocId(playlistId)
        var docPath = "users/playlists/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("playlists").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
