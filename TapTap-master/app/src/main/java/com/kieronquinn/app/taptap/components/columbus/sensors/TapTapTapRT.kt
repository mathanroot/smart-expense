package com.kieronquinn.app.taptap.components.columbus.sensors

import com.google.android.columbus.sensors.TapRT

/**
 *  Extension of [TapRT] which implements robust double and triple tap detection with timing windows
 */
class TapTapTapRT(
    mSizeWindowNs: Long,
    private val isTripleTapEnabled: Boolean,
    private val sensitivity: Float,
    classifier: TapTapTfClassifier
) : TapRT(mSizeWindowNs) {

    companion object {
        const val mMaxTimeGapTripleNs = 750000000L // 750ms total window for triple tap
    }

    init {
        _tflite = classifier
    }

    override fun checkDoubleTapTiming(timestamp: Long): Int {
        if (!isTripleTapEnabled) {
            return super.checkDoubleTapTiming(timestamp)
        }

        // Prune taps older than max triple-tap window
        val firstPassIterator = _tBackTapTimestamps.iterator()
        while (firstPassIterator.hasNext()) {
            val pastTimestamp = firstPassIterator.next()
            if (timestamp - pastTimestamp <= mMaxTimeGapTripleNs) {
                continue
            }
            firstPassIterator.remove()
        }

        if (_tBackTapTimestamps.isEmpty()) {
            return 0
        }

        // Count distinct taps separated by at least mMinTimeGapNs (100ms debounce)
        var tapCount = 1
        var lastTs = _tBackTapTimestamps.first
        val it = _tBackTapTimestamps.iterator()
        if (it.hasNext()) it.next() // Skip first
        while (it.hasNext()) {
            val nextTs = it.next()
            if (nextTs - lastTs >= mMinTimeGapNs) {
                tapCount++
                lastTs = nextTs
            }
        }

        return when {
            tapCount >= 3 -> {
                _tBackTapTimestamps.clear()
                3
            }
            tapCount == 2 -> 2
            else -> 1
        }
    }

    fun clearTaps() {
        _tBackTapTimestamps.clear()
    }

    override fun reset(justClearFv: Boolean) {
        getPositivePeakDetector().setMinNoiseTolerate(sensitivity)
        super.reset(justClearFv)
    }

}