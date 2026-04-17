package com.example.hearingsupport.feature.audio.yamnet

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.Interpreter
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YamnetModelProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var interpreter: Interpreter? = null
    private var modelBytes: ByteArray? = null
    private var modelBuffer: ByteBuffer? = null
    private var labels: List<String>? = null

    @Synchronized
    fun getOrLoad(): Interpreter {
        interpreter?.let { return it }

        val bytes = getModelBytes()
        val buffer = ByteBuffer
            .allocateDirect(bytes.size)
            .order(ByteOrder.nativeOrder())
            .apply {
                put(bytes)
                rewind()
            }

        modelBuffer = buffer

        return Interpreter(
            buffer,
            Interpreter.Options().apply {
                setNumThreads(2)
            }
        ).also { loaded ->
            interpreter = loaded
        }
    }

    @Synchronized
    fun getLabels(): List<String> {
        labels?.let { return it }

        return extractLabels(getModelBytes()).also { extracted ->
            labels = extracted
        }
    }

    private fun getModelBytes(): ByteArray {
        modelBytes?.let { return it }

        return context.assets.open(MODEL_ASSET_NAME).use { stream ->
            stream.readBytes()
        }.also { bytes ->
            modelBytes = bytes
        }
    }

    private fun extractLabels(bytes: ByteArray): List<String> {
        val zipStart = findZipStart(bytes)
        if (zipStart < 0) {
            return emptyList()
        }

        ZipInputStream(ByteArrayInputStream(bytes, zipStart, bytes.size - zipStart)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == LABELS_ENTRY_NAME) {
                    return zip
                        .bufferedReader()
                        .readLines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                }
            }
        }

        return emptyList()
    }

    private fun findZipStart(bytes: ByteArray): Int {
        val signature = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

        for (index in bytes.size - signature.size downTo 0) {
            var matches = true
            for (offset in signature.indices) {
                if (bytes[index + offset] != signature[offset]) {
                    matches = false
                    break
                }
            }
            if (matches) {
                return index
            }
        }

        return -1
    }

    private companion object {
        const val MODEL_ASSET_NAME = "yamnet.tflite"
        const val LABELS_ENTRY_NAME = "yamnet_label_list.txt"
    }
}
