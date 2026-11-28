package dev.mindfuldays.app

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextEquals

class TimerRobot(private val rule: ComposeContentTestRule) {

    fun clickPlayPause() = apply {
        rule.onNodeWithTag("play_pause_button").performClick()
    }

    fun clickReset() = apply {
        rule.onNodeWithTag("reset_button").performClick()
    }

    fun assertTimerTextIsDisplayed(time: String) = apply {
        rule.onNodeWithTag("timer_text").assertTextEquals(time)
    }

    fun assertStatusIsDisplayed(status: String) = apply {
        rule.onNodeWithTag("status_text").assertTextEquals(status)
    }
}

fun timerRobot(
    rule: ComposeContentTestRule,
    func: TimerRobot.() -> Unit
): TimerRobot {
    return TimerRobot(rule).apply(func)
}
