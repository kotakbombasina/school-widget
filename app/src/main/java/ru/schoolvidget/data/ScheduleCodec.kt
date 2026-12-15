package ru.schoolvidget.data

import android.net.Uri
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

object ScheduleCodec {

    private const val PREFIX = "SW1:"
    private const val LINK_SCHEME = "schoolvidget"
    private const val LINK_HOST = "import"
    private const val LINK_BASE = "https://kotakbombasina.github.io/import/"
    private const val LINK_PAGE_HOST = "kotakbombasina.github.io"
    private const val LINK_PAGE_PATH = "/import"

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

    fun link(week: WeekSchedule): String =
        LINK_BASE + "?d=" + Uri.encode(encode(week))

    fun decodeLink(link: String): WeekSchedule? = runCatching {
        val uri = Uri.parse(link.trim())
        val code = when {
            uri.scheme == LINK_SCHEME && uri.host == LINK_HOST ->
                uri.getQueryParameter("d")
            uri.scheme == "https" && uri.host == LINK_PAGE_HOST &&
                uri.path?.startsWith(LINK_PAGE_PATH) == true ->
                uri.getQueryParameter("d")
            else -> null
        }
        code?.let { decode(it) }
    }.getOrNull()
}
