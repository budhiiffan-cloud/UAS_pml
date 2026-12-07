package iffan.budhi.uas_pml.data.remote.ai

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class LobsterClassificationResult(
    val label: String,
    val confidence: Float,
    val allScores: List<Pair<String, Float>>
)

/**
 * Klasifikasi kondisi & kesegaran lobster secara offline menggunakan model TensorFlow Lite (.tflite).
 */
class LobsterTfliteClassifier(private val context: Context) {

    private val inputSize = 128

    private val labels: List<String> by lazy {
        context.assets.open("labels.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }
    }

    private var interpreter: Interpreter? = null

    private fun loadModelFile(): MappedByteBuffer {
        val fd = context.assets.openFd("lobster_freshness.tflite")
        FileInputStream(fd.fileDescriptor).use { input ->
            return input.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    }

    private fun getOrCreateInterpreter(): Interpreter {
        return interpreter ?: Interpreter(loadModelFile()).also { interpreter = it }
    }

    suspend fun classify(bitmap: Bitmap): Result<LobsterClassificationResult> = withContext(Dispatchers.Default) {
        runCatching {
            val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
            val inputBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3).apply {
                order(ByteOrder.nativeOrder())
            }
            val pixels = IntArray(inputSize * inputSize)
            resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
            for (pixel in pixels) {
                val r = ((pixel shr 16) and 0xFF) / 255.0f
                val g = ((pixel shr 8) and 0xFF) / 255.0f
                val b = (pixel and 0xFF) / 255.0f
                inputBuffer.putFloat(r)
                inputBuffer.putFloat(g)
                inputBuffer.putFloat(b)
            }
            inputBuffer.rewind()

            val classCount = labels.size.coerceAtLeast(3)
            val output = Array(1) { FloatArray(classCount) }
            getOrCreateInterpreter().run(inputBuffer, output)

            val scores = output[0].mapIndexed { index, score ->
                (labels.getOrElse(index) { "Kelas $index" }) to score
            }.sortedByDescending { it.second }

            val top = scores.first()
            LobsterClassificationResult(
                label = top.first,
                confidence = top.second,
                allScores = scores
            )
        }
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
