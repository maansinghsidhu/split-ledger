package io.appfactory.splitledger.platform

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline local JSON snapshot writer for FOSS builds (zero network / cloud dependency).
 */
class FossCloudLedgerSyncRepository(
    private val context: Context,
) : CloudLedgerSyncRepository {
    override suspend fun syncSnapshot(
        authState: AuthState,
        backupJson: String,
        expenseCount: Int,
        groupCount: Int,
    ): Result<SyncSnapshotResult> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
            val outFile = File(dir, SNAPSHOT_FILE_NAME)
            outFile.writeText(backupJson)
            val now = System.currentTimeMillis()
            SyncSnapshotResult(
                syncedAtMs = now,
                summary = "Saved $expenseCount expenses across $groupCount ledger(s) locally",
                destinationLabel = outFile.name,
            )
        }
    }

    override suspend fun deleteCloudBackup(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(File(context.filesDir, "snapshots"), SNAPSHOT_FILE_NAME)
            if (outFile.exists()) outFile.delete()
            Unit
        }
    }

    private companion object {
        const val SNAPSHOT_FILE_NAME = "splitledger-latest-snapshot.json"
    }
}
