package com.musicon.util

import android.content.Context
import com.musicon.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 곡/콘티 공유 시 함께 나가는 텍스트(카카오톡 등) 구성.
 *  🎵 제목 (M/d)
 *  ▶️ YouTube + 링크들
 *  첨부 파일 안내 + 앱 다운로드 링크
 * 서버 불필요: 실제 데이터는 함께 첨부되는 .musicon 파일이 담당.
 */
object ShareTextBuilder {

    private val shortDate = SimpleDateFormat("M/d", Locale.getDefault())

    fun build(context: Context, title: String, date: Date?, youtubeLinks: List<String>): String {
        val sb = StringBuilder()
        val dateStr = date?.let { " (${shortDate.format(it)})" } ?: ""
        sb.append("🎵 ").append(title).append(dateStr).append("\n\n")

        val links = youtubeLinks.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (links.isNotEmpty()) {
            sb.append(context.getString(R.string.share_youtube_header)).append("\n")
            links.forEach { sb.append(it).append("\n") }
            sb.append("\n")
        }

        sb.append(context.getString(R.string.share_open_hint)).append("\n\n")
        sb.append(context.getString(R.string.share_no_app)).append("\n")
        sb.append(context.getString(R.string.share_store_url))
        return sb.toString()
    }
}
