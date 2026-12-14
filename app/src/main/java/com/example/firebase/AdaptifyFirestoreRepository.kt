package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.local.dao.RoutineWithDetails
import com.example.data.local.entity.UserProfileEntity
import com.example.data.preferences.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class AdaptifyFirestoreRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing cloud sync.")
    }

    suspend fun syncWorkspaceToCloud(
        displayName: String,
        email: String?,
        profile: UserProfileEntity?,
        preferences: UserPreferences,
        routines: List<RoutineWithDetails>
    ): Result<Unit> {
        var currentPath = "users/${Firebase.auth.currentUser?.uid ?: "unauthenticated"}"
        var currentOp = OperationType.WRITE
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            currentOp = OperationType.GET
            val userSnapshot = userRef.get().await()

            if (userSnapshot.exists()) {
                currentOp = OperationType.UPDATE
                userRef.update(
                    CloudMapper.toUserMutableMap(
                        displayName = displayName,
                        email = email,
                        profile = profile,
                        prefs = preferences
                    )
                ).await()
            } else {
                currentOp = OperationType.CREATE
                userRef.set(
                    CloudMapper.toUserCreateMap(
                        uid = uid,
                        displayName = displayName,
                        email = email,
                        profile = profile,
                        prefs = preferences
                    )
                ).await()
            }

            // Sync routines subcollection (scoped under /users/{uid}/routines)
            val routinesCollection = userRef.collection("routines")
            currentPath = routinesCollection.path
            currentOp = OperationType.LIST
            val existingRoutineDocs = routinesCollection.get().await().documents
            val existingRoutineIds = existingRoutineDocs.map { it.id }.toSet()

            val targetRoutineIds = mutableSetOf<String>()
            for ((idx, routine) in routines.withIndex()) {
                val docId = sanitizeFirestoreDocId("routine_${routine.routine.id}", "routine_$idx")
                targetRoutineIds += docId
                val docRef = routinesCollection.document(docId)
                currentPath = docRef.path
                if (docId in existingRoutineIds) {
                    currentOp = OperationType.UPDATE
                    docRef.update(CloudMapper.toRoutineMutableMap(routine)).await()
                } else {
                    currentOp = OperationType.CREATE
                    docRef.set(CloudMapper.toRoutineCreateMap(uid, routine)).await()
                }
            }

            // Delete routines that were removed locally
            for (staleId in existingRoutineIds - targetRoutineIds) {
                val staleRef = routinesCollection.document(staleId)
                currentPath = staleRef.path
                currentOp = OperationType.DELETE
                staleRef.delete().await()
            }

            // Sync lifeRules subcollection (scoped under /users/{uid}/lifeRules)
            val rulesCollection = userRef.collection("lifeRules")
            currentPath = rulesCollection.path
            currentOp = OperationType.LIST
            val existingRuleIds = rulesCollection.get().await().documents.map { it.id }.toSet()
            val targetRuleIds = mutableSetOf<String>()
            for ((idx, rule) in preferences.lifeRules.withIndex()) {
                val docId = sanitizeFirestoreDocId(rule.id, "rule_$idx")
                targetRuleIds += docId
                val docRef = rulesCollection.document(docId)
                currentPath = docRef.path
                if (docId in existingRuleIds) {
                    currentOp = OperationType.UPDATE
                    docRef.update(CloudMapper.toLifeRuleUpdateMap(rule)).await()
                } else {
                    currentOp = OperationType.CREATE
                    docRef.set(CloudMapper.toLifeRuleCreateMap(uid, rule)).await()
                }
            }
            for (staleId in existingRuleIds - targetRuleIds) {
                val staleRef = rulesCollection.document(staleId)
                currentPath = staleRef.path
                currentOp = OperationType.DELETE
                staleRef.delete().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun fetchWorkspaceFromCloud(existingLocalPrefs: UserPreferences): Result<CloudWorkspacePull?> {
        var currentPath = "users/${Firebase.auth.currentUser?.uid ?: "unauthenticated"}"
        var currentOp = OperationType.GET
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            currentOp = OperationType.GET
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                return Result.success(null)
            }
            val userDoc = userSnap.toObject(
                CloudUserDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.success(null)

            val routinesRef = userRef.collection("routines")
            currentPath = routinesRef.path
            currentOp = OperationType.LIST
            val routineDocs = routinesRef.get().await().toObjects(
                CloudRoutineDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val rulesRef = userRef.collection("lifeRules")
            currentPath = rulesRef.path
            currentOp = OperationType.LIST
            val ruleDocs = rulesRef.get().await().toObjects(
                CloudLifeRuleDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            Result.success(
                CloudMapper.fromCloudDocs(
                    userDoc = userDoc,
                    routineDocs = routineDocs,
                    ruleDocs = ruleDocs,
                    existingLocalPrefs = existingLocalPrefs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserCloudData(): Result<Unit> {
        var currentPath = "users/${Firebase.auth.currentUser?.uid ?: "unauthenticated"}"
        var currentOp = OperationType.DELETE
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)

            val routinesCol = userRef.collection("routines")
            currentPath = routinesCol.path
            currentOp = OperationType.LIST
            val routineDocs = routinesCol.get().await().documents
            for (doc in routineDocs) {
                currentPath = doc.reference.path
                currentOp = OperationType.DELETE
                doc.reference.delete().await()
            }

            val rulesCol = userRef.collection("lifeRules")
            currentPath = rulesCol.path
            currentOp = OperationType.LIST
            val ruleDocs = rulesCol.get().await().documents
            for (doc in ruleDocs) {
                currentPath = doc.reference.path
                currentOp = OperationType.DELETE
                doc.reference.delete().await()
            }

            currentPath = userRef.path
            currentOp = OperationType.DELETE
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    private fun sanitizeFirestoreDocId(raw: String, fallback: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { fallback }
    }
}
