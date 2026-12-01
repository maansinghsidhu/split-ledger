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
 * Play flavor snapshot sync repository strictly bound to `BuildConfig.FIRESTORE_DATABASE_ID` (`split-ledger`).
 * Never falls back to `(default)` Firestore database. Uses local preview snapshot file when
 * `google-services.json` is absent in public CI or unprovisioned builds.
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
                validateFirestoreBounds(backupJson, expenseCount, groupCount)
                val doc =
                    mapOf(
                        "updatedAtMs" to now,
                        "expenseCount" to expenseCount,
                        "groupCount" to groupCount,
                        "payloadJson" to backupJson,
                    )
                withTimeoutOrNull(TIMEOUT_MS) {
                    awaitFirestoreSet(uid = signedIn.user.id, payload = doc)
                } ?: error("Cloud sync timed out. Please try again.")
                SyncSnapshotResult(
                    syncedAtMs = now,
                    summary = "Synced $expenseCount expenses & $groupCount group(s) to cloud",
                    destinationLabel = "Cloud Backup (${signedIn.user.email})",
                )
            } else {
                val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
                val previewFile = File(dir, PREVIEW_FILE_NAME)
                previewFile.writeText(backupJson)
                val label =
                    if (signedIn != null) {
                        "Local Preview (${signedIn.user.email})"
                    } else {
                        "Local Snapshot"
                    }
                SyncSnapshotResult(
                    syncedAtMs = now,
                    summary = "Saved $expenseCount expenses & $groupCount group(s) locally",
                    destinationLabel = label,
                )
            }
        }
    }

    override suspend fun deleteCloudBackup(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val previewFile = File(File(context.filesDir, "snapshots"), PREVIEW_FILE_NAME)
            if (previewFile.exists()) previewFile.delete()

            val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            val isRobolectricHost = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
            if (!isRobolectricHost && hasFirebase && uid.isNotBlank() && !uid.startsWith("preview-")) {
                withTimeoutOrNull(TIMEOUT_MS) {
                    awaitFirestoreDelete(uid)
                } ?: error("Could not delete cloud backup before timeout.")
            }
            Unit
        }
    }

    private fun validateFirestoreBounds(
        backupJson: String,
        expenseCount: Int,
        groupCount: Int,
    ) {
        require(expenseCount in 0..MAX_EXPENSE_COUNT) {
            "Expense count exceeds cloud sync limit."
        }
        require(groupCount in 0..MAX_GROUP_COUNT) {
            "Group count exceeds cloud sync limit."
        }
        val byteSize = backupJson.toByteArray(Charsets.UTF_8).size
        require(byteSize <= MAX_PAYLOAD_BYTES) {
            "Ledger snapshot exceeds the 512 KB cloud sync limit. Export a local JSON backup instead."
        }
    }

    private fun isolatedFirestore(): FirebaseFirestore {
        val databaseId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        require(databaseId.isNotEmpty()) { "Named Firestore database ID must not be blank." }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), databaseId)
    }

    private suspend fun awaitFirestoreSet(
        uid: String,
        payload: Map<String, Any>,
    ) = suspendCancellableCoroutine<Unit> { cont ->
        isolatedFirestore()
            .collection(COLLECTION_BACKUPS)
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

    private suspend fun awaitFirestoreDelete(uid: String) = suspendCancellableCoroutine<Unit> { cont ->
        isolatedFirestore()
            .collection(COLLECTION_BACKUPS)
            .document(uid)
            .delete()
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

    private companion object {
        const val COLLECTION_BACKUPS = "splitledger_backups"
        const val PREVIEW_FILE_NAME = "play-preview-snapshot.json"
        const val MAX_PAYLOAD_BYTES = 524_288
        const val MAX_EXPENSE_COUNT = 100_000
        const val MAX_GROUP_COUNT = 10_000
        const val TIMEOUT_MS = 10_000L
    }
}
