package kr.signal.app.ui.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.signal.app.FinanceHint
import kr.signal.app.SenderPresets
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.components.EmptyState
import kr.signal.app.ui.components.NoticeBox
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.formatPhone
import kr.signal.app.ui.relativeTime
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.CollectorPermissions
import kr.signal.app.SenderStat
import io.github.codebywoochan.signalkit.collector.SmsHistoryReader
import java.time.LocalDate
import java.time.ZoneId

/** 문자함에서 거래 알림 발신번호 후보를 찾는다. 내용은 표시·저장하지 않는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SenderDiscoveryScreen(app: SignalKitApp) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reader = remember { SmsHistoryReader(context) }
    var months by remember { mutableIntStateOf(3) }
    var stats by remember { mutableStateOf<List<SenderStat>?>(null) }
    var scanned by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var job by remember { mutableStateOf<Job?>(null) }
    var showAll by remember { mutableStateOf(false) }
    val tick by app.settings.changes().collectAsState(0)
    val allowed = remember(tick) { app.settings.allowedSenders() }

    fun run() {
        val zone = ZoneId.systemDefault()
        val from = LocalDate.now(zone).minusMonths(months.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = System.currentTimeMillis()
        job = scope.launch {
            running = true; done = 0
            try {
                total = withContext(Dispatchers.IO) { reader.count(from, to, true) }
                // 1) 번호별 건수·최근 수신: 본문 없이 메타데이터만
                val counts = withContext(Dispatchers.IO) { reader.senderCounts(from, to, true) }
                // 2) "거래 알림으로 보이는지": 대표번호만 본문을 메모리에서 판단(개인 휴대전화 본문은 읽지 않음, 민감 문자는 SDK 가 제외)
                val hits = HashMap<String, Int>()
                withContext(Dispatchers.IO) {
                    reader.read(from, to, true, senderFilter = { !FinanceHint.isPersonalMobile(it) }, onProgress = { done = it; scanned = it }) { batch ->
                        batch.forEach { s -> if (FinanceHint.looksLikeTransaction(s)) hits.merge(s.sender.orEmpty(), 1) { a, b -> a + b } }
                    }
                }
                scanned = counts.sumOf { it.count }
                stats = counts.map { SenderStat(it.sender, it.count, hits[it.sender] ?: 0, it.lastAt) }
                    .sortedWith(compareByDescending<SenderStat> { it.hintHits }.thenByDescending { it.count })
            } catch (e: CancellationException) { throw e } catch (e: SecurityException) { stats = emptyList() } finally { running = false }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            if (!CollectorPermissions.hasReadSms(context)) {
                NoticeBox("기존 문자 조회 권한이 필요해요. 가져오기 탭에서 허용하세요.", Tone.Warning); return@item
            }
            SurfaceCard {
                Text("문자함을 번호별로 묶어 '거래 단어 + 금액'이 함께 있는 문자가 많은 번호를 보여줍니다. 내용은 표시·저장하지 않습니다.",
                    style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(Spacing.m))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    listOf(1, 3, 6, 12).forEach { m -> SignalChip(months == m, { months = m }, { Text(if (m == 12) "1년" else "${m}개월") }) }
                }
                Spacer(Modifier.height(Spacing.s))
                if (running) {
                    LinearProgressIndicator(progress = { if (total > 0) done.toFloat() / total else 0f }, modifier = Modifier.fillMaxWidth())
                    Text("$done / $total", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { job?.cancel() }) { Text("취소") }
                } else Button(onClick = { run() }, modifier = Modifier.fillMaxWidth()) { Text("찾기") }
            }
            Spacer(Modifier.height(Spacing.m))
            NoticeBox("RCS(채팅+) 메시지는 표준 문자함에 없어 여기서 찾을 수 없습니다.")
        }
        stats?.let { list ->
            val shown = if (showAll) list else list.filter { it.hintHits > 0 }
            item {
                Row(Modifier.padding(top = Spacing.l, bottom = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    Text("문자 ${scanned}건 · 후보 ${list.count { it.hintHits > 0 }}개", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    SignalChip(showAll, { showAll = !showAll }, { Text("전체 번호") })
                }
            }
            if (shown.isEmpty()) item { EmptyState("후보가 없어요", "기간을 늘리거나 '전체 번호'를 켜 보세요.") }
            item {
                SurfaceCard(contentPadding = PaddingValues(vertical = Spacing.xs)) {
                    shown.take(100).forEachIndexed { i, st ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(formatPhone(st.sender), style = MaterialTheme.typography.titleSmall)
                                    SenderPresets.ownerOf(st.sender)?.let { Spacer(Modifier.padding(start = 6.dp)); StatusBadge(it.name, Tone.Primary) }
                                }
                                Text("거래 알림 ${st.hintHits}건 / 전체 ${st.count}건 · 최근 ${relativeTime(st.lastAt)}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (st.sender in allowed) StatusBadge("허용됨", Tone.Success)
                            else FilledTonalButton(onClick = { app.settings.setSenderAllowed(st.sender, true) }) { Text("추가") }
                        }
                    }
                }
            }
        }
    }
}
