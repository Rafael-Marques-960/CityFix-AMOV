package pt.isec.a2024152576.cityfix.utils

import android.content.Context
import android.text.format.DateUtils
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

object TimeUtils {
    const val HOUR_MS = 60 * 60 * 1000L
    const val DAY_MS = 24 * HOUR_MS
    const val REOPEN_WINDOW_MS = 5 * DAY_MS

    @OptIn(ExperimentalTime::class)
    fun millis(timestamp: String): Long = Instant.parse(timestamp).toEpochMilliseconds()

    fun relative(timestamp: String): String =
        DateUtils.getRelativeTimeSpanString(
            millis(timestamp),
            System.currentTimeMillis(),
            DateUtils.DAY_IN_MILLIS
        ).toString()

    fun date(context: Context, timestamp: String): String =
        DateUtils.formatDateTime(
            context,
            millis(timestamp),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR
        )

    fun dateTime(context: Context, timestamp: String): String =
        DateUtils.formatDateTime(
            context,
            millis(timestamp),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or
                DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR
        )
}
