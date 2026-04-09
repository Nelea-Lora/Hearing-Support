package com.example.hearingsupport.data.maintenance

import android.content.Context
import android.util.Log
import com.example.hearingsupport.data.local.datastore.MaintenanceStore
import com.example.hearingsupport.data.local.db.HearingTestDao
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Singleton
class LocalDataCleanupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val maintenanceStore: MaintenanceStore,
    private val hearingTestDao: HearingTestDao
) {

    suspend fun runIfDue() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val lastCleanupAt = maintenanceStore.lastLocalCleanupAt.first()
        if (lastCleanupAt != null && now - lastCleanupAt < CLEANUP_INTERVAL_MS) {
            return@withContext
        }

        val deletedTests = pruneHearingTests(now)
        val deletedOrphanThresholds = hearingTestDao.deleteOrphanThresholds()
        val clearedCacheBytes = clearStaleCache(now)

        maintenanceStore.setLastLocalCleanupAt(now)
        Log.i(
            TAG,
            "Local cleanup finished: deletedTests=$deletedTests orphanThresholds=$deletedOrphanThresholds clearedCacheBytes=$clearedCacheBytes"
        )
    }

    private suspend fun pruneHearingTests(now: Long): Int {
        val finishedBefore = now - TEST_RETENTION_MS
        var deletedTests = 0

        hearingTestDao.listUserIdsWithTests().forEach { userId ->
            deletedTests += hearingTestDao.pruneTests(
                userId = userId,
                keepCount = MAX_TESTS_PER_USER,
                finishedBefore = finishedBefore
            )
        }

        return deletedTests
    }

    private fun clearStaleCache(now: Long): Long {
        return listOfNotNull(context.cacheDir, context.externalCacheDir)
            .distinctBy { it.absolutePath }
            .sumOf { trimCacheDirectory(it, now) }
    }

    private fun trimCacheDirectory(root: File, now: Long): Long {
        if (!root.exists()) {
            return 0L
        }

        var clearedBytes = 0L
        val expirationTime = now - CACHE_FILE_MAX_AGE_MS

        root.walkBottomUp()
            .filter { it.isFile && it.lastModified() in 1 until expirationTime }
            .forEach { file ->
                clearedBytes += deleteFile(file)
                deleteEmptyParents(root, file.parentFile)
            }

        val remainingFiles = root.walkTopDown().filter { it.isFile }.toList()
        var remainingBytes = remainingFiles.sumOf { it.length() }
        if (remainingBytes <= CACHE_MAX_BYTES) {
            return clearedBytes
        }

        remainingFiles
            .sortedBy { it.lastModified() }
            .forEach { file ->
                if (remainingBytes <= CACHE_TARGET_BYTES) {
                    return@forEach
                }

                val freed = deleteFile(file)
                if (freed > 0L) {
                    remainingBytes -= freed
                    clearedBytes += freed
                    deleteEmptyParents(root, file.parentFile)
                }
            }

        return clearedBytes
    }

    private fun deleteFile(file: File): Long {
        val size = file.length()
        return if (file.exists() && file.delete()) size else 0L
    }

    private fun deleteEmptyParents(root: File, start: File?) {
        var current = start
        while (
            current != null &&
            current.exists() &&
            current != root &&
            current.isDirectory &&
            current.listFiles().isNullOrEmpty()
        ) {
            val parent = current.parentFile
            if (!current.delete()) {
                break
            }
            current = parent
        }
    }

    private companion object {
        const val TAG = "LOCAL_DATA_CLEANUP"
        const val CLEANUP_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val TEST_RETENTION_MS = 180L * 24L * 60L * 60L * 1000L
        const val CACHE_FILE_MAX_AGE_MS = 7L * 24L * 60L * 60L * 1000L
        const val MAX_TESTS_PER_USER = 30
        const val CACHE_MAX_BYTES = 64L * 1024L * 1024L
        const val CACHE_TARGET_BYTES = 32L * 1024L * 1024L
    }
}
