package com.northfield.coatcrew.data.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.coatcrew.BuildConfig
import com.northfield.coatcrew.R
import com.northfield.coatcrew.domain.model.AiPrepAssessment
import com.northfield.coatcrew.domain.model.PaintBid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SyncAccountState(
    val isFirebaseConfigured: Boolean = false,
    val signedInUid: String? = null,
    val signedInEmail: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
    val statusNote: String? = null,
)

class CloudSyncRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val _syncState = MutableStateFlow(SyncAccountState())
    val syncState: StateFlow<SyncAccountState> = _syncState.asStateFlow()

    fun refreshAuthState() {
        val configured = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!configured) {
            _syncState.update {
                it.copy(
                    isFirebaseConfigured = false,
                    signedInUid = null,
                    signedInEmail = null,
                )
            }
            return
        }
        val auth = getTenantAuth()
        val user = auth?.currentUser
        _syncState.update {
            it.copy(
                isFirebaseConfigured = true,
                signedInUid = user?.uid,
                signedInEmail = user?.email ?: user?.displayName,
            )
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<String> = withContext(Dispatchers.IO) {
        val configured = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!configured) {
            return@withContext Result.failure(IllegalStateException("Firebase not provisioned in this build"))
        }
        val webClientId = runCatching {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName,
            )
            if (resId != 0) context.getString(resId) else ""
        }.getOrDefault("")

        if (webClientId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("OAuth client ID unavailable"))
        }

        return@withContext runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = withContext(Dispatchers.Main) {
                credentialManager.getCredential(activity, request)
            }
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val auth = getTenantAuth() ?: error("FirebaseAuth unavailable")
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val uid = authResult.user?.uid ?: error("Missing UID")
                refreshAuthState()
                uid
            } else {
                error("Unsupported credential type")
            }
        }
    }

    fun signOut() {
        getTenantAuth()?.signOut()
        refreshAuthState()
    }

    suspend fun syncBid(bid: PaintBid): Boolean = withContext(Dispatchers.IO) {
        val auth = getTenantAuth()
        val user = auth?.currentUser
        val db = getNamedFirestore()
        if (user == null || db == null) {
            _syncState.update { it.copy(statusNote = context.getString(R.string.msg_sync_local_fallback)) }
            return@withContext false
        }
        _syncState.update { it.copy(isSyncing = true) }
        return@withContext runCatching {
            val payload = mapOf(
                "id" to bid.id,
                "projectName" to bid.projectName,
                "clientName" to bid.clientName,
                "hourlyCrewRate" to bid.hourlyCrewRate,
                "overheadPercent" to bid.overheadPercent,
                "grossMarginPercent" to bid.grossMarginPercent,
                "updatedAtEpochMs" to bid.updatedAtEpochMs,
                "payloadJson" to json.encodeToString(bid),
            )
            db.collection("users")
                .document(user.uid)
                .collection("records")
                .document("painting_bids")
                .collection("items")
                .document(bid.id)
                .set(payload, SetOptions.merge())
                .await()

            db.collection("users")
                .document(user.uid)
                .collection("backups")
                .document("latest_bid")
                .set(payload, SetOptions.merge())
                .await()

            _syncState.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedEpochMs = System.currentTimeMillis(),
                    statusNote = context.getString(R.string.msg_sync_complete),
                )
            }
            true
        }.getOrElse {
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    statusNote = context.getString(R.string.msg_sync_local_fallback),
                )
            }
            false
        }
    }

    suspend fun recordAiAssessment(assessment: AiPrepAssessment) = withContext(Dispatchers.IO) {
        val user = getTenantAuth()?.currentUser ?: return@withContext
        val db = getNamedFirestore() ?: return@withContext
        runCatching {
            val docId = "ai_${System.currentTimeMillis()}"
            val payload = mapOf(
                "summary" to assessment.summary,
                "mode" to assessment.detectedMode.name,
                "substrate" to assessment.suggestedSubstrate.name,
                "prepTier" to assessment.suggestedPrepTier.name,
                "createdAtEpochMs" to System.currentTimeMillis(),
            )
            db.collection("users")
                .document(user.uid)
                .collection("ai_history")
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()
        }
    }

    private fun getTenantAuth(): FirebaseAuth? = runCatching {
        FirebaseAuth.getInstance().apply {
            setTenantId(BuildConfig.FIREBASE_TENANT_ID)
        }
    }.getOrNull()

    private fun getNamedFirestore(): FirebaseFirestore? = runCatching {
        FirebaseFirestore.getInstance(
            FirebaseApp.getInstance(),
            BuildConfig.FIRESTORE_DATABASE_ID,
        )
    }.getOrNull()
}
