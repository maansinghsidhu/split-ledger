package io.appfactory.splitledger.platform

data class SyncSnapshotResult(
    val syncedAtMs: Long,
    val summary: String,
    val destinationLabel: String,
)

/**
 * Optional ledger snapshot sync contract.
 * FOSS writes deterministic offline snapshots locally; Play syncs to Firebase Firestore when configured.
 */
interface CloudLedgerSyncRepository {
    suspend fun syncSnapshot(
        authState: AuthState,
        backupJson: String,
        expenseCount: Int,
        groupCount: Int,
    ): Result<SyncSnapshotResult>

    suspend fun deleteCloudBackup(uid: String): Result<Unit>
}
