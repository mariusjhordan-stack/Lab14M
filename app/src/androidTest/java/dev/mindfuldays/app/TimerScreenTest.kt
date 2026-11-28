package dev.mindfuldays.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.mindfuldays.app.ui.theme.MindfulDaysTheme
import dev.mindfuldays.app.ui.timer.TimerScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTimerInitialStateAndInteractions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pausedStatus = context.getString(R.string.status_paused)
        val runningStatus = context.getString(R.string.status_running)

        composeTestRule.setContent {
            MindfulDaysTheme {
                TimerScreen(onNavigateBack = {})
            }
        }

        timerRobot(composeTestRule) {
            // Starting with timer paused at "10:00"
            assertTimerTextIsDisplayed("10:00")
            assertStatusIsDisplayed(pausedStatus)

            // Clicking Play/Pause and verifying state transition
            clickPlayPause()
            assertStatusIsDisplayed(runningStatus)

            clickPlayPause()
            assertStatusIsDisplayed(pausedStatus)

            // Clicking Reset and verifying return to "10:00" and paused status
            clickReset()
            assertTimerTextIsDisplayed("10:00")
            assertStatusIsDisplayed(pausedStatus)
        }
    }
}
