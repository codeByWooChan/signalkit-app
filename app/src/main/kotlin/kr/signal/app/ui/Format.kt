package kr.signal.app.ui

import kr.signal.app.ui.components.Tone
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val full = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss")
private val hm = DateTimeFormatter.ofPattern("HH:mm")
private val md = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN)
private val mdE = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)
private val ymd = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val numbers = NumberFormat.getInstance(Locale.KOREA)

private fun zdt(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())

fun formatFull(millis: Long?): String = if (millis == null || millis <= 0) "-" else full.format(zdt(millis))
fun formatDate(millis: Long?): String = if (millis == null || millis <= 0) "-" else ymd.format(zdt(millis))
fun formatClock(millis: Long): String = hm.format(zdt(millis))

/** 방금 / n분 전 / n시간 전 / 어제 HH:mm / M월 d일 */
fun relativeTime(millis: Long?, now: Long = System.currentTimeMillis()): String {
    if (millis == null || millis <= 0) return "없음"
    val diff = now - millis
    val today = LocalDate.now()
    val d = zdt(millis).toLocalDate()
    return when {
        diff < 60_000 -> "방금"
        diff < 3_600_000 -> "${diff / 60_000}분 전"
        d == today -> "${diff / 3_600_000}시간 전"
        d == today.minusDays(1) -> "어제 ${hm.format(zdt(millis))}"
        d.year == today.year -> md.format(zdt(millis))
        else -> ymd.format(zdt(millis))
    }
}

/** 날짜 구분 머리글: 오늘 / 어제 / 12월 29일 (화) */
fun dayHeader(millis: Long): String {
    val d = zdt(millis).toLocalDate()
    val today = LocalDate.now()
    return when (d) {
        today -> "오늘"
        today.minusDays(1) -> "어제"
        else -> if (d.year == today.year) mdE.format(zdt(millis)) else ymd.format(zdt(millis))
    }
}

fun dayKey(millis: Long): LocalDate = zdt(millis).toLocalDate()

/** 15880000 → 1588-0000, 01000000000 → 010-0000-0000 */
fun formatPhone(n: String?): String {
    if (n == null) return ""
    return when {
        n.length == 8 && n.startsWith("1") -> n.substring(0, 4) + "-" + n.substring(4)
        n.length == 11 && n.startsWith("01") -> "${n.substring(0, 3)}-${n.substring(3, 7)}-${n.substring(7)}"
        n.length == 10 && n.startsWith("02") -> "${n.substring(0, 2)}-${n.substring(2, 6)}-${n.substring(6)}"
        else -> n
    }
}

/** 추출값 표시: 숫자형은 천 단위 구분 */
fun formatFieldValue(type: String, value: String): String = when (type) {
    "INTEGER" -> value.toLongOrNull()?.let { numbers.format(it) } ?: value
    "DECIMAL" -> value.toBigDecimalOrNull()?.let { numbers.format(it) } ?: value
    "DATETIME" -> value.replace('T', ' ')
    else -> value
}

fun formatBytes(b: Long): String = when {
    b < 1024 -> "${b}B"
    b < 1024 * 1024 -> "%.1fKB".format(b / 1024.0)
    else -> "%.1fMB".format(b / 1024.0 / 1024.0)
}

fun formatCount(n: Int): String = numbers.format(n)

fun pathLabel(path: String) = when (path) {
    "SMS_REALTIME" -> "실시간 문자"
    "SMS_HISTORY" -> "가져온 문자"
    "PUSH_REALTIME" -> "실시간 알림"
    "PUSH_RECOVERY" -> "복구된 알림"
    else -> path
}

fun eventTypeLabel(type: String) = when (type) {
    "UPDATED" -> "알림 갱신"
    "REPOSTED" -> "같은 내용 재게시"
    else -> null
}

fun outcomeLabel(kind: String) = when (kind) {
    "STORED" -> "저장"
    "DUPLICATE" -> "중복(이미 저장됨)"
    "NO_RULE_MATCH" -> "규칙 불일치"
    "REQUIRED_FIELD_MISSING" -> "필수 필드 없음"
    "STORAGE_DISABLED_BY_RULE" -> "정책상 저장 안 함"
    "FILTERED_SENSITIVE" -> "민감정보 제외"
    "NOT_ALLOWED" -> "허용되지 않은 출처"
    "COLLECTION_DISABLED" -> "수집 꺼짐"
    "FAILED" -> "저장 실패"
    "DISPATCH_FAILED" -> "처리 오류"
    "LISTENER_CONNECTED" -> "알림 리스너 연결"
    "LISTENER_DISCONNECTED" -> "알림 리스너 끊김"
    "PUSH_RECOVERY_RUN" -> "활성 알림 복구 실행"
    "RETENTION_PURGE" -> "보관 기간 정리"
    "DATA_CLEARED" -> "데이터 삭제"
    else -> kind
}

fun outcomeTone(kind: String) = when (kind) {
    "STORED" -> Tone.Success
    "FAILED", "DISPATCH_FAILED", "LISTENER_DISCONNECTED" -> Tone.Danger
    "NO_RULE_MATCH", "REQUIRED_FIELD_MISSING", "FILTERED_SENSITIVE", "STORAGE_DISABLED_BY_RULE" -> Tone.Warning
    else -> Tone.Neutral
}

fun formatFieldValue(type: io.github.codebywoochan.signalkit.rules.FieldType, value: String): String = formatFieldValue(type.name, value)
fun pathLabel(path: io.github.codebywoochan.signalkit.core.CollectionPath): String = pathLabel(path.name)
fun eventTypeLabel(type: io.github.codebywoochan.signalkit.core.EventType): String? = eventTypeLabel(type.name)
