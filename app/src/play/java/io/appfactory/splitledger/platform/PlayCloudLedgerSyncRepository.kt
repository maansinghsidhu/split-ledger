package io.appfactory.splitledger.platform

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.splitledger.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Play flavor snapshot sync repository:
 * Uses Firebase Firestore when FirebaseApp is initialized and signed in with a live Google user,
 * and falls back cleanly to local preview snapshot storage when `google-services.json` is absent.
 */
class PlayCloudLedgerSyncRepository(
    private val context: Context,
) : CloudLedgerSyncRepository {
    override suspend fun syncSnapshot(
        authState: AuthState,
        backupJson: String,
        expenseCount: Int,
        groupCount: Int,
    ): Result<SyncSnapshotResult> = withContext(Dispatchers.IO) {
        runCatching {
            val signedIn = authState as? AuthState.SignedIn
            val now = System.currentTimeMillis()
            val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            val isRobolectricHost = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

            if (!isRobolectricHost && hasFirebase && signedIn != null && !signedIn.user.isPreviewMode) {
                val doc =
                    mapOf(
                        "updatedAtMs" to now,
                        "expenseCount" to expenseCount,
                        "groupCount" to groupCount,
                        "payloadJson" to backupJson,
                    )
                withTimeoutOrNull(10_000L) {
                    awaitFirestoreSet(
                        uid = signedIn.user.id,
                        payload = doc,
                    )
                } ?: error("Firestore snapshot sync timed out")
                SyncSnapshotResult(
                    syncedAtMs = now,
                    summary = "Synced $expenseCount expenses & $groupCount group(s) to Firebase",
                    destinationLabel = "Firebase Firestore (${signedIn.user.email})",
                )
            } else {
                val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
                val previewFile = File(dir, "play-preview-snapshot.json")
                previewFile.writeText(backupJson)
                val label =
                    if (signedIn != null) {
                        "Local OAuth Preview (${signedIn.user.email})"
                    } else {
                        "Local Snapshot"
                    }
                SyncSnapshotResult(
                    syncedAtMs = now,
                    summary = "Preview synced $expenseCount expenses & $groupCount group(s)",
                    destinationLabel = label,
                )
            }
        }
    }

    private suspend fun awaitFirestoreSet(
        uid: String,
        payload: Map<String, Any>,
    ) = suspendCancellableCoroutine<Unit> { cont ->
        val databaseId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        val firestore =
            if (databaseId.isNotEmpty()) {
                FirebaseFirestore.getInstance(FirebaseApp.getInstance(), databaseId)
            } else {
                FirebaseFirestore.getInstance()
            }
        firestore
            .collection("splitledger_backups")
            .document(uid)
            .set(payload)
            .addOnSuccessListener {
                if (cont.isActive) cont.resume(Unit)
            }
            .addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
            .addOnCanceledListener {
                if (cont.isActive) cont.cancel()
            }
    }
}
