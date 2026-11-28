package dev.mindfuldays.app.data.repository

import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.model.MindfulnessAttitude
import java.util.Calendar

class AttitudeRepository {
    val attitudes = listOf(
        MindfulnessAttitude(
            id = 1,
            name = "Beginner's Mind",
            description = "An open mind, willing to see everything as if for the very first time.",
            nameRes = R.string.attitude_1_name,
            descriptionRes = R.string.attitude_1_desc
        ),
        MindfulnessAttitude(
            id = 2,
            name = "Patience",
            description = "Understanding and accepting that things have their own time to mature.",
            nameRes = R.string.attitude_2_name,
            descriptionRes = R.string.attitude_2_desc
        ),
        MindfulnessAttitude(
            id = 3,
            name = "Trust",
            description = "Developing a basic trust in yourself and your feelings.",
            nameRes = R.string.attitude_3_name,
            descriptionRes = R.string.attitude_3_desc
        ),
        MindfulnessAttitude(
            id = 4,
            name = "Non-striving",
            description = "Abandoning the need to reach goals or obtain immediate results.",
            nameRes = R.string.attitude_4_name,
            descriptionRes = R.string.attitude_4_desc
        ),
        MindfulnessAttitude(
            id = 5,
            name = "Acceptance",
            description = "Seeing things exactly as they are in the present.",
            nameRes = R.string.attitude_5_name,
            descriptionRes = R.string.attitude_5_desc
        ),
        MindfulnessAttitude(
            id = 6,
            name = "Letting go",
            description = "The capacity not to cling to thoughts, ideas, or desires.",
            nameRes = R.string.attitude_6_name,
            descriptionRes = R.string.attitude_6_desc
        ),
        MindfulnessAttitude(
            id = 7,
            name = "Non-judging",
            description = "Adopting a stance of an impartial witness to our own experience.",
            nameRes = R.string.attitude_7_name,
            descriptionRes = R.string.attitude_7_desc
        ),
        MindfulnessAttitude(
            id = 8,
            name = "Gratitude",
            description = "Recognizing and valuing the small moments and gifts of life.",
            nameRes = R.string.attitude_8_name,
            descriptionRes = R.string.attitude_8_desc
        ),
        MindfulnessAttitude(
            id = 9,
            name = "Equanimity",
            description = "Maintaining mental stability and inner peace amidst life's ups and downs.",
            nameRes = R.string.attitude_9_name,
            descriptionRes = R.string.attitude_9_desc
        )
    )

    fun getTodayAttitude(
        dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    ): MindfulnessAttitude {
        val index = (dayOfYear - 1).mod(attitudes.size)
        return attitudes[index]
    }
}
