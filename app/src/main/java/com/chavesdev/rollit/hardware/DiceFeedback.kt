package com.chavesdev.rollit.hardware

/**
 * Sound and vibration cues for a dice roll. Lets the roll logic run without Android hardware.
 */
interface DiceFeedback {
    var isSoundEnabled: Boolean
    var isHapticsEnabled: Boolean

    fun playClickFeedback()

    fun playRollFeedback()

    fun playCriticalHitFeedback()

    fun playCriticalFailFeedback()

    /** Frees the audio resources. Nothing plays after this call. */
    fun release()
}
