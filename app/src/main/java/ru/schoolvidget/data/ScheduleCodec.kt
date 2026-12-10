package ru.schoolvidget.data

import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

object ScheduleCodec {

    private const val PREFIX = "SW1:"

    fun encode(week: WeekSchedule): String {
        val json = week.toJson().toByteArray(Charsets.UTF_8)
        val packed = ByteArrayOutputStream()
        DeflaterOutputStream(packed).use { it.write(json) }
        val body = Base64.encodeToString(packed.toByteArray(), Base64.NO_WRAP or Base64.URL_SAFE)
        return PREFIX + body
    }

    fun decode(text: String): WeekSchedule? = runCatching {
        val raw = text.trim()
        if (!raw.startsWith(PREFIX)) return null
        val bytes = Base64.decode(
            raw.removePrefix(PREFIX),
            Base64.NO_WRAP or Base64.URL_SAFE,
        )
        val json = InflaterInputStream(ByteArrayInputStream(bytes))
            .readBytes()
            .toString(Charsets.UTF_8)
        WeekSchedule.fromJson(json) ?: return null
    }.getOrNull()
}
