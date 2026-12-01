package io.appfactory.splitledger.data.repository

import io.appfactory.splitledger.domain.export.LedgerBackupPayload
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

suspend fun LedgerRepository.buildBackupJson(): String {
    val payload = buildBackupPayload()
    return LedgerExportEngine.encodeBackupJson(payload)
}

suspend fun LedgerRepository.buildCompactBackupJson(): String {
    val payload = buildBackupPayload()
    return LedgerExportEngine.encodeCompactBackupJson(payload)
}

private suspend fun LedgerRepository.buildBackupPayload(): LedgerBackupPayload {
    val snap = snapshotFlow.first()
    return LedgerBackupPayload(
        exportedAtMs = System.currentTimeMillis(),
        defaultCurrency = snap.settings.defaultCurrency,
        groups = snap.groups,
        members = snap.members,
        expenses = snap.expenses,
        settlements = snap.settlements,
        budgets = snap.budgets,
        customRates = snap.customRates,
    )
}

suspend fun LedgerRepository.clearTransientCaches(): CacheClearSummary = withContext(Dispatchers.IO) {
    var count = 0
    var bytes = 0L
    listOf(File(context.cacheDir, "exports"), File(context.cacheDir, "shared")).forEach { dir ->
        if (dir.exists()) {
            dir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    val size = file.length()
                    if (file.delete()) {
                        count++
                        bytes += size
                    }
                }
            }
        }
    }
    context.cacheDir.listFiles()?.forEach { file ->
        if (file.isFile && file.name.startsWith("cam-")) {
            val size = file.length()
            if (file.delete()) {
                count++
                bytes += size
            }
        }
    }
    CacheClearSummary(deletedFiles = count, freedBytes = bytes)
}
