package com.example.util.simpletimetracker.feature_statistics_detail.customView

import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import com.google.android.material.progressindicator.LinearProgressIndicator

class StatisticsDetailProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearProgressIndicator(context, attrs) {

    private var targetProgress = 0
    private val progressAnimator = ValueAnimator().apply {
        duration = 300L
        addUpdateListener {
            setProgressCompat(it.animatedValue as Int, false)
        }
    }

    fun setCompletionProgress(progress: Int, animate: Boolean) {
        if (progress == targetProgress) return

        progressAnimator.cancel()
        targetProgress = progress
        if (animate && progress > 0) {
            progressAnimator.setIntValues(0, progress)
            progressAnimator.start()
        } else {
            setProgressCompat(progress, false)
        }
    }

    override fun onDetachedFromWindow() {
        if (progressAnimator.isStarted) progressAnimator.end()
        super.onDetachedFromWindow()
    }
}
