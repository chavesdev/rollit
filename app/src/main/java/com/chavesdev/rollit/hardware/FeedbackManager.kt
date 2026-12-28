package com.chavesdev.rollit.hardware

import android.content.Context

/**
 * Convenience wrapper class around [SoundHapticsManager] providing audio & haptics feedback.
 */
class FeedbackManager(
    context: Context,
) : DiceFeedback {
    private val soundHapticsManager = SoundHapticsManager(context)

    override var isSoundEnabled: Boolean
        get() = soundHapticsManager.isSoundEnabled
        set(value) {
            soundHapticsManager.isSoundEnabled = value
        }

    override var isHapticsEnabled: Boolean
        get() = soundHapticsManager.isHapticsEnabled
        set(value) {
            soundHapticsManager.isHapticsEnabled = value
        }

    fun playClickSound() = soundHapticsManager.playClickSound()

    fun playRollSound() = soundHapticsManager.playRollSound()

    fun playCriticalHitSound() = soundHapticsManager.playCriticalHitSound()

    fun playCriticalFailSound() = soundHapticsManager.playCriticalFailSound()

    fun vibrateClick() = soundHapticsManager.vibrateClick()

    fun vibrateRoll() = soundHapticsManager.vibrateRoll()

    fun vibrateCriticalHit() = soundHapticsManager.vibrateCriticalHit()

    fun vibrateCriticalFail() = soundHapticsManager.vibrateCriticalFail()

    override fun playClickFeedback() = soundHapticsManager.playClickFeedback()

    override fun playRollFeedback() = soundHapticsManager.playRollFeedback()

    override fun playCriticalHitFeedback() = soundHapticsManager.playCriticalHitFeedback()

    override fun playCriticalFailFeedback() = soundHapticsManager.playCriticalFailFeedback()

    override fun release() = soundHapticsManager.release()
}
