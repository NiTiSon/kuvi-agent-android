package nitis.kuvi.agent.wakeword

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.content.Context
import java.nio.FloatBuffer
import java.nio.LongBuffer

class WakeWordModel(context: Context, assetPath: String = MODEL_ASSET_PATH) : AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val floatStates = LinkedHashMap<String, FloatState>()
    private val longStates = LinkedHashMap<String, LongState>()
    private var warmFloatStates: Map<String, FloatArray> = emptyMap()
    private var warmLongStates: Map<String, LongArray> = emptyMap()

    init {
        val modelBytes = context.applicationContext.assets.open(assetPath).use { it.readBytes() }
        val options = OrtSession.SessionOptions()
        session = try {
            options.setIntraOpNumThreads(1)
            options.setInterOpNumThreads(1)
            try {
                options.addConfigEntry("mlas.disable_kleidiai", "1")
            } catch (_: Exception) {
                // Older ONNX Runtime builds do not expose this option.
            }
            environment.createSession(modelBytes, options)
        } finally {
            options.close()
        }

        try {
            configureState()
            warmUp()
        } catch (error: Throwable) {
            session.close()
            throw error
        }
    }

    @Synchronized
    fun feed(chunk: FloatArray): Float {
        require(chunk.size == CHUNK_SIZE) { "Expected $CHUNK_SIZE samples, got ${chunk.size}" }
        return step(chunk)
    }

    @Synchronized
    fun reset() {
        for ((name, state) in floatStates) {
            warmFloatStates[name]?.copyInto(state.values)
        }
        for ((name, state) in longStates) {
            warmLongStates[name]?.copyInto(state.values)
        }
    }

    @Synchronized
    override fun close() {
        session.close()
    }

    private fun configureState() {
        val inputs = session.inputInfo
        val outputs = session.outputInfo

        val chunkInfo = inputs[CHUNK_INPUT]?.info as? TensorInfo
            ?: error("Wake-word model has no '$CHUNK_INPUT' input")
        require(chunkInfo.type == OnnxJavaType.FLOAT) {
            "Wake-word chunk input must be float32, got ${chunkInfo.type}"
        }
        require(chunkInfo.shape.contentEquals(CHUNK_SHAPE)) {
            "Unsupported wake-word chunk shape: ${chunkInfo.shape.contentToString()}"
        }

        val scoreInfo = outputs[SCORE_OUTPUT]?.info as? TensorInfo
            ?: error("Wake-word model has no '$SCORE_OUTPUT' output")
        require(scoreInfo.type == OnnxJavaType.FLOAT) {
            "Wake-word score output must be float32, got ${scoreInfo.type}"
        }

        for ((name, node) in inputs) {
            if (name == CHUNK_INPUT) continue
            val info = node.info as? TensorInfo ?: error("Unsupported input '$name'")
            require(outputs.containsKey("${name}$STATE_OUTPUT_SUFFIX")) {
                "Wake-word model has no state output for '$name'"
            }
            require(info.shape.all { it > 0 }) { "Dynamic state shape for '$name' is not supported" }
            require(info.numElements <= Int.MAX_VALUE) { "State '$name' is too large" }
            val elementCount = info.numElements.toInt()
            val shape = info.shape.copyOf()
            when (info.type) {
                OnnxJavaType.FLOAT -> floatStates[name] = FloatState(shape, FloatArray(elementCount))
                OnnxJavaType.INT64 -> longStates[name] = LongState(shape, LongArray(elementCount))
                else -> error("Unsupported state type ${info.type} for '$name'")
            }
        }
        check(floatStates.isNotEmpty() || longStates.isNotEmpty()) {
            "Wake-word model has no state inputs"
        }
    }

    private fun warmUp() {
        val silence = FloatArray(CHUNK_SIZE)
        repeat(WARMUP_FRAMES) { step(silence) }
        warmFloatStates = floatStates.mapValues { it.value.values.copyOf() }
        warmLongStates = longStates.mapValues { it.value.values.copyOf() }
        reset()
    }

    private fun step(chunk: FloatArray): Float {
        val inputs = HashMap<String, OnnxTensor>(1 + floatStates.size + longStates.size)
        try {
            inputs[CHUNK_INPUT] = OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(chunk),
                CHUNK_SHAPE,
            )
            for ((name, state) in floatStates) {
                inputs[name] = OnnxTensor.createTensor(
                    environment,
                    FloatBuffer.wrap(state.values),
                    state.shape,
                )
            }
            for ((name, state) in longStates) {
                inputs[name] = OnnxTensor.createTensor(
                    environment,
                    LongBuffer.wrap(state.values),
                    state.shape,
                )
            }

            session.run(inputs).use { result ->
                val scoreTensor = result.get(SCORE_OUTPUT).orElse(null) as? OnnxTensor
                    ?: error("Wake-word model returned no score")
                val score = scoreTensor.floatBuffer.get(0)

                for ((name, state) in floatStates) {
                    val output = result.get("$name$STATE_OUTPUT_SUFFIX").orElse(null) as? OnnxTensor
                        ?: error("Wake-word model returned no state '$name'")
                    output.floatBuffer.get(state.values, 0, state.values.size)
                }
                for ((name, state) in longStates) {
                    val output = result.get("$name$STATE_OUTPUT_SUFFIX").orElse(null) as? OnnxTensor
                        ?: error("Wake-word model returned no state '$name'")
                    output.longBuffer.get(state.values, 0, state.values.size)
                }
                return score
            }
        } finally {
            inputs.values.forEach { it.close() }
        }
    }

    private class FloatState(val shape: LongArray, val values: FloatArray)
    private class LongState(val shape: LongArray, val values: LongArray)

    companion object {
        const val MODEL_ASSET_PATH = "wakeword/kuvi.onnx"
        const val SAMPLE_RATE = 16_000
        const val CHUNK_SIZE = 1_280
        private const val WARMUP_FRAMES = 25
        private const val CHUNK_INPUT = "chunk"
        private const val SCORE_OUTPUT = "score"
        private const val STATE_OUTPUT_SUFFIX = "_out"
        private val CHUNK_SHAPE = longArrayOf(1, CHUNK_SIZE.toLong())
    }
}
