package kr.signal.app.ui.importer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.signal.app.SignalKitApp
import kr.signal.app.TesterDraft
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.Tab
import kr.signal.app.ui.components.NoticeBox
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.StatCard
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.formatDate
import kr.signal.app.ui.formatFieldValue
import kr.signal.app.ui.formatFull
import kr.signal.app.ui.formatPhone
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.CollectorPermissions
import io.github.codebywoochan.signalkit.collector.SmsHistoryReader
import io.github.codebywoochan.signalkit.core.IngestOutcome
import io.github.codebywoochan.signalkit.core.RawSignal
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.rules.ConditionGroup
import io.github.codebywoochan.signalkit.rules.ConditionTrace
import io.github.codebywoochan.signalkit.rules.EngineResult
import io.github.codebywoochan.signalkit.rules.MatchCondition
import io.github.codebywoochan.signalkit.storage.RunOptions
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal enum class Range(val label: String, val months: Long?) {
    M1("최근 1개월", 1), M3("최근 3개월", 3), M6("최근 6개월", 6), Y1("최근 1년", 12), SINCE_LAST("마지막 가져오기 이후", null), CUSTOM("직접 지정", null)
}

internal class PreviewRow(val time: Long, val sender: String, val rules: String, val fields: String)
internal class MissRow(val signal: RawSignal, val reasons: List<String>)

internal class PreviewResult(
    val tally: Map<String, Int>, val rows: List<PreviewRow>, val signals: List<RawSignal>, val misses: List<MissRow>,
    val perSender: Map<String, Int>, val scanned: Int,
)

internal class ImportResult(val tally: Map<String, Int>, val cancelled: Int, val millis: Long)

/** 가져오기 마법사 상태(탭을 옮겨도 유지되도록 화면 밖에 둔다) */
class ImportState {
    var step by mutableIntStateOf(0)
    var includeMms by mutableStateOf(true)
    var selectedRules by mutableStateOf<Set<Long>?>(null)
    internal var range by mutableStateOf(Range.M1)
    var customFrom by mutableStateOf<Long?>(null)
    var customTo by mutableStateOf<Long?>(null)
    internal var preview by mutableStateOf<PreviewResult?>(null)
    internal var result by mutableStateOf<ImportResult?>(null)
    var progressTitle by mutableStateOf<String?>(null)
    var done by mutableIntStateOf(0)
    var total by mutableIntStateOf(0)
    var job: Job? = null
    var error by mutableStateOf<String?>(null)
    /** "마지막 가져오기 이후" 시작점(기간 단계에서 읽음) */
    var resumeFrom by mutableStateOf<Long?>(null)

    fun reset() { step = 0; preview = null; result = null; progressTitle = null; error = null }
}

private val STEPS = listOf("대상", "기간", "미리보기", "가져오기", "결과")

@Composable
fun ImportScreen(app: SignalKitApp, nav: Nav, st: ImportState) {
    val context = LocalContext.current
    var permTick by remember { mutableIntStateOf(0) }
    val readGranted = remember(permTick) { CollectorPermissions.hasReadSms(context) }
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> permTick++; denied = !ok }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s)) {
            SurfaceCard(onClick = { nav.push(Screen.SenderDiscovery) }) {
                Text("금융 발신번호 찾기", style = MaterialTheme.typography.titleMedium)
                Text("문자함에서 거래 알림을 보내는 번호를 찾아 허용 목록에 추가합니다.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(Spacing.l))
            if (!readGranted) {
                SurfaceCard {
                    Text("기존 문자 조회 권한이 필요해요", style = MaterialTheme.typography.titleMedium)
                    Text("가져오기를 직접 실행할 때만 문자함을 읽고, 원문은 저장하지 않습니다. 권한이 없어도 다른 기능은 동작합니다.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Spacing.m))
                    Button(onClick = { launcher.launch(Manifest.permission.READ_SMS) }) { Text("권한 허용") }
                    if (denied) {
                        Spacer(Modifier.height(Spacing.s))
                        NoticeBox("거부되었거나 '제한된 설정'에 막혔어요. 앱 정보 ⋮ > 제한된 설정 허용 후 다시 시도하세요.", Tone.Warning,
                            action = "앱 정보 열기", onAction = { context.startActivity(CollectorPermissions.appDetailsSettings(context)) })
                    }
                }
                return@Column
            }
            StepHeader(st.step)
            Spacer(Modifier.height(Spacing.m))
            AnimatedContent(st.step, label = "step") { step ->
                Column {
                    when (step) {
                        0 -> TargetStep(app, nav, st)
                        1 -> PeriodStep(app, st)
                        2 -> PreviewStep(app, st)
                        3 -> RunStep(st)
                        else -> ResultStep(nav, st)
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xxl))
        }
        if (readGranted) BottomBar(app, st)
    }
}

@Composable
private fun StepHeader(step: Int) {
    Column {
        Text("과거 문자 가져오기", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(Spacing.s))
        LinearProgressIndicator(progress = { (step + 1) / STEPS.size.toFloat() }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(Spacing.xs))
        Text("${step + 1}/${STEPS.size} · ${STEPS[step]}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetStep(app: SignalKitApp, nav: Nav, st: ImportState) {
    val rules by app.store.rules.observeRules().collectAsState(emptyList())
    val senders = remember { app.settings.allowedSenders().sorted() }
    LaunchedEffect(rules) { if (st.selectedRules == null && rules.isNotEmpty()) st.selectedRules = rules.filter { it.enabled }.map { it.id }.toSet() }
    SurfaceCard {
        Text("허용 발신번호 ${senders.size}개", style = MaterialTheme.typography.titleSmall)
        Text("이 번호들의 문자만 읽습니다. 다른 번호는 본문을 읽지 않습니다.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) { senders.forEach { SignalChip(true, {}, { Text(formatPhone(it)) }, enabled = false) } }
        TextButton(onClick = { nav.push(Screen.Senders) }) { Text(if (senders.isEmpty()) "발신번호 등록하기" else "발신번호 편집") }
    }
    Spacer(Modifier.height(Spacing.m))
    SurfaceCard {
        Text("적용할 규칙", style = MaterialTheme.typography.titleSmall)
        if (rules.isEmpty()) TextButton(onClick = { nav.go(Tab.RULES) }) { Text("규칙 먼저 만들기") }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            rules.forEach { r ->
                val on = r.id in st.selectedRules.orEmpty()
                SignalChip(on, { st.selectedRules = if (on) st.selectedRules.orEmpty() - r.id else st.selectedRules.orEmpty() + r.id },
                    { Text(r.name + if (!r.enabled) " (꺼짐)" else "") })
            }
        }
    }
    Spacer(Modifier.height(Spacing.m))
    SurfaceCard(contentPadding = PaddingValues(0.dp)) {
        kr.signal.app.ui.components.ToggleRow("장문 문자(LMS·MMS) 포함", "장문 카드 승인 문자 등. 이미지 등 첨부는 읽지 않습니다.", st.includeMms) { st.includeMms = it }
    }
    Spacer(Modifier.height(Spacing.m))
    NoticeBox("RCS(채팅+)로 받은 메시지는 Android 표준 문자함에 없어 가져올 수 없습니다. RCS 는 설정 > 메시지 앱 알림 수집으로 앞으로 오는 것만 받을 수 있어요.")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PeriodStep(app: SignalKitApp, st: ImportState) {
    var resume by remember { mutableStateOf<Long?>(null) }
    var picker by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { resume = app.store.importResumeFrom() }
    SurfaceCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Range.entries.forEach { r ->
                SignalChip(st.range == r, { st.range = r; if (r == Range.CUSTOM) picker = true }, { Text(r.label) },
                    enabled = r != Range.SINCE_LAST || resume != null)
            }
        }
        Spacer(Modifier.height(Spacing.s))
        val p = period(st, resume)
        Text(
            when {
                p != null -> "${formatDate(p.first)} ~ ${formatDate(p.second)}"
                st.range == Range.CUSTOM -> "날짜를 선택하세요"
                else -> "완료된 가져오기가 없어요"
            }, style = MaterialTheme.typography.titleSmall,
        )
        if (st.range == Range.SINCE_LAST) {
            Text("마지막으로 끝까지 완료한 가져오기 지점보다 하루 앞에서 시작합니다. 겹치는 문자는 중복으로 건너뜁니다.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (picker) {
        val ps = rememberDateRangePickerState()
        DatePickerDialog(onDismissRequest = { picker = false }, confirmButton = {
            TextButton(onClick = {
                fun local(utc: Long) = java.time.Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate()
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                st.customFrom = ps.selectedStartDateMillis?.let(::local)
                st.customTo = (ps.selectedEndDateMillis ?: ps.selectedStartDateMillis)?.let(::local)
                picker = false
            }) { Text("확인") }
        }, dismissButton = { TextButton(onClick = { picker = false }) { Text("취소") } }) {
            DateRangePicker(ps, Modifier.weight(1f))
        }
    }
    // 마지막 가져오기 지점을 미리보기·실행에서 쓰기 위해 저장
    LaunchedEffect(resume) { st.resumeFrom = resume }
}

private fun period(st: ImportState, resume: Long?): Pair<Long, Long>? {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    return when (st.range) {
        Range.SINCE_LAST -> resume?.let { it to now }
        Range.CUSTOM -> if (st.customFrom != null && st.customTo != null) st.customFrom!! to st.customTo!! + 24L * 3600 * 1000 else null
        else -> LocalDate.now(zone).minusMonths(st.range.months!!).atStartOfDay(zone).toInstant().toEpochMilli() to now
    }
}

private fun missReasons(engine: EngineResult?): List<String> = engine?.evaluations.orEmpty().map { ev ->
    when {
        !ev.sourceMatched -> "${ev.rule.name}: 이 번호에 적용되지 않는 규칙"
        ev.trace?.result == true -> "${ev.rule.name}: 필수 값 없음 (" + ev.fieldErrors.joinToString { it.name } + ")"
        else -> {
            val failed = mutableListOf<String>()
            fun walk(t: ConditionTrace) {
                if (t.result) return
                when (val c = t.condition) {
                    is MatchCondition -> failed += if (c.negate) "'${c.value}' 있음" else "'${c.value}' 없음"
                    is ConditionGroup -> t.children.forEach(::walk)
                }
            }
            ev.trace?.let(::walk)
            "${ev.rule.name}: " + failed.take(4).joinToString(", ").ifEmpty { "조건 불일치" }
        }
    }
}

@Composable
private fun PreviewStep(app: SignalKitApp, st: ImportState) {
    val p = st.preview
    if (st.progressTitle != null) { Progress(st); return }
    st.error?.let { NoticeBox(it, Tone.Danger); Spacer(Modifier.height(Spacing.m)) }
    if (p == null) {
        SurfaceCard {
            Text("미리보기를 실행하면 저장 전에 결과를 확인할 수 있어요.", style = MaterialTheme.typography.bodyMedium)
            Text("DB 에는 아무것도 쓰지 않습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val t = p.tally
    val checked = t.values.sum()
    val newCount = p.signals.size
    val dup = t[IngestOutcome.DUPLICATE.name] ?: 0
    val excluded = (t[IngestOutcome.NO_RULE_MATCH.name] ?: 0) + (t[IngestOutcome.REQUIRED_FIELD_MISSING.name] ?: 0) +
        (t[IngestOutcome.FILTERED_SENSITIVE.name] ?: 0) +
        (t["OUT_OF_RETENTION"] ?: 0) + (t[IngestOutcome.STORAGE_DISABLED_BY_RULE.name] ?: 0)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        StatCard("검사 대상", "$checked", Modifier.weight(1f))
        StatCard("규칙 일치", "${newCount + dup}", Modifier.weight(1f))
    }
    Spacer(Modifier.height(Spacing.s))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        StatCard("새로 저장", "$newCount", Modifier.weight(1f), Tone.Success)
        StatCard("이미 있음", "$dup", Modifier.weight(1f))
        StatCard("제외", "$excluded", Modifier.weight(1f))
    }
    Text("문자함 전체 ${p.scanned}건 중 허용 번호 문자 ${checked}건을 검사했습니다. 제외: 규칙 불일치 ${t[IngestOutcome.NO_RULE_MATCH.name] ?: 0} · " +
        "필수 필드 없음 ${t[IngestOutcome.REQUIRED_FIELD_MISSING.name] ?: 0} · 민감정보 ${t[IngestOutcome.FILTERED_SENSITIVE.name] ?: 0} · 보관 기간 밖 ${t["OUT_OF_RETENTION"] ?: 0}",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.s))

    if (checked == 0) {
        Spacer(Modifier.height(Spacing.m))
        NoticeBox("허용 번호의 문자가 이 기간에 없어요. 기간을 넓히거나, 그 번호가 RCS(채팅+)로 보내고 있는지 확인하세요. RCS 메시지는 표준 문자함에 없습니다.", Tone.Warning)
    }
    SectionHeader("번호별 문자 수")
    SurfaceCard {
        app.settings.allowedSenders().sorted().forEach { n ->
            val c = p.perSender[n] ?: 0
            Row(Modifier.padding(vertical = 3.dp)) {
                Text(formatPhone(n), Modifier.weight(1f))
                Text("${c}건", color = if (c == 0) kr.signal.app.ui.theme.SignalTheme.status.warning else MaterialTheme.colorScheme.onSurface)
            }
        }
        if (p.perSender.values.any { it == 0 } || app.settings.allowedSenders().any { (p.perSender[it] ?: 0) == 0 }) {
            Text("0건인 번호는 RCS 로 오고 있을 수 있어요.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (p.rows.isNotEmpty()) {
        SectionHeader("새로 저장될 문자 (최대 300건 표시)")
        SurfaceCard {
            p.rows.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = Spacing.xs), color = MaterialTheme.colorScheme.outlineVariant)
                Text(r.fields.ifEmpty { r.rules }, style = MaterialTheme.typography.bodyMedium)
                Text("${formatFull(r.time)} · ${formatPhone(r.sender)} · ${r.rules}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (p.misses.isNotEmpty()) MissList(app, p.misses)
}

@Composable
private fun MissList(app: SignalKitApp, misses: List<MissRow>) {
    var open by remember { mutableStateOf(false) }
    SectionHeader("규칙 불일치 ${misses.size}건", action = if (open) "접기" else "이유 보기", onAction = { open = !open })
    if (!open) return
    NoticeBox("내용은 이 화면에만 표시되며 저장·기록되지 않습니다.", Tone.Warning)
    misses.forEach { m ->
        var show by remember(m) { mutableStateOf(false) }
        Spacer(Modifier.height(Spacing.s))
        SurfaceCard {
            Text("${formatFull(m.signal.eventTime)} · ${formatPhone(m.signal.sender)}", style = MaterialTheme.typography.labelLarge)
            m.reasons.forEach { Text("· $it", style = MaterialTheme.typography.bodySmall) }
            if (show) Text(m.signal.body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = Spacing.s))
            Row {
                TextButton(onClick = { show = !show }) { Text(if (show) "내용 숨기기" else "내용 보기") }
                TextButton(onClick = { app.testerDraft = TesterDraft(SourceType.SMS, m.signal.sender.orEmpty(), "", m.signal.body) }) { Text("이 문장으로 테스트") }
            }
        }
    }
}

@Composable
private fun RunStep(st: ImportState) {
    if (st.progressTitle != null) Progress(st) else SurfaceCard {
        Text("${st.preview?.signals?.size ?: 0}건을 저장합니다.", style = MaterialTheme.typography.titleMedium)
        Text("진행 중에도 취소할 수 있고, 이미 저장된 것은 그대로 남습니다.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ResultStep(nav: Nav, st: ImportState) {
    val r = st.result ?: return
    val t = r.tally
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        StatCard("신규 저장", "${t[IngestOutcome.STORED.name] ?: 0}", Modifier.weight(1f), Tone.Success)
        StatCard("이미 있음", "${t[IngestOutcome.DUPLICATE.name] ?: 0}", Modifier.weight(1f))
    }
    Spacer(Modifier.height(Spacing.s))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val failed = t[IngestOutcome.FAILED.name] ?: 0
        StatCard("실패", "$failed", Modifier.weight(1f), if (failed > 0) Tone.Danger else null)
        StatCard("소요 시간", "%.1f초".format(r.millis / 1000.0), Modifier.weight(1f))
    }
    if (r.cancelled > 0) {
        Spacer(Modifier.height(Spacing.m))
        NoticeBox("취소되어 ${r.cancelled}건은 처리하지 않았어요. 다시 가져오면 저장된 것은 건너뛰고 나머지만 저장합니다.", Tone.Warning)
    }
    Spacer(Modifier.height(Spacing.m))
    Button(onClick = { nav.openEvents { sourceType = SourceType.SMS } }, modifier = Modifier.fillMaxWidth()) { Text("이벤트에서 보기") }
}

@Composable
private fun Progress(st: ImportState) {
    SurfaceCard {
        Text(st.progressTitle ?: "", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Spacing.m))
        if (st.total > 0) LinearProgressIndicator(progress = { st.done.toFloat() / st.total }, modifier = Modifier.fillMaxWidth())
        else LinearProgressIndicator(Modifier.fillMaxWidth())
        Spacer(Modifier.height(Spacing.s))
        Text("${st.done} / ${if (st.total > 0) st.total else "?"}", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(Spacing.s))
        OutlinedButton(onClick = { st.job?.cancel() }) { Text("취소") }
    }
}

@Composable
private fun BottomBar(app: SignalKitApp, st: ImportState) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val reader = remember { SmsHistoryReader(context, app.store.sensitiveDetector()) }
    val busy = st.progressTitle != null

    fun runPreview() {
        val (from, to) = period(st, st.resumeFrom) ?: return
        val ids = st.selectedRules.orEmpty()
        st.error = null
        st.job = scope.launch {
            try {
                st.progressTitle = "문자 검사 중"; st.done = 0
                st.total = withContext(Dispatchers.IO) { reader.count(from, to, st.includeMms) }
                val tally = HashMap<String, Int>(); val rows = ArrayList<PreviewRow>(); val keep = ArrayList<RawSignal>()
                val misses = ArrayList<MissRow>(); val perSender = HashMap<String, Int>()
                val cutoff = app.store.retentionCutoff()
                var scanned = 0
                withContext(Dispatchers.IO) {
                    val read = reader.read(from, to, st.includeMms, senderFilter = { app.settings.isSenderAllowed(it) },
                        onProgress = { scanned = it; st.done = it }) { batch ->
                        for (s in batch) {
                            perSender.merge(s.sender.orEmpty(), 1) { a, b -> a + b }
                            if (cutoff != null && s.eventTime < cutoff) { tally.merge("OUT_OF_RETENTION", 1) { a, b -> a + b }; continue }
                            val p = app.store.preview(s, options = RunOptions(ids, explicitUserAction = true))
                            tally.merge(p.expectedOutcome.name, 1) { a, b -> a + b }
                            if ((p.expectedOutcome == IngestOutcome.NO_RULE_MATCH || p.expectedOutcome == IngestOutcome.REQUIRED_FIELD_MISSING) && misses.size < 50) misses += MissRow(s, missReasons(p.engine))
                            if (p.expectedOutcome == IngestOutcome.STORED) {
                                keep += s
                                if (rows.size < 300) {
                                    val m = p.engine!!.storingMatches
                                    rows += PreviewRow(s.eventTime, s.sender.orEmpty(), m.joinToString { it.rule.name },
                                        m.flatMap { it.fields }.joinToString(" · ") { "${it.name} ${formatFieldValue(it.type.name, it.text)}" })
                                }
                            }
                        }
                    }
                    // SDK 가 읽는 단계에서 제외한 민감정보 문자도 이전처럼 "민감정보 제외"로 집계
                    if (read.skippedSensitive > 0) tally.merge(IngestOutcome.FILTERED_SENSITIVE.name, read.skippedSensitive) { a, b -> a + b }
                }
                st.preview = PreviewResult(tally, rows, keep, misses, perSender, scanned)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                st.error = "문자 읽기 권한이 없습니다"
            } finally {
                st.progressTitle = null
            }
        }
    }

    fun runImport() {
        val signals = st.preview?.signals ?: return
        val periodEnd = period(st, st.resumeFrom)?.second
        val ids = st.selectedRules.orEmpty()
        st.step = 3
        st.job = scope.launch {
            val tally = HashMap<String, Int>()
            val started = System.currentTimeMillis()
            var cancelled = 0
            try {
                st.progressTitle = "저장 중"; st.total = signals.size; st.done = 0
                app.store.markImportStarted()
                withContext(Dispatchers.IO) {
                    signals.forEachIndexed { i, s ->
                        ensureActive()
                        val r = app.store.accept(s, RunOptions(ids, explicitUserAction = true))
                        tally.merge(r.name, 1) { a, b -> a + b }
                        st.done = i + 1
                    }
                }
                // 끝까지(취소 없이) 처리했을 때만 "마지막 가져오기" 지점을 기록
                if (periodEnd != null) app.store.markImportCompleted(periodEnd)
            } catch (e: CancellationException) {
                cancelled = signals.size - tally.values.sum()
            } finally {
                st.result = ImportResult(tally, cancelled, System.currentTimeMillis() - started)
                st.progressTitle = null
                st.step = 4
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (st.step in 1..2 && !busy) OutlinedButton(onClick = { st.step-- }, modifier = Modifier.weight(1f)) { Text("이전") }
            when (st.step) {
                0 -> Button(onClick = { st.step = 1 }, enabled = st.selectedRules.orEmpty().isNotEmpty() && app.settings.allowedSenders().isNotEmpty(),
                    modifier = Modifier.weight(2f)) { Text("다음: 기간") }
                1 -> Button(onClick = { st.preview = null; st.step = 2; runPreview() }, enabled = period(st, st.resumeFrom) != null,
                    modifier = Modifier.weight(2f)) { Text("미리보기") }
                2 -> Button(onClick = { runImport() }, enabled = !busy && (st.preview?.signals?.isNotEmpty() == true),
                    modifier = Modifier.weight(2f)) { Text(if (busy) "검사 중…" else "${st.preview?.signals?.size ?: 0}건 가져오기") }
                3 -> Button(onClick = {}, enabled = false, modifier = Modifier.weight(1f)) { Text("가져오는 중…") }
                else -> Button(onClick = { st.reset() }, modifier = Modifier.weight(1f)) { Text("처음으로") }
            }
        }
    }
}

