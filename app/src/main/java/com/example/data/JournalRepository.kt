package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class JournalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        if (expectedUserId != null) {
            check(uid == expectedUserId) {
                "Signed-in user changed; refusing cross-user Firestore operation."
            }
        }
        return uid
    }

    fun observeEntries(userId: String): Flow<List<DiaryEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/entries"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("entries")
                .orderBy("entryDate", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DiaryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<DiaryEntry> { it.entryDate }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users")
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(
        userId: String,
        displayName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Journal Writer" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "journalTitle" to "DairyLog",
                    "dailyGoalWords" to 150L,
                    "fontStyle" to JournalFontStyle.EDITORIAL.name,
                    "fontScale" to JournalFontScale.MEDIUM.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        journalTitle: String,
        dailyGoalWords: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim().ifBlank { "Journal Writer" }.take(80)
            val cleanTitle = journalTitle.trim()
            require(cleanTitle.length in 1..60) { "Journal title must be between 1 and 60 characters." }
            val boundedGoal = dailyGoalWords.coerceIn(50L, 5000L)

            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "journalTitle" to cleanTitle,
                        "dailyGoalWords" to boundedGoal,
                        "fontStyle" to JournalFontStyle.EDITORIAL.name,
                        "fontScale" to JournalFontScale.MEDIUM.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "journalTitle" to cleanTitle,
                        "dailyGoalWords" to boundedGoal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountProfile(
        userId: String,
        displayName: String,
        bio: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Display name must be between 1 and 80 characters." }
            val cleanBio = bio.trim()
            require(cleanBio.length <= 160) { "Bio must be 160 characters or fewer." }

            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = buildMap<String, Any?> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    if (cleanBio.isNotEmpty()) put("bio", cleanBio)
                    put("journalTitle", "DairyLog")
                    put("dailyGoalWords", 150L)
                    put("fontStyle", JournalFontStyle.EDITORIAL.name)
                    put("fontScale", JournalFontScale.MEDIUM.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "bio" to cleanBio,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFontSettings(
        userId: String,
        fontStyle: JournalFontStyle,
        fontScale: JournalFontScale
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName?.trim()?.ifBlank { "Journal Writer" }?.take(80) ?: "Journal Writer"),
                        "journalTitle" to "DairyLog",
                        "dailyGoalWords" to 150L,
                        "fontStyle" to fontStyle.name,
                        "fontScale" to fontScale.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fontStyle" to fontStyle.name,
                        "fontScale" to fontScale.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createEntry(
        userId: String,
        title: String,
        content: String,
        mood: MoodType,
        weather: WeatherType,
        tags: List<String>,
        entryDate: String,
        favorite: Boolean,
        gratitude: String
    ): Result<String> {
        var docPath = "users/$userId/entries"
        return try {
            val uid = requireUserId(userId)
            val validated = validateEntryFields(
                title = title,
                content = content,
                tags = tags,
                entryDate = entryDate,
                gratitude = gratitude
            )
            val docRef = db.collection("users")
                .document(uid)
                .collection("entries")
                .document()
            docPath = docRef.path

            val payload = buildMap<String, Any?> {
                put("userId", uid)
                put("title", validated.title)
                put("content", validated.content)
                put("mood", mood.name)
                put("weather", weather.name)
                put("tags", validated.tags)
                put("entryDate", validated.entryDate)
                put("favorite", favorite)
                if (validated.gratitude.isNotEmpty()) {
                    put("gratitude", validated.gratitude)
                }
                put("wordCount", validated.wordCount)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEntry(
        userId: String,
        entryId: String,
        title: String,
        content: String,
        mood: MoodType,
        weather: WeatherType,
        tags: List<String>,
        entryDate: String,
        favorite: Boolean,
        gratitude: String
    ): Result<Unit> {
        val docPath = "users/$userId/entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID must not be blank." }
            val validated = validateEntryFields(
                title = title,
                content = content,
                tags = tags,
                entryDate = entryDate,
                gratitude = gratitude
            )
            val docRef = db.collection("users")
                .document(uid)
                .collection("entries")
                .document(entryId)

            val payload = mapOf(
                "title" to validated.title,
                "content" to validated.content,
                "mood" to mood.name,
                "weather" to weather.name,
                "tags" to validated.tags,
                "entryDate" to validated.entryDate,
                "favorite" to favorite,
                "gratitude" to validated.gratitude,
                "wordCount" to validated.wordCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(
        userId: String,
        entryId: String,
        favorite: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("entries")
                .document(entryId)
                .update(
                    mapOf(
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID must not be blank." }
            db.collection("users")
                .document(uid)
                .collection("entries")
                .document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private data class ValidatedEntryPayload(
        val title: String,
        val content: String,
        val tags: List<String>,
        val entryDate: String,
        val gratitude: String,
        val wordCount: Long
    )

    private fun validateEntryFields(
        title: String,
        content: String,
        tags: List<String>,
        entryDate: String,
        gratitude: String
    ): ValidatedEntryPayload {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        val cleanGratitude = gratitude.trim()
        require(cleanTitle.length in 1..120) { "Title must be between 1 and 120 characters." }
        require(cleanContent.length in 1..10000) { "Content must be between 1 and 10,000 characters." }
        require(cleanGratitude.length <= 300) { "Gratitude note must be 300 characters or fewer." }
        require(ISO_DATE_REGEX.matches(entryDate)) { "Entry date must follow YYYY-MM-DD format." }

        val cleanTags = tags
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.take(30) }
            .distinct()
            .take(10)

        val wordCount = JournalDateUtils.countWords(cleanContent).coerceIn(0L, 50000L)
        return ValidatedEntryPayload(
            title = cleanTitle,
            content = cleanContent,
            tags = cleanTags,
            entryDate = entryDate,
            gratitude = cleanGratitude,
            wordCount = wordCount
        )
    }

    private companion object {
        val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
