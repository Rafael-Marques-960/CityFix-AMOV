package pt.isec.a2024152576.cityfix.utils

import android.text.format.DateUtils
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

object TimeUtils {

    @OptIn(ExperimentalTime::class)
    fun millis(timestamp: String): Long = Instant.parse(timestamp).toEpochMilliseconds()

    fun relative(timestamp: String): String =
        DateUtils.getRelativeTimeSpanString(
            millis(timestamp),
            System.currentTimeMillis(),
            DateUtils.DAY_IN_MILLIS
        ).toString()
}
