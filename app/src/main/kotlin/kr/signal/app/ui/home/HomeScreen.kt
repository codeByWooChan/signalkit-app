package kr.signal.app.ui.home

import kr.signal.collector.LegacyComponents
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.Health
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.SystemStatus
import kr.signal.app.ui.Tab
import kr.signal.app.ui.components.DailyBarChart
import kr.signal.app.ui.components.DayBar
import kr.signal.app.ui.components.EmptyState
import kr.signal.app.ui.components.EventRow
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.StatCard
import kr.signal.app.ui.components.StatusDot
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.components.toneColors
import kr.signal.app.ui.formatBytes
import kr.signal.app.ui.formatCount
import kr.signal.app.ui.rememberSystemStatus
import kr.signal.app.ui.relativeTime
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.BackgroundStatus
import io.github.codebywoochan.signalkit.collector.CollectorPermissions
import io.github.codebywoochan.signalkit.collector.SignalNotificationListener
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.storage.SignalStore
import java.time.LocalDate

@Composable
fun HomeScreen(app: SignalKitApp, nav: Nav) {
    val status = rememberSystemStatus(app)
    val counts by app.store.todayCountsByPath().collectAsState(emptyList())
    val lastProcessed by app.store.lastProcessedAt().collectAsState(null)
    val lastStored by app.store.lastStoredAt().collectAsState(null)
    val recent by app.store.recentEvents(5).collectAsState(emptyList())
    val total by app.store.totalEvents().collectAsState(0)
    var chartDays by rememberSaveable { mutableIntStateOf(7) }
    val daily by remember(chartDays) { app.store.daily(chartDays) }.collectAsState(emptyList())
    var showDefinitions by remember { mutableStateOf(false) }
    val messagingPkg = remember { app.settings.messagingPackage }

    fun sum(kinds: Collection<String>, pathPrefix: String? = null) =
        counts.filter { it.kind in kinds && (pathPrefix == null || it.path?.startsWith(pathPrefix) == true) }.sumOf { it.count }
    val received = sum(SignalStore.INGEST_KINDS)

    LazyColumn(
        state = nav.homeList,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = Spacing.xxxl),
    ) {
        item { StatusHero(app, nav, status, lastProcessed, lastStored) }

        if (!status.allStepsDone && (!app.prefs.setupCollapsed || !status.setupComplete)) {
            item { Spacer(Modifier.height(Spacing.m)); SetupCard(app, nav, status) }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("오늘", Modifier.weight(1f))
                IconButton(onClick = { showDefinitions = true }, modifier = Modifier.padding(top = Spacing.l)) {
                    Icon(Icons.Filled.Info, "지표 설명", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                // 핵심 지표(수신·저장)는 크게, 실패는 0 보다 크면 경고 배경
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    StatCard("수신", formatCount(received), Modifier.weight(1f), emphasized = true) { nav.push(Screen.Diagnostics()) }
                    StatCard("저장", formatCount(sum(listOf("STORED"))), Modifier.weight(1f), Tone.Success, emphasized = true) {
                        nav.openEvents { storedToday = true }
                    }
                    val failed = sum(listOf("FAILED", "DISPATCH_FAILED"))
                    StatCard("실패", formatCount(failed), Modifier.weight(0.7f), if (failed > 0) Tone.Danger else null,
                        emphasized = true, alert = failed > 0) {
                        nav.push(Screen.Diagnostics("FAILED"))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    StatCard("문자", formatCount(sum(SignalStore.INGEST_KINDS, "SMS")), Modifier.weight(1f)) {
                        nav.openEvents { storedToday = true; sourceType = SourceType.SMS }
                    }
                    StatCard("알림", formatCount(sum(SignalStore.INGEST_KINDS, "PUSH")), Modifier.weight(1f)) {
                        nav.openEvents { storedToday = true; sourceType = SourceType.PUSH }
                    }
                    StatCard("중복", formatCount(sum(listOf("DUPLICATE"))), Modifier.weight(1f)) { nav.push(Screen.Diagnostics("DUPLICATE")) }
                    StatCard("불일치", formatCount(sum(listOf("NO_RULE_MATCH", "REQUIRED_FIELD_MISSING"))), Modifier.weight(1f)) { nav.push(Screen.Diagnostics("NO_RULE_MATCH")) }
                }
            }
        }

        item { SectionHeader("최근 이벤트", action = "전체보기", onAction = { nav.openEvents { } }) }
        item {
            SurfaceCard(contentPadding = PaddingValues(vertical = Spacing.xs)) {
                if (recent.isEmpty()) {
                    EmptyState("아직 저장된 이벤트가 없어요", "규칙에 맞는 문자나 알림이 오면 여기에 표시됩니다.")
                }
                recent.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    EventRow(item, { nav.push(Screen.EventDetail(item.id)) }, showRelative = true,
                        isMessagingApp = item.sourcePackage != null && item.sourcePackage == messagingPkg)
                }
            }
        }

        item {
            SectionHeader("수집 추이")
            SurfaceCard {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(7, 30).forEachIndexed { i, d ->
                        SegmentedButton(chartDays == d, { chartDays = d }, SegmentedButtonDefaults.itemShape(i, 2)) { Text("최근 ${d}일") }
                    }
                }
                Spacer(Modifier.height(Spacing.l))
                val today = LocalDate.now()
                val bars = (chartDays - 1 downTo 0).map { back ->
                    val date = today.minusDays(back.toLong())
                    val day = date.toEpochDay()
                    DayBar(date, daily.filter { it.day == day && it.sourceType == "SMS" }.sumOf { it.count },
                        daily.filter { it.day == day && it.sourceType == "PUSH" }.sumOf { it.count })
                }
                DailyBarChart(bars)
            }
        }

        item {
            Text(
                "활성 규칙 ${status.activeRules}개 · 수집 대상 앱 ${status.allowedApps + if (status.messagingEnabled) 1 else 0}개 · " +
                    "발신번호 ${status.allowedSenders}개 · 저장 ${formatCount(total)}건 · DB ${formatBytes(app.store.databaseBytes())}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xl, start = Spacing.xs, end = Spacing.xs),
            )
        }
    }

    if (showDefinitions) {
        AlertDialog(
            onDismissRequest = { showDefinitions = false },
            confirmButton = { TextButton(onClick = { showDefinitions = false }) { Text("확인") } },
            title = { Text("오늘 지표 설명") },
            text = {
                Text(
                    "수신: 허용한 앱·번호에서 들어와 검사한 건수(허용하지 않은 출처는 세지 않음)\n" +
                        "저장: 규칙에 맞아 새로 저장된 건수\n" +
                        "실패: 저장 중 오류가 난 건수\n" +
                        "문자·알림: 수신을 출처별로 나눈 건수\n" +
                        "중복: 이미 저장된 원본이 다시 들어온 건수(재연결 복구 등)\n" +
                        "불일치: 규칙에 맞지 않아 저장하지 않은 건수\n\n" +
                        "인증번호 등 민감정보로 제외된 건수는 '상세 상태'에서 볼 수 있습니다.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
        )
    }
}

@Composable
private fun StatusHero(app: SignalKitApp, nav: Nav, status: SystemStatus, lastProcessed: Long?, lastStored: Long?) {
    val health = status.health()
    val (fg, bg) = toneColors(health.tone)
    SurfaceCard(Modifier.animateContentSize()) {
        // 상태를 톤 배경 배지로(정상=초록, 확인 필요=주황, 중지=회색) — 점·문구·배경을 함께 써서 색에만 의존하지 않음
        Row(
            Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(bg)
                .padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(health.tone, 10.dp)
            Spacer(Modifier.width(Spacing.s))
            Text(health.label, style = MaterialTheme.typography.titleMedium, color = fg)
        }
        val issues = status.issues()
        if (health != Health.PAUSED && issues.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.s))
            issues.take(2).forEach { Text("· $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (health == Health.PAUSED) {
            Spacer(Modifier.height(Spacing.s))
            Text("새 문자와 알림을 처리하지 않습니다. 저장된 데이터는 그대로 있습니다.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(Spacing.l))
        Row {
            Column(Modifier.weight(1f)) {
                Text("마지막 수신", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(relativeTime(lastProcessed), style = MaterialTheme.typography.titleSmall)
            }
            Column(Modifier.weight(1f)) {
                Text("마지막 저장", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(relativeTime(lastStored), style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(Modifier.height(Spacing.l))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            FilledTonalButton(onClick = { app.settings.setCollectionEnabled(!status.collectionEnabled) }, modifier = Modifier.weight(1f)) {
                Text(if (status.collectionEnabled) "일시정지" else "수집 시작")
            }
            TextButton(onClick = { nav.push(Screen.Diagnostics()) }, modifier = Modifier.weight(1f)) { Text("상세 상태") }
        }
    }
}

@Composable
private fun SetupCard(app: SignalKitApp, nav: Nav, status: SystemStatus) {
    val context = LocalContext.current
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (status.setupComplete) "추가 설정 권장" else "시작하기", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${status.steps.count { it.done }}/${status.steps.size}", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(Spacing.s))
        // 완료된 항목은 숨기고 남은 항목만 보여준다
        status.steps.filter { !it.done }.forEachIndexed { index, step ->
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(24.dp).androidxClipCircle().androidxBg(if (step.required) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelMedium,
                        color = if (step.required) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(Spacing.s))
                Column(Modifier.weight(1f)) {
                    Text(step.title, style = MaterialTheme.typography.bodyLarge)
                    if (!step.required) Text("선택", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = {
                    when (step.key) {
                        "notification" -> context.startActivity(CollectorPermissions.notificationAccessSettings(context, LegacyComponents.notificationListener))
                        "sms" -> smsLauncher.launch(Manifest.permission.RECEIVE_SMS)
                        "sources" -> nav.go(Tab.SETTINGS)
                        "rules" -> nav.go(Tab.RULES)
                        "enable" -> app.settings.setCollectionEnabled(true)
                        "battery" -> BackgroundStatus.requestIgnoreBatteryOptimizations(context)
                    }
                }) { Text(if (step.key == "enable") "켜기" else "설정") }
            }
        }
        if (status.setupComplete) {
            TextButton(onClick = { app.prefs.updateSetupCollapsed(true) }) { Text("나중에 하기", fontWeight = FontWeight.Normal) }
        }
    }
}

private fun Modifier.androidxClipCircle() = this.then(Modifier.clip(androidx.compose.foundation.shape.CircleShape))
private fun Modifier.androidxBg(c: androidx.compose.ui.graphics.Color) = this.then(Modifier.background(c))
