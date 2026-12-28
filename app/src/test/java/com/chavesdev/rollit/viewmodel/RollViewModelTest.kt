package com.chavesdev.rollit.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.chavesdev.rollit.hardware.DiceFeedback
import com.chavesdev.rollit.model.DiceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class RollViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedRandom = Random(12345)
    private lateinit var viewModel: RollViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = RollViewModel(random = fixedRandom)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasDefaultValues() {
        val state = viewModel.uiState.value
        assertEquals(DiceType.D6, state.selectedDiceType)
        assertFalse(state.isRpgMode)
        assertEquals(1, state.quantity)
        assertEquals(0, state.modifier)
        assertFalse(state.isRolling)
        assertTrue(state.rollingDisplayValues.isEmpty())
        assertNull(state.currentResult)
        assertTrue(state.history.isEmpty())
        assertTrue(state.isShakeEnabled)
        assertTrue(state.isSoundEnabled)
        assertTrue(state.isHapticsEnabled)
        assertEquals(2.5f, state.shakeSensitivity, 0.001f)
        assertNull(state.lastTrigger)
    }

    @Test
    fun selectDiceType_updatesState() {
        viewModel.selectDiceType(DiceType.D20)
        assertEquals(DiceType.D20, viewModel.uiState.value.selectedDiceType)
    }

    @Test
    fun selectDiceType_clearsResultOfPreviousDie() =
        runTest {
            viewModel.rollDice()
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.currentResult)

            viewModel.selectDiceType(DiceType.D20)

            assertNull(viewModel.uiState.value.currentResult)
        }

    @Test
    fun selectDiceType_whileRolling_cancelsRoll() =
        runTest {
            viewModel.rollDice()

            viewModel.selectDiceType(DiceType.D20)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRolling)
            assertNull(viewModel.uiState.value.currentResult)
        }

    @Test
    fun setRpgMode_disabled_restoresDefaultDie() {
        viewModel.setRpgMode(true)
        assertTrue(viewModel.uiState.value.isRpgMode)
        viewModel.selectDiceType(DiceType.D20)

        viewModel.setRpgMode(false)

        assertFalse(viewModel.uiState.value.isRpgMode)
        assertEquals(DiceType.D6, viewModel.uiState.value.selectedDiceType)
    }

    @Test
    fun setQuantity_clampedWithinRange() {
        viewModel.setQuantity(5)
        assertEquals(5, viewModel.uiState.value.quantity)

        viewModel.setQuantity(15)
        assertEquals(10, viewModel.uiState.value.quantity)

        viewModel.setQuantity(0)
        assertEquals(1, viewModel.uiState.value.quantity)
    }

    @Test
    fun setModifier_clampedWithinRange() {
        viewModel.setModifier(3)
        assertEquals(3, viewModel.uiState.value.modifier)

        viewModel.setModifier(20)
        assertEquals(10, viewModel.uiState.value.modifier)

        viewModel.setModifier(-15)
        assertEquals(-10, viewModel.uiState.value.modifier)
    }

    @Test
    fun settingToggles_updateState() {
        viewModel.setShakeEnabled(false)
        assertFalse(viewModel.uiState.value.isShakeEnabled)

        viewModel.setSoundEnabled(false)
        assertFalse(viewModel.uiState.value.isSoundEnabled)

        viewModel.setHapticsEnabled(false)
        assertFalse(viewModel.uiState.value.isHapticsEnabled)

        viewModel.setShakeSensitivity(4.0f)
        assertEquals(4.0f, viewModel.uiState.value.shakeSensitivity, 0.001f)
    }

    @Test
    fun setUpdateAvailable_updatesState() {
        assertFalse(viewModel.uiState.value.isUpdateAvailable)
        viewModel.setUpdateAvailable(true)
        assertTrue(viewModel.uiState.value.isUpdateAvailable)
        viewModel.setUpdateAvailable(false)
        assertFalse(viewModel.uiState.value.isUpdateAvailable)
    }

    @Test
    fun triggerRoll_withCustomParameters_usesCustomParams() =
        runTest {
            viewModel.triggerRoll(
                trigger = RollTrigger.GESTURE_SWIPE,
                customDiceType = DiceType.D100,
                customQuantity = 3,
                customModifier = -2,
                label = "Percentile Check",
            )

            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(RollTrigger.GESTURE_SWIPE, state.lastTrigger)

            val result = state.currentResult
            assertNotNull(result)
            assertEquals(DiceType.D100, result?.diceType)
            assertEquals(3, result?.quantity)
            assertEquals(-2, result?.modifier)
            assertEquals("Percentile Check", result?.label)
        }

    @Test
    fun rollDice_completesAndSetsResult() =
        runTest {
            viewModel.rollDice()
            assertTrue(viewModel.uiState.value.isRolling)

            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRolling)
            assertNotNull(viewModel.uiState.value.currentResult)
        }

    @Test
    fun rollDice_ignoredIfAlreadyRolling() =
        runTest {
            viewModel.rollDice()
            assertTrue(viewModel.uiState.value.isRolling)

            // Attempt a second roll while first is in progress
            viewModel.rollDice()

            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRolling)
            assertNotNull(viewModel.uiState.value.currentResult)
        }

    @Test
    fun rollDice_finalFeedbackWaitsUntilDieStops() =
        runTest {
            val feedback = RecordingFeedback()
            viewModel = RollViewModel(feedbackManager = feedback, random = fixedRandom)

            viewModel.rollDice()
            advanceTimeBy(RESULT_TIME_MS + 1)

            assertNotNull(viewModel.uiState.value.currentResult)
            assertEquals(0, feedback.finalCues)

            advanceUntilIdle()

            assertEquals(1, feedback.finalCues)
        }

    @Test
    fun rollDice_ignoredWhileDieIsStopping() =
        runTest {
            viewModel.rollDice()
            advanceTimeBy(RESULT_TIME_MS + 1)
            val firstResult = viewModel.uiState.value.currentResult
            assertNotNull(firstResult)

            viewModel.rollDice(RollTrigger.DEVICE_SHAKE)
            advanceUntilIdle()

            assertEquals(firstResult, viewModel.uiState.value.currentResult)
            assertEquals(RollTrigger.GESTURE_SWIPE, viewModel.uiState.value.lastTrigger)
        }

    @Test
    fun selectDiceType_whileDieIsStopping_allowsNewRollWithoutOldFeedback() =
        runTest {
            val feedback = RecordingFeedback()
            viewModel = RollViewModel(feedbackManager = feedback, random = fixedRandom)
            viewModel.rollDice()
            advanceTimeBy(RESULT_TIME_MS + 1)

            viewModel.selectDiceType(DiceType.D20)
            viewModel.rollDice()
            advanceUntilIdle()

            val result = viewModel.uiState.value.currentResult
            assertEquals(DiceType.D20, result?.diceType)
            assertEquals(1, feedback.finalCues)
        }

    @Test
    fun feedback_isReleasedOnlyWhenViewModelIsCleared() {
        val feedback = RecordingFeedback()
        val store = ViewModelStore()
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = RollViewModel(feedbackManager = feedback) as T
            }

        val first = ViewModelProvider(store, factory)[RollViewModel::class.java]
        // A rotation creates a new Activity that asks the same store for the ViewModel.
        val afterRotation = ViewModelProvider(store, factory)[RollViewModel::class.java]

        assertSame(first, afterRotation)
        assertFalse(feedback.isReleased)

        store.clear()

        assertTrue(feedback.isReleased)
    }

    private class RecordingFeedback : DiceFeedback {
        override var isSoundEnabled = true
        override var isHapticsEnabled = true
        var finalCues = 0
            private set
        var isReleased = false
            private set

        override fun playClickFeedback() = Unit

        override fun playRollFeedback() {
            finalCues++
        }

        override fun playCriticalHitFeedback() {
            finalCues++
        }

        override fun playCriticalFailFeedback() {
            finalCues++
        }

        override fun release() {
            isReleased = true
        }
    }

    private companion object {
        const val RESULT_TIME_MS = RollViewModel.ANIMATION_DURATION_MS
    }
}
