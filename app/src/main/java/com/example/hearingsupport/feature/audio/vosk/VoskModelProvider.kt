package com.example.hearingsupport.feature.audio.vosk

import android.content.Context
import kotlinx.coroutines.suspendCancellableCoroutine
import org.vosk.Model
import org.vosk.android.StorageService
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class VoskModelProvider(
    private val context: Context,
    private val assetsFolderName: String = "vosk-model-small-ru-0.22"
) {
    @Volatile private var model: Model? = null

    suspend fun getOrLoad(): Model {
        val cached = model
        if (cached != null) return cached

        val loaded = suspendCancellableCoroutine<Model> { cont ->
            StorageService.unpack(
                context,
                assetsFolderName,
                "vosk",
                { m ->
                    model = m
                    if (cont.isActive) cont.resume(m)
                },
                { e ->
                    if (cont.isActive) cont.resumeWithException(e)
                }
            )
        }
        return loaded
    }
}