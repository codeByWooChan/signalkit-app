package kr.signal.app.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.components.ConfirmationDialog
import kr.signal.app.ui.components.EmptyState
import kr.signal.app.ui.components.LoadingState
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.EventAvatar
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.components.eventSourceLabel
import kr.signal.app.ui.eventTypeLabel
import kr.signal.app.ui.formatFieldValue
import kr.signal.app.ui.formatFull
import kr.signal.app.ui.pathLabel
import kr.signal.app.ui.ruleSummary
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.storage.StoredEventDetail
import io.github.codebywoochan.signalkit.storage.StoredEvent
import io.github.codebywoochan.signalkit.storage.RuleVersion

@Composable
fun EventDetailScreen(app: SignalKitApp, nav: Nav, eventRowId: Long) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<StoredEventDetail?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showDev by remember { mutableStateOf(false) }
    var versionView by remember { mutableStateOf<RuleVersion?>(null) }
    LaunchedEffect(eventRowId) { detail = app.store.detail(eventRowId); loaded = true }

    if (!loaded) { LoadingState(); return }
    val d = detail ?: run { EmptyState("이벤트를 찾을 수 없어요", "삭제되었거나 보관 기간이 지나 정리되었습니다."); return }
    val e = d.event
    val primary = d.event.fields.firstOrNull()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EventAvatar(d.matches.firstOrNull()?.ruleName, e.sourceType, e.sourcePackage, e.applicationName ?: "알림", 48.dp)
                    Spacer(Modifier.width(Spacing.m))
                    Column(Modifier.weight(1f)) {
                        Text(d.matches.firstOrNull()?.ruleName ?: "규칙 삭제됨", style = MaterialTheme.typography.titleMedium)
                        Text(eventSourceLabel(e.sourceType, e.applicationName, e.sender), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (primary != null) {
                    Spacer(Modifier.height(Spacing.l))
                    Text(formatFieldValue(primary.type, primary.value), style = MaterialTheme.typography.headlineMedium)
                    Text(primary.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(Spacing.m))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    StatusBadge(pathLabel(e.path), if (e.sourceType == io.github.codebywoochan.signalkit.core.SourceType.SMS) Tone.Primary else Tone.Neutral)
                    eventTypeLabel(e.eventType)?.let { StatusBadge(it) }
                    if (e.duplicateSuspectOf != null) StatusBadge("중복 의심", Tone.Warning)
                }
            }
        }

        item { SectionHeader("추출된 정보") }
        item {
            SurfaceCard {
                if (d.event.fields.isEmpty()) Text("추출된 필드가 없습니다.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                d.event.fields.groupBy { it.ruleId }.entries.forEachIndexed { gi, (rid, list) ->
                    if (gi > 0) HorizontalDivider(Modifier.padding(vertical = Spacing.s))
                    val m = d.matches.find { it.ruleId == rid }
                    Text("${m?.ruleName ?: "규칙 #$rid"} · v${m?.ruleVersion ?: "?"}", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                    list.forEach { KeyValue(it.name, formatFieldValue(it.type, it.value)) }
                }
            }
        }

        item { SectionHeader("기본 정보") }
        item {
            SurfaceCard {
                KeyValue("발생 시각", formatFull(e.eventTime))
                KeyValue("수신 시각", formatFull(e.receivedAt))
                KeyValue("저장 시각", formatFull(e.storedAt.takeIf { it > 0 }))
                KeyValue("수집 경로", pathLabel(e.path))
                KeyValue("출처", eventSourceLabel(e.sourceType, e.applicationName, e.sender))
                KeyValue("처리 상태", when (e.processingStatus) { io.github.codebywoochan.signalkit.core.ProcessingStatus.PENDING -> "대기(도메인 미처리)"; io.github.codebywoochan.signalkit.core.ProcessingStatus.PROCESSED -> "처리됨"; io.github.codebywoochan.signalkit.core.ProcessingStatus.IGNORED -> "무시됨"; else -> e.processingStatus.name })
                e.maskedBody?.let { Spacer(Modifier.height(Spacing.s)); Text("가린 본문", style = MaterialTheme.typography.labelMedium); Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }

        item { SectionHeader("매칭된 규칙") }
        item {
            SurfaceCard {
                if (d.matches.isEmpty()) Text("매칭된 규칙이 삭제되었습니다.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                d.matches.forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.ruleName ?: "규칙 #${m.ruleId}", style = MaterialTheme.typography.bodyLarge)
                            Text("버전 ${m.ruleVersion} · ${formatFull(m.matchedAt)}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { scope.launch { versionView = app.store.rules.version(m.ruleId, m.ruleVersion) } }) { Text("당시 규칙") }
                    }
                }
            }
        }

        val related = listOfNotNull(d.previous?.let { "이전 알림(갱신 전)" to it }) +
            d.suspects.map { "중복 의심 이벤트" to it } + d.sameNotification.filter { it.id != d.previous?.id }.take(5).map { "같은 알림의 다른 이벤트" to it }
        if (related.isNotEmpty()) {
            item { SectionHeader("관련 이벤트") }
            item {
                SurfaceCard {
                    related.forEach { (label, ev) -> RelatedRow(label, ev) { nav.push(Screen.EventDetail(ev.id)) } }
                    if (d.suspects.isNotEmpty()) {
                        Text("중복 의심은 같은 원본일 가능성이 있지만 확실하지 않아 자동으로 지우지 않습니다. 필요하면 직접 삭제하세요.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = Spacing.s))
                    }
                }
            }
        }

        item { SectionHeader("개발자 정보", action = if (showDev) "접기" else "펼치기", onAction = { showDev = !showDev }) }
        if (showDev) item {
            SurfaceCard {
                KeyValue("event_id", e.eventId)
                KeyValue("row id", "${e.id}")
                KeyValue("dedup key", e.deduplicationKey.take(16) + "…")
                KeyValue("content hash", e.contentHash.take(16) + "…")
                KeyValue("notification id", e.notificationId?.toString() ?: "-")
                KeyValue("notification key", e.notificationKey ?: "-")
                KeyValue("event type", e.eventType.name)
                KeyValue("schema", "${e.schemaVersion}")
            }
        }

        item {
            Spacer(Modifier.height(Spacing.xxl))
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("이 이벤트 삭제", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(Spacing.xxxl))
        }
    }

    if (confirmDelete) {
        ConfirmationDialog("이벤트 삭제", "이 이벤트와 추출된 값 ${d.event.fields.size}개를 삭제합니다. 되돌릴 수 없습니다.", "삭제",
            onConfirm = { scope.launch { app.store.deleteEvent(e.id); confirmDelete = false; nav.pop() } },
            onDismiss = { confirmDelete = false }, destructive = true)
    }
    versionView?.let { v ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { versionView = null },
            confirmButton = { TextButton(onClick = { versionView = null }) { Text("닫기") } },
            title = { Text("${v.rule.name} · 버전 ${v.version}") },
            text = { Text("저장일 ${formatFull(v.createdAt)}\n\n" + ruleSummary(v.rule, detailed = true)) },
        )
    }
}

@Composable
fun KeyValue(key: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        // 키는 남은 폭을, 값은 필요한 폭만 사용(긴 값은 최대 60%까지)
        Text(key, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(Spacing.m))
        Text(value, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 230.dp))
    }
}

@Composable
private fun RelatedRow(label: String, e: EntityAlias, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("${formatFull(e.eventTime)} · ${pathLabel(e.path)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onClick) { Text("보기") }
    }
}

private typealias EntityAlias = StoredEvent
