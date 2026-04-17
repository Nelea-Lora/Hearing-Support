package com.example.hearingsupport.feature.audio.yamnet

import org.tensorflow.lite.Interpreter
import javax.inject.Inject
import kotlin.math.min

data class YamnetPrediction(
    val label: String,
    val score: Float
)

class YamnetClassifier @Inject constructor(
    private val modelProvider: YamnetModelProvider
) {
    private val lock = Any()
    private var configuredWindowSize = -1
    private var inputRank = 1
    private var outputIsBatched = false
    private var outputPatchCount = 1
    private var outputClassCount = 0

    fun classify(window: FloatArray): List<YamnetPrediction> {
        synchronized(lock) {
            val interpreter = modelProvider.getOrLoad()
            configureInterpreter(interpreter, window.size)

            val scoresBuffer: Any = if (outputIsBatched) {
                Array(outputPatchCount) { FloatArray(outputClassCount) }
            } else {
                FloatArray(outputClassCount)
            }

            val input: Any = if (inputRank == 2) arrayOf(window) else window
            interpreter.runForMultipleInputsOutputs(
                arrayOf(input),
                mutableMapOf(0 to scoresBuffer)
            )

            val aggregatedScores = aggregateScores(scoresBuffer)
            val labels = modelProvider.getLabels()
            val limit = min(labels.size, aggregatedScores.size)

            return buildList(limit) {
                for (index in 0 until limit) {
                    add(
                        YamnetPrediction(
                            label = labels[index],
                            score = aggregatedScores[index]
                        )
                    )
                }
            }.sortedByDescending { it.score }
        }
    }

    private fun configureInterpreter(interpreter: Interpreter, windowSize: Int) {
        if (configuredWindowSize == windowSize) {
            return
        }

        inputRank = interpreter.getInputTensor(0).shape().size

        val resizedShape = if (inputRank == 2) {
            intArrayOf(1, windowSize)
        } else {
            intArrayOf(windowSize)
        }

        interpreter.resizeInput(0, resizedShape)
        interpreter.allocateTensors()

        val scoresShape = interpreter.getOutputTensor(0).shape()
        outputIsBatched = scoresShape.size == 2
        outputPatchCount = if (outputIsBatched) scoresShape[0] else 1
        outputClassCount = if (outputIsBatched) scoresShape[1] else scoresShape[0]
        configuredWindowSize = windowSize
    }

    private fun aggregateScores(scoresBuffer: Any): FloatArray {
        return when (scoresBuffer) {
            is FloatArray -> scoresBuffer
            is Array<*> -> {
                val aggregated = FloatArray(outputClassCount)
                scoresBuffer.forEach { row ->
                    val patchScores = row as? FloatArray ?: return@forEach
                    for (index in 0 until min(aggregated.size, patchScores.size)) {
                        aggregated[index] = maxOf(aggregated[index], patchScores[index])
                    }
                }
                aggregated
            }
            else -> FloatArray(0)
        }
    }
}
