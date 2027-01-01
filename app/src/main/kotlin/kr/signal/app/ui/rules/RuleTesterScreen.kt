package kr.signal.app.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.components.NoticeBox
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.components.toneColors
import kr.signal.app.ui.formatFieldValue
import kr.signal.app.ui.outcomeLabel
import kr.signal.app.ui.policyLabel
import kr.signal.app.ui.targetLabel
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.core.CollectionPath
import io.github.codebywoochan.signalkit.core.IngestOutcome
import io.github.codebywoochan.signalkit.core.RawSignal
import io.github.codebywoochan.signalkit.core.SenderNormalizer
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.core.TextNormalizer
import io.github.codebywoochan.signalkit.rules.ConditionGroup
import io.github.codebywoochan.signalkit.rules.ConditionTrace
import io.github.codebywoochan.signalkit.rules.MatchCondition
import io.github.codebywoochan.signalkit.rules.RuleEvaluation
import io.github.codebywoochan.signalkit.storage.PipelinePreview

/** 샘플 문장으로 규칙을 시험한다. 입력과 결과는 DB·로그에 남기지 않는다. */
@Composable
fun RuleTesterScreen(app: SignalKitApp, focusRuleId: Long? = null) {
    val scope = rememberCoroutineScope()
    var source by rememberSaveable { mutableStateOf(SourceType.SMS) }
    var origin by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var includeDisabled by rememberSaveable { mutableStateOf(true) }
    var result by remember { mutableStateOf<PipelinePreview?>(null) }
    var fromDraft by remember { mutableStateOf(false) }
    LaunchedEffect(app.testerDraft) {
        app.testerDraft?.let { d ->
            source = d.sourceType; origin = d.origin; title = d.title; body = d.body; result = null; fromDraft = true
            app.testerDraft = null
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.m)) {
        NoticeBox(
            if (fromDraft) "가져오기에서 넘어온 실제 문장입니다. 이 화면에만 표시되고 저장되지 않습니다."
            else "입력한 문장과 결과는 저장·기록되지 않습니다.",
            if (fromDraft) Tone.Warning else Tone.Neutral,
        )
        Spacer(Modifier.height(Spacing.m))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(source == SourceType.SMS, { source = SourceType.SMS; origin = "" }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("문자") }
            SegmentedButton(source == SourceType.PUSH, { source = SourceType.PUSH; origin = "" }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("알림") }
        }
        Spacer(Modifier.height(Spacing.s))
        if (source == SourceType.PUSH) {
            val pkgs = remember { app.settings.allowedPackages().sorted() + listOfNotNull(app.settings.messagingPackage?.takeIf { app.settings.isMessagingAppEnabled() }) }
            if (pkgs.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                pkgs.take(4).forEach { p ->
                    SignalChip(origin == p, { origin = p }, { Text(io.github.codebywoochan.signalkit.collector.SignalNotificationListener.appLabel(app, p)) })
                }
            }
            OutlinedTextField(origin, { origin = it.trim() }, Modifier.fillMaxWidth(), label = { Text("앱 패키지명") }, singleLine = true)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("알림 제목(발신자 표시명)") }, singleLine = true)
        } else {
            OutlinedTextField(origin, { origin = it }, Modifier.fillMaxWidth(), label = { Text("발신번호") }, singleLine = true)
        }
        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth(), label = { Text("본문") }, minLines = 3)
        Row { SignalChip(includeDisabled, { includeDisabled = !includeDisabled }, { Text("꺼진 규칙도 검사") }) }
        Button(onClick = {
            val now = System.currentTimeMillis()
            val signal = if (source == SourceType.PUSH) {
                RawSignal(CollectionPath.PUSH_REALTIME, origin, origin, null, title.ifBlank { null }, body, now, now, 0, "tester")
            } else RawSignal(CollectionPath.SMS_REALTIME, null, null, SenderNormalizer.normalize(origin), null, body, now, now)
            scope.launch { result = app.store.preview(signal, includeDisabled) }
        }, enabled = body.isNotBlank(), modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s)) { Text("테스트") }

        result?.let { p ->
            ResultView(p, TextNormalizer.collapseWhitespace(listOf(title, body).filter { it.isNotBlank() }.joinToString("\n")), focusRuleId)
        }
    }
}

@Composable
private fun ResultView(p: PipelinePreview, normalized: String, focus: Long?) {
    val tone = when (p.expectedOutcome) { IngestOutcome.STORED -> Tone.Success; IngestOutcome.DUPLICATE -> Tone.Neutral; else -> Tone.Warning }
    SectionHeader("예상 결과")
    SurfaceCard {
        Text(outcomeLabel(p.expectedOutcome.name), style = MaterialTheme.typography.titleLarge, color = toneColors(tone).first)
        Spacer(Modifier.height(Spacing.s))
        Check("수집 켜짐", p.collectionEnabled && !p.sourceSwitchOff)
        Check("허용한 출처", p.sourceAllowed)
        Check("민감정보 없음", !p.sensitive, if (p.sensitive) "인증번호·비밀번호 등으로 판단되어 규칙 검사 없이 제외" else null)
        p.engine?.let { Text("일치한 규칙 ${it.matches.size}개 · 본문 저장: ${if (it.bodyStorage.name == "MASKED") "가린 본문" else "안 함"}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        p.maskedBodyPreview?.let { Text("가린 본문: $it", style = MaterialTheme.typography.bodySmall) }
    }
    SectionHeader("정규화된 문장")
    SurfaceCard { Text(normalized.ifBlank { "(비어 있음)" }, style = MaterialTheme.typography.bodyMedium) }
    val evals = p.engine?.evaluations.orEmpty().sortedByDescending { it.rule.id == focus }
    if (evals.isNotEmpty()) SectionHeader("규칙별 결과")
    evals.forEach { ev -> RuleResult(ev); Spacer(Modifier.height(Spacing.s)) }
}

@Composable
private fun Check(label: String, ok: Boolean, note: String? = null) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(if (ok) "✓" else "✕", color = toneColors(if (ok) Tone.Success else Tone.Danger).first, fontWeight = FontWeight.Bold)
        Spacer(Modifier.padding(start = Spacing.s))
        Column {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}


@Composable
fun RuleResult(ev: RuleEvaluation) {
    SurfaceCard {
        Row {
            Text(ev.rule.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            StatusBadge(if (ev.matched) "일치" else "불일치", if (ev.matched) Tone.Success else Tone.Neutral)
        }
        Text("${policyLabel(ev.rule.storagePolicy)} · v${ev.rule.version}${if (!ev.rule.enabled) " · 꺼짐" else ""}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Spacing.s))
        if (!ev.sourceMatched) Text("이 규칙의 수집 대상(문자/알림, 번호, 앱)이 아닙니다.", style = MaterialTheme.typography.bodySmall)
        ev.trace?.let { TraceTree(it, 0) }
        if (ev.fields.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.s))
            Text("추출된 값", style = MaterialTheme.typography.labelLarge)
            ev.fields.forEach { Text("${it.name}: ${formatFieldValue(it.type.name, it.text)}", style = MaterialTheme.typography.bodyMedium) }
        }
        ev.fieldErrors.forEach { Text("${it.name}: ${kr.signal.app.ui.SdkTextKo.message(it.message)}", style = MaterialTheme.typography.bodySmall, color = toneColors(Tone.Danger).first) }
    }
}

@Composable
private fun TraceTree(t: ConditionTrace, depth: Int) {
    val text = when (val c = t.condition) {
        is ConditionGroup -> (if (c.negate) "NOT " else "") + (if (c.operator.name == "AND") "모두 만족" else "하나 이상 만족") +
            if (c.children.isEmpty()) " (조건 없음)" else ""
        is MatchCondition -> {
            val why = if (!t.result && t.error == null) {
                if (c.negate) " → 포함되어 있어 실패" else " → 찾지 못함"
            } else ""
            (if (c.negate) "제외: " else "") + "${targetLabel(c.target)} ${when (c.operator.name) { "CONTAINS" -> "포함"; "EXACT" -> "일치"; else -> "정규식" }} '${c.value}'$why"
        }
    }
    Row(Modifier.padding(start = (depth * 14).dp, top = 2.dp, bottom = 2.dp)) {
        Text(if (t.result) "✓" else "✕", color = toneColors(if (t.result) Tone.Success else Tone.Danger).first, fontWeight = FontWeight.Bold)
        Spacer(Modifier.padding(start = 6.dp))
        Text(text + (t.error?.let { " ⚠ ${kr.signal.app.ui.SdkTextKo.message(it)}" } ?: ""), style = MaterialTheme.typography.bodySmall)
    }
    t.children.forEach { TraceTree(it, depth + 1) }
}
