package kr.signal.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kr.signal.app.ui.eventTypeLabel
import kr.signal.app.ui.formatClock
import kr.signal.app.ui.formatFieldValue
import kr.signal.app.ui.formatPhone
import kr.signal.app.ui.pathLabel
import kr.signal.app.ui.relativeTime
import kr.signal.app.ui.theme.SignalTheme
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.storage.StoredEvent

/** 출처 아바타: PUSH 는 앱 아이콘, SMS 는 말풍선 */
@Composable
fun SourceAvatar(sourceType: io.github.codebywoochan.signalkit.core.SourceType, packageName: String?, label: String, size: Dp = 40.dp) {
    if (sourceType == io.github.codebywoochan.signalkit.core.SourceType.SMS) {
        Box(
            Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(SignalTheme.status.sms.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) { Icon(SignalIcons.Message, null, tint = SignalTheme.status.sms, modifier = Modifier.size(size * 0.5f)) }
    } else {
        AppIcon(packageName, label, size)
    }
}

fun eventTitle(item: StoredEvent): String = item.ruleNames.firstOrNull() ?: "규칙 삭제됨"
fun eventSourceLabel(sourceType: io.github.codebywoochan.signalkit.core.SourceType, appName: String?, sender: String?) =
    if (sourceType == io.github.codebywoochan.signalkit.core.SourceType.SMS) "문자 ${formatPhone(sender)}" else (appName ?: "알림")

/**
 * 이벤트 목록 한 줄.
 * 표시 템플릿: 규칙의 첫 번째 추출 필드를 크게(숫자는 천 단위), 다음 두 개를 보조로 표시한다.
 * 규칙 편집기에서 필드 순서를 바꾸면 표시도 바뀐다(도메인별 하드코딩 없음).
 */
@Composable
fun EventRow(item: StoredEvent, onClick: () -> Unit, showRelative: Boolean = false, isMessagingApp: Boolean = false) {
    val e = item
    val fields = item.fields
    val primary = fields.firstOrNull()
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventAvatar(item.ruleNames.firstOrNull(), e.sourceType, e.sourcePackage, e.applicationName ?: "알림")
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(eventTitle(item), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(Spacing.xs))
                if (e.duplicateSuspectOf != null) StatusBadge("중복 의심", Tone.Warning)
                eventTypeLabel(e.eventType)?.let { StatusBadge(it, Tone.Neutral) }
            }
            val secondary = fields.drop(1).take(2).joinToString(" · ") { formatFieldValue(it.type, it.value) }
            val sub = listOf(eventSourceLabel(e.sourceType, e.applicationName, e.sender), secondary).filter { it.isNotBlank() }.joinToString(" · ")
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.padding(top = 2.dp)) {
                StatusBadge(if (isMessagingApp) "메시지 앱 알림" else pathLabel(e.path),
                    if (e.sourceType == io.github.codebywoochan.signalkit.core.SourceType.SMS) Tone.Primary else Tone.Neutral)
            }
        }
        Spacer(Modifier.width(Spacing.s))
        Column(horizontalAlignment = Alignment.End) {
            if (primary != null) {
                Text(formatFieldValue(primary.type, primary.value), style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            Text(if (showRelative) relativeTime(e.eventTime) else formatClock(e.eventTime),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
