package kr.signal.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kr.signal.app.BuildConfig
import kr.signal.app.DevTools
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.components.NoticeBox
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.formatFull
import kr.signal.app.ui.outcomeLabel
import kr.signal.app.ui.outcomeTone
import kr.signal.app.ui.pathLabel
import kr.signal.app.ui.rememberSystemStatus
import kr.signal.app.ui.events.KeyValue
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.ActiveNotificationInfo
import io.github.codebywoochan.signalkit.collector.BackgroundStatus
import io.github.codebywoochan.signalkit.collector.SignalNotificationListener
import io.github.codebywoochan.signalkit.storage.Checkpoints

private val LOG_KINDS = listOf(null, "STORED", "DUPLICATE", "NO_RULE_MATCH", "REQUIRED_FIELD_MISSING", "FILTERED_SENSITIVE", "FAILED", "LISTENER_CONNECTED", "LISTENER_DISCONNECTED", "PUSH_RECOVERY_RUN")

@Composable
fun DiagnosticsScreen(app: SignalKitApp, initialKind: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status = rememberSystemStatus(app)
    var kind by remember { mutableStateOf(initialKind) }
    val logs by remember(kind) { if (kind == null) app.store.recentLogs(100) else app.store.recentLogsOf(kind!!, 100) }.collectAsState(emptyList())
    val checkpoints by app.store.checkpoints().collectAsState(emptyList())
    var shapes by remember { mutableStateOf<List<ActiveNotificationInfo>?>(null) }
    var bench by remember { mutableStateOf<List<String>>(emptyList()) }
    var benchRunning by remember { mutableStateOf(false) }

    var days by remember { mutableStateOf(1) }
    val since = remember(days) {
        val z = java.time.ZoneId.systemDefault()
        java.time.LocalDate.now(z).minusDays(days - 1L).atStartOfDay(z).toInstant().toEpochMilli()
    }
    val summary by remember(since) { app.store.diagnosticSummary(since) }.collectAsState(io.github.codebywoochan.signalkit.storage.DiagnosticSummary())
    val listenerHistory by app.store.listenerHistory(20).collectAsState(emptyList())
    val capabilities = remember(status) { app.kit.capabilities() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            SectionHeader("수집 진단")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                items(listOf(1 to "오늘", 7 to "7일", 30 to "30일")) { (d, label) -> SignalChip(days == d, { days = d }, { Text(label) }) }
            }
            Spacer(Modifier.height(Spacing.s))
            SurfaceCard {
                val s = summary
                KeyValue("수신(허용 출처에서 검사)", "${s.received}")
                KeyValue("정상 저장", "${s.stored}")
                KeyValue("  └ 중복 의심으로 표시", "${s.storedSuspect}")
                KeyValue("  └ 일부 필드 추출 실패", "${s.storedWithFieldErrors}")
                KeyValue("중복 제외(이미 저장됨)", "${s.duplicate}")
                KeyValue("규칙 불일치", "${s.noRuleMatch}")
                KeyValue("필수 필드 없음", "${s.requiredFieldMissing}")
                KeyValue("정책상 저장 안 함", "${s.storageDisabled}")
                KeyValue("민감정보 제외", "${s.sensitive}")
                KeyValue("최종 저장 실패", "${s.failed}")
                KeyValue("재시도 후 처리", "${s.retried}")
                KeyValue("마지막 수신", formatFull(s.lastReceivedAt))
                KeyValue("마지막 정상 저장", formatFull(s.lastStoredAt))
                Text("허용하지 않은 출처·수집이 꺼진 동안의 메시지는 내용을 읽지 않으므로 여기 집계되지 않습니다.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SectionHeader("기능별 지원 상태")
            SurfaceCard {
                capabilities.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider(Modifier.padding(vertical = Spacing.xs), color = MaterialTheme.colorScheme.outlineVariant)
                    Row {
                        Text(kr.signal.app.ui.SdkTextKo.feature(c.feature), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        StatusBadge(capabilityLabel(c.status), capabilityTone(c.status))
                    }
                    Text(kr.signal.app.ui.SdkTextKo.message(c.reason), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionHeader("상태")
            SurfaceCard {
                KeyValue("수집", if (status.collectionEnabled) "켜짐" else "꺼짐")
                KeyValue("문자 / 알림 / 메시지 앱", "${onOff(status.smsEnabled)} / ${onOff(status.pushEnabled)} / ${onOff(status.messagingEnabled)}")
                KeyValue("알림 접근 권한", if (status.notificationAccessGranted) "허용" else "없음")
                KeyValue("리스너 실제 연결", status.listener.name)
                KeyValue("문자 수신 / 조회 권한", "${yn(status.receiveSmsGranted)} / ${yn(status.readSmsGranted)}")
                KeyValue("배터리 최적화 예외", yn(status.batteryExempt))
                KeyValue("앱 대기 버킷", kr.signal.app.ui.SdkTextKo.message(BackgroundStatus.standbyBucketLabel(context)))
                KeyValue("기본 메시지 앱", app.settings.messagingPackage ?: "-")
            }
        }
        item {
            SectionHeader("알림 리스너 이력")
            SurfaceCard {
                if (listenerHistory.isEmpty()) Text("기록 없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                listenerHistory.forEach { l ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text(outcomeLabel(l.kind), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(formatFull(l.time), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("앱 업데이트·강제 종료·권한 변경 때도 연결이 끊겼다가 다시 연결됩니다.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SectionHeader("체크포인트")
            SurfaceCard {
                if (checkpoints.isEmpty()) Text("없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                checkpoints.sortedBy { it.key }.forEach { KeyValue(checkpointLabel(it.key), formatFull(it.value)) }
            }
        }
        item {
            SectionHeader("알림 구조 확인")
            SurfaceCard {
                Text("허용한 앱과 메시지 앱의 현재 알림 구조를 봅니다. 내용은 읽지 않고 길이·형식만 표시합니다(본문 잘림·그룹 알림 확인용).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = {
                    val msg = app.settings.messagingPackage
                    shapes = SignalNotificationListener.describeActiveNotifications { it in app.settings.allowedPackages() || it == msg } ?: emptyList()
                }) { Text("지금 알림창 확인") }
                shapes?.let { list ->
                    if (list.isEmpty()) Text("대상 알림이 없거나 리스너가 연결되지 않았어요.", style = MaterialTheme.typography.bodySmall)
                    list.forEachIndexed { i, n ->
                        if (i > 0) HorizontalDivider(Modifier.padding(vertical = Spacing.s))
                        Row { Text(n.appLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusBadge(if (n.willProcess) "처리 대상" else "제외", if (n.willProcess) Tone.Success else Tone.Neutral) }
                        val s = n.shape
                        Text("형식 ${s.template ?: "-"} · 분류 ${s.category ?: "-"} · ${if (s.groupSummary) "그룹 요약" else if (s.grouped) "그룹 안 개별" else "단독"}${if (s.ongoing) " · 진행중" else ""}",
                            style = MaterialTheme.typography.bodySmall)
                        Text("제목 ${s.titleLength}자 · 본문 ${s.textLength}자 · 펼친 본문 ${s.bigTextLength}자 · 줄 ${s.lineCount} · 메시지 ${s.messageCount}개(마지막 ${s.lastMessageLength}자)",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (s.messageCount == 0 && s.bigTextLength == 0 && s.textLength in 30..60) {
                            Text("본문이 잘렸을 수 있어요(펼친 본문 없음).", style = MaterialTheme.typography.bodySmall, color = kr.signal.app.ui.theme.SignalTheme.status.warning)
                        }
                        Text("게시 ${formatFull(n.postTime)} · id ${n.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            SectionHeader("처리 로그 (내용 미기록)")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                items(LOG_KINDS) { k -> SignalChip(kind == k, { kind = k }, { Text(k?.let(::outcomeLabel) ?: "전체") }) }
            }
            Spacer(Modifier.height(Spacing.s))
            SurfaceCard {
                if (logs.isEmpty()) Text("기록 없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                logs.forEachIndexed { i, l ->
                    if (i > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(outcomeLabel(l.kind), style = MaterialTheme.typography.bodyMedium)
                            Text(listOfNotNull(formatFull(l.time), l.path?.let(::pathLabel), l.detail).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(outcomeLabel(l.kind).take(6), outcomeTone(l.kind))
                    }
                }
            }
        }
        if (DevTools.available) item {
            SectionHeader("성능 측정 (개발용)")
            SurfaceCard {
                NoticeBox("실제 데이터와 분리된 별도 DB 에 가상 데이터를 넣어 측정하고, 끝나면 그 DB 를 삭제합니다.")
                Spacer(Modifier.height(Spacing.s))
                OutlinedButton(enabled = !benchRunning, onClick = {
                    benchRunning = true; bench = emptyList()
                    scope.launch { DevTools.runBench(app) { line -> bench = bench + line }; benchRunning = false }
                }) { Text(if (benchRunning) "측정 중…" else "측정 시작 (수 분 소요)") }
                bench.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

private fun yn(b: Boolean) = if (b) "예" else "아니오"
private fun onOff(b: Boolean) = if (b) "켜짐" else "꺼짐"

private fun checkpointLabel(key: String) = when {
    key == Checkpoints.LISTENER_CONNECTED_AT -> "리스너 마지막 연결"
    key == Checkpoints.LISTENER_DISCONNECTED_AT -> "리스너 마지막 해제"
    key == Checkpoints.LAST_RECOVERY_AT -> "마지막 활성 알림 복구"
    key == Checkpoints.LAST_PURGE_AT -> "마지막 보관 기간 정리"
    key == Checkpoints.IMPORT_COMPLETED_TO -> "가져오기 완료 지점"
    key == Checkpoints.IMPORT_STARTED_AT -> "마지막 가져오기 시작"
    key.startsWith("last_stored_event_time.") -> "마지막 저장 이벤트 시각(" + pathLabel(key.substringAfter('.')) + ")"
    else -> key
}

private fun capabilityLabel(s: io.github.codebywoochan.signalkit.collector.CapabilityStatus) = when (s) {
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.SUPPORTED -> "지원"
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.PERMISSION_REQUIRED -> "권한 필요"
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.USER_SETUP_REQUIRED -> "설정 필요"
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.LIMITED -> "제한적"
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.UNSUPPORTED -> "미지원"
}

private fun capabilityTone(s: io.github.codebywoochan.signalkit.collector.CapabilityStatus) = when (s) {
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.SUPPORTED -> Tone.Success
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.PERMISSION_REQUIRED, io.github.codebywoochan.signalkit.collector.CapabilityStatus.USER_SETUP_REQUIRED -> Tone.Warning
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.LIMITED -> Tone.Primary
    io.github.codebywoochan.signalkit.collector.CapabilityStatus.UNSUPPORTED -> Tone.Neutral
}
