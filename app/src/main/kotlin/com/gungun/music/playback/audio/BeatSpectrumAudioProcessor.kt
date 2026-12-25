/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.playback.audio

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared real-time audio spectrum & beat-pulse hub fed directly from ExoPlayer decoded PCM.
 * Requires zero runtime microphone permissions and does zero FFT work when no UI observes it.
 */
object AudioBeatAnalyzer {
    const val BAR_COUNT = 23

    private val _levels = MutableStateFlow(FloatArray(BAR_COUNT))
    val levels: StateFlow<FloatArray> = _levels.asStateFlow()

    private val _beatPulse = MutableStateFlow(0f)
    val beatPulse: StateFlow<Float> = _beatPulse.asStateFlow()

    private val activeObservers = AtomicInteger(0)

    @Volatile
    private var lastUpdateMs = 0L

    @Volatile
    private var activeSource: Any? = null

    private var smoothedBars = FloatArray(BAR_COUNT)
    private var runningPeak = 0.08f
    private var bassAverage = 0.05f
    private var smoothedBeat = 0f

    fun registerObserver() {
        activeObservers.incrementAndGet()
    }

    fun unregisterObserver() {
        if (activeObservers.decrementAndGet() <= 0) {
            activeObservers.set(0)
        }
    }

    internal fun hasActiveObservers(): Boolean =
        activeObservers.get() > 0 || _levels.subscriptionCount.value > 0 || _beatPulse.subscriptionCount.value > 0

    internal fun shouldAccept(source: Any, nowMs: Long): Boolean {
        val current = activeSource
        if (current == null || current === source || nowMs - lastUpdateMs > 180L) {
            activeSource = source
            return true
        }
        return false
    }

    internal fun publishSpectrum(rawBands: FloatArray, bassEnergy: Float, nowMs: Long) {
        // Adaptive peak AGC with gentle decay so quiet melodies and bass-heavy tracks both dance cleanly.
        var frameMax = 0f
        for (i in 0 until BAR_COUNT) {
            val v = rawBands[i]
            if (v > frameMax) frameMax = v
        }
        runningPeak = maxOf(frameMax, runningPeak * 0.985f).coerceAtLeast(0.06f)

        // Real-time beat onset detection from bass energy flux.
        bassAverage = bassAverage * 0.88f + bassEnergy * 0.12f
        val flux = ((bassEnergy - bassAverage * 1.12f) / runningPeak.coerceAtLeast(0.08f)).coerceIn(0f, 1.2f)
        val rawPulse = (flux * 1.35f).coerceIn(0f, 1f)
        smoothedBeat =
            if (rawPulse > smoothedBeat) {
                smoothedBeat * 0.25f + rawPulse * 0.75f
            } else {
                smoothedBeat * 0.76f + rawPulse * 0.24f
            }

        val out = FloatArray(BAR_COUNT)
        for (i in 0 until BAR_COUNT) {
            val normalized = (rawBands[i] / runningPeak).coerceIn(0f, 1f)
            // Apply mild perceptual curve so quieter harmonics remain visually lively.
            val boosted = normalized.pow(0.72f)
            val prev = smoothedBars[i]
            val next =
                if (boosted > prev) {
                    prev * 0.22f + boosted * 0.78f // Fast punchy attack on beats.
                } else {
                    prev * 0.74f + boosted * 0.26f // Smooth musical release.
                }
            smoothedBars[i] = next
            out[i] = next
        }

        lastUpdateMs = nowMs
        _levels.value = out
        _beatPulse.value = smoothedBeat
    }

    fun reset(source: Any? = null) {
        if (source != null && activeSource !== source) return
        if (source != null) activeSource = null
        smoothedBars = FloatArray(BAR_COUNT)
        runningPeak = 0.08f
        bassAverage = 0.05f
        smoothedBeat = 0f
        _levels.value = FloatArray(BAR_COUNT)
        _beatPulse.value = 0f
    }
}

/**
 * Passive, zero-modification pass-through AudioProcessor that extracts a 512-point FFT spectrum
 * directly from ExoPlayer's decoded PCM stream at ~30 fps whenever the Now Playing visualizer is visible.
 */
@UnstableApi
class BeatSpectrumAudioProcessor : BaseAudioProcessor() {
    private var sampleRate = 48_000
    private var channelCount = 2
    private var encoding = C.ENCODING_INVALID

    private val fftSize = 512
    private val ringBuffer = FloatArray(fftSize)
    private var ringPos = 0
    private var samplesFilled = 0
    private var lastEmitMs = 0L

    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val bandOut = FloatArray(AudioBeatAnalyzer.BAR_COUNT)
    private val hannWindow =
        FloatArray(fftSize) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
        }

    // Center-weighted symmetric frequency bins mapped logarithmically from sub-bass kick (~60Hz)
    // in the middle out to crisp vocal/hi-hat shimmer (~12kHz) on the edges.
    private val halfBands = (AudioBeatAnalyzer.BAR_COUNT + 1) / 2 // 12 bands (0 = bass center, 11 = treble edge)
    private val bandBinRanges = IntArray(halfBands + 1)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        encoding = inputAudioFormat.encoding
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        computeBandRanges()
        return inputAudioFormat
    }

    private fun computeBandRanges() {
        val nyquist = sampleRate * 0.5f
        val minFreq = 55f
        val maxFreq = minOf(nyquist * 0.88f, 13_500f).coerceAtLeast(minFreq + 500f)
        val halfFft = fftSize / 2
        val ratio = maxFreq / minFreq
        for (i in 0..halfBands) {
            val freq = minFreq * ratio.pow(i.toFloat() / halfBands.toFloat())
            val bin = ((freq / nyquist) * halfFft).toInt().coerceIn(1, halfFft - 1)
            bandBinRanges[i] = bin
        }
        // Guarantee strictly monotonic increasing bin indices for narrow windows.
        for (i in 1..halfBands) {
            if (bandBinRanges[i] <= bandBinRanges[i - 1]) {
                bandBinRanges[i] = (bandBinRanges[i - 1] + 1).coerceAtMost(halfFft - 1)
            }
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        if (AudioBeatAnalyzer.hasActiveObservers() &&
            (encoding == C.ENCODING_PCM_16BIT || encoding == C.ENCODING_PCM_FLOAT)
        ) {
            analyzeBuffer(inputBuffer)
        }

        // Forward audio samples byte-for-byte untouched so playback & gapless transitions stay lossless.
        replaceOutputBuffer(inputBuffer.remaining()).apply {
            put(inputBuffer)
            flip()
        }
    }

    private fun analyzeBuffer(buffer: ByteBuffer) {
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        val startPos = buffer.position()
        val remaining = buffer.remaining()
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = bytesPerSample * channelCount
        if (frameBytes <= 0 || remaining < frameBytes) return

        val frameCount = remaining / frameBytes
        // Light stride keeps ring fresh across large buffers with minimal CPU.
        val stride = if (frameCount > fftSize * 2) 2 else 1
        var frameIdx = 0
        var leftEnergy = 0f
        var rightEnergy = 0f
        var energySamples = 0
        while (frameIdx < frameCount) {
            val frameOffset = startPos + frameIdx * frameBytes
            var mono = 0f
            var c = 0
            while (c < channelCount) {
                val sampleOffset = frameOffset + c * bytesPerSample
                val sample =
                    if (encoding == C.ENCODING_PCM_FLOAT) {
                        buffer.getFloat(sampleOffset).coerceIn(-1f, 1f)
                    } else {
                        buffer.getShort(sampleOffset).toFloat() / 32768f
                    }
                if (c == 0) leftEnergy += sample * sample
                else if (c == 1) rightEnergy += sample * sample
                mono += sample
                c++
            }
            mono /= channelCount
            energySamples++

            ringBuffer[ringPos] = mono
            ringPos = (ringPos + 1) % fftSize
            if (samplesFilled < fftSize) samplesFilled++
            frameIdx += stride
        }

        val nowMs = SystemClock.elapsedRealtime()
        if (samplesFilled < fftSize || nowMs - lastEmitMs < 32L) return
        if (!AudioBeatAnalyzer.shouldAccept(this, nowMs)) return
        lastEmitMs = nowMs

        // Populate Hann-windowed real array in chronological order.
        for (i in 0 until fftSize) {
            val idx = (ringPos + i) % fftSize
            real[i] = ringBuffer[idx] * hannWindow[i]
            imag[i] = 0f
        }
        fftInPlace(real, imag)

        // Stereo tilt gives subtle natural left/right liveliness instead of rigid mirror symmetry.
        val lRms = if (energySamples > 0) sqrt(leftEnergy / energySamples) else 0f
        val rRms = if (energySamples > 0 && channelCount > 1) sqrt(rightEnergy / energySamples) else lRms
        val stereoSum = (lRms + rRms).coerceAtLeast(1e-5f)
        val leftTilt = (0.86f + 0.28f * (lRms / stereoSum)).coerceIn(0.84f, 1.16f)
        val rightTilt = (0.86f + 0.28f * (rRms / stereoSum)).coerceIn(0.84f, 1.16f)

        val centerIdx = AudioBeatAnalyzer.BAR_COUNT / 2 // 11
        var bassSum = 0f
        val invNorm = 2.0f / fftSize
        for (b in 0 until halfBands) {
            val startBin = bandBinRanges[b]
            val endBin = if (b == halfBands - 1) bandBinRanges[b + 1] else maxOf(startBin, bandBinRanges[b + 1] - 1)
            var sum = 0f
            var peak = 0f
            var count = 0
            for (k in startBin..endBin) {
                val mag = hypot(real[k], imag[k]) * invNorm
                sum += mag
                if (mag > peak) peak = mag
                count++
            }
            val avg = if (count > 0) sum / count else 0f
            // Blend peak + average and compress slightly so high frequencies sparkle alongside heavy bass.
            val raw = avg * 0.55f + peak * 0.45f
            val freqWeight = 1.0f + b * 0.24f
            val compressed = log10(1f + raw * freqWeight * 16f)
            if (b <= 2) bassSum += compressed

            if (b == 0) {
                bandOut[centerIdx] = compressed
            } else {
                val leftIdx = centerIdx - b
                val rightIdx = centerIdx + b
                if (leftIdx >= 0) bandOut[leftIdx] = compressed * leftTilt
                if (rightIdx < AudioBeatAnalyzer.BAR_COUNT) bandOut[rightIdx] = compressed * rightTilt
            }
        }

        AudioBeatAnalyzer.publishSpectrum(bandOut, bassSum / 3f, nowMs)
    }

    private fun fftInPlace(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val half = len shr 1
            val ang = (-2.0 * PI / len)
            val wLenRe = cos(ang).toFloat()
            val wLenIm = sin(ang).toFloat()
            var start = 0
            while (start < n) {
                var wRe = 1f
                var wIm = 0f
                for (k in 0 until half) {
                    val uIdx = start + k
                    val vIdx = uIdx + half
                    val vRe = re[vIdx] * wRe - im[vIdx] * wIm
                    val vIm = re[vIdx] * wIm + im[vIdx] * wRe
                    re[vIdx] = re[uIdx] - vRe
                    im[vIdx] = im[uIdx] - vIm
                    re[uIdx] += vRe
                    im[uIdx] += vIm
                    val nextRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextRe
                }
                start += len
            }
            len = len shl 1
        }
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        ringBuffer.fill(0f)
        ringPos = 0
        samplesFilled = 0
        lastEmitMs = 0L
        AudioBeatAnalyzer.reset(this)
    }

    override fun onReset() {
        ringBuffer.fill(0f)
        ringPos = 0
        samplesFilled = 0
        lastEmitMs = 0L
        AudioBeatAnalyzer.reset(this)
    }
}
