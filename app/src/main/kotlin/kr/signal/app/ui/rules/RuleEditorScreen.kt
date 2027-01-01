package kr.signal.app.ui.rules

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kr.signal.app.RuleTemplates
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.Nav
import kr.signal.app.ui.SimpleRule
import kr.signal.app.ui.components.ConfirmationDialog
import kr.signal.app.ui.components.NoticeBox
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.formatFull
import kr.signal.app.ui.formatPhone
import kr.signal.app.ui.policyDescription
import kr.signal.app.ui.policyLabel
import kr.signal.app.ui.ruleSummary
import kr.signal.app.ui.targetLabel
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.SignalNotificationListener
import io.github.codebywoochan.signalkit.core.SenderNormalizer
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.rules.Condition
import io.github.codebywoochan.signalkit.rules.ConditionGroup
import io.github.codebywoochan.signalkit.rules.ExtractionMethod
import io.github.codebywoochan.signalkit.rules.FieldSpec
import io.github.codebywoochan.signalkit.rules.FieldType
import io.github.codebywoochan.signalkit.rules.GroupOperator
import io.github.codebywoochan.signalkit.rules.KeywordMapping
import io.github.codebywoochan.signalkit.rules.MatchCondition
import io.github.codebywoochan.signalkit.rules.MatchOperator
import io.github.codebywoochan.signalkit.rules.MatchTarget
import io.github.codebywoochan.signalkit.rules.Rule
import io.github.codebywoochan.signalkit.rules.RuleDefinition
import io.github.codebywoochan.signalkit.rules.RuleEngine
import io.github.codebywoochan.signalkit.rules.RuleInput
import io.github.codebywoochan.signalkit.rules.RuleValidator
import io.github.codebywoochan.signalkit.rules.SourceFilter
import io.github.codebywoochan.signalkit.rules.StoragePolicy
import io.github.codebywoochan.signalkit.storage.RuleValidationException
import io.github.codebywoochan.signalkit.storage.RuleVersion

private data class FieldRow(val id: Long, val spec: FieldSpec)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleEditorScreen(app: SignalKitApp, nav: Nav, ruleId: Long, startAdvanced: Boolean, templateIndex: Int?) {
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(ruleId == 0L && templateIndex == null) }
    var base by remember { mutableStateOf(Rule(0, "", enabled = true)) }
    var name by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(true) }
    var policy by remember { mutableStateOf(StoragePolicy.EXTRACTED_ONLY) }
    var sources by remember { mutableStateOf(SourceFilter()) }
    var advanced by remember { mutableStateOf(startAdvanced) }
    var simple by remember { mutableStateOf(SimpleRule()) }
    var condition by remember { mutableStateOf(ConditionGroup(GroupOperator.AND, emptyList())) }
    var fields by remember { mutableStateOf(listOf<FieldRow>()) }
    var nextId by remember { mutableLongStateOf(1L) }
    var issues by remember { mutableStateOf(listOf<String>()) }
    var dirty by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    fun load(r: Rule) {
        base = r; name = r.name; enabled = r.enabled; policy = r.storagePolicy; sources = r.definition.sources
        condition = r.definition.condition
        val s = SimpleRule.from(r.definition)
        if (s != null && !startAdvanced) { simple = s; advanced = false } else advanced = true
        fields = r.definition.fields.mapIndexed { i, f -> FieldRow(i + 1L, f) }
        nextId = r.definition.fields.size + 1L
    }
    LaunchedEffect(ruleId, templateIndex) {
        when {
            templateIndex != null -> load(RuleTemplates.templates[templateIndex].rule)
            ruleId != 0L -> app.store.rules.get(ruleId)?.let(::load)
        }
        loaded = true
    }
    if (!loaded) return

    fun currentCondition() = if (advanced) condition else simple.toCondition()
    fun build() = base.copy(
        name = name, enabled = enabled, storagePolicy = policy,
        definition = RuleDefinition(sources, currentCondition(), fields.map { it.spec }),
    )
    fun touch() { dirty = true }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l)) {
            if (templateIndex != null) {
                Spacer(Modifier.height(Spacing.s))
                NoticeBox("템플릿은 실제 메시지 형식으로 검증되지 않은 예시입니다. 아래 '바로 테스트'로 실제 문구를 확인한 뒤 켜세요.", Tone.Warning)
            }
            SectionHeader("기본")
            SurfaceCard {
                OutlinedTextField(name, { name = it; touch() }, Modifier.fillMaxWidth(), label = { Text("규칙 이름") }, singleLine = true)
                Spacer(Modifier.height(Spacing.s))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("사용", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(enabled, { enabled = it; touch() })
                }
                Spacer(Modifier.height(Spacing.s))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(!advanced, {
                        val s = SimpleRule.from(RuleDefinition(condition = condition))
                        if (!advanced) return@SegmentedButton
                        if (s != null) { simple = s; advanced = false } else issues = listOf("이 조건은 간편 모드로 표현할 수 없어 고급 모드에서만 편집할 수 있습니다.")
                    }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("간편") }
                    SegmentedButton(advanced, { if (!advanced) { condition = simple.toCondition(); advanced = true } },
                        SegmentedButtonDefaults.itemShape(1, 2)) { Text("고급") }
                }
            }

            SectionHeader("수집 대상")
            SurfaceCard { SourcesEditor(app, sources) { sources = it; touch() } }

            SectionHeader("조건")
            AnimatedContent(advanced, label = "mode") { adv ->
                SurfaceCard {
                    if (!adv) SimpleEditor(simple, sources) { simple = it; touch() }
                    else GroupEditor(condition, 1, { condition = it; touch() }, null)
                }
            }

            SectionHeader("추출 필드", action = "+ 필드", onAction = { fields = fields + FieldRow(nextId, FieldSpec("필드$nextId")); nextId++; touch() })
            SurfaceCard {
                if (fields.isEmpty()) Text("추출할 값이 없으면 일치 여부와 시각·출처만 저장됩니다.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Text("첫 번째 필드가 이벤트 목록에 크게 표시됩니다. 화살표로 순서를 바꾸세요.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                fields.forEachIndexed { i, row ->
                    key(row.id) {
                        Spacer(Modifier.height(Spacing.s))
                        FieldEditor(
                            row.spec, canUp = i > 0, canDown = i < fields.lastIndex,
                            onChange = { s -> fields = fields.map { if (it.id == row.id) it.copy(spec = s) else it }; touch() },
                            onMove = { d -> fields = fields.toMutableList().also { l -> val t = l[i]; l[i] = l[i + d]; l[i + d] = t }; touch() },
                            onDelete = { fields = fields.filter { it.id != row.id }; touch() },
                        )
                    }
                }
            }

            SectionHeader("저장 방식")
            SurfaceCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.s)) {
                StoragePolicy.entries.forEach { p ->
                    val allowed = p != StoragePolicy.ENCRYPTED
                    Row(
                        Modifier.fillMaxWidth().selectable(policy == p, enabled = allowed, role = Role.RadioButton) { policy = p; touch() }
                            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(policy == p, null, enabled = allowed)
                        Column(Modifier.padding(start = Spacing.s)) {
                            Text(policyLabel(p) + if (!allowed) " (준비 중)" else "", style = MaterialTheme.typography.bodyLarge,
                                color = if (allowed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(policyDescription(p), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            SectionHeader("바로 테스트")
            InlineTester(app) { build() }

            if (base.id != 0L) {
                SectionHeader("버전 기록")
                VersionHistory(app, base, build()) { restored -> load(restored); dirty = false }
            }

            if (issues.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.m))
                NoticeBox(issues.joinToString("\n"), Tone.Danger)
            }
            Spacer(Modifier.height(Spacing.xxl))
        }
        // 하단 고정 저장 버튼
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                OutlinedButton(onClick = { if (dirty) confirmLeave = true else nav.pop() }, modifier = Modifier.weight(1f)) { Text("취소") }
                Button(onClick = {
                    val rule = build()
                    val found = RuleValidator.validate(rule)
                    if (found.isNotEmpty()) { issues = found.map { friendlyIssue(it.path, it.message) }; return@Button }
                    scope.launch {
                        try { app.store.rules.save(rule); nav.pop() } catch (e: RuleValidationException) {
                            issues = e.issues.map { friendlyIssue(it.path, it.message) }
                        }
                    }
                }, modifier = Modifier.weight(2f)) { Text(if (base.id == 0L) "규칙 만들기" else "저장 (v${base.version + 1})") }
            }
        }
    }
    if (confirmLeave) {
        ConfirmationDialog("편집 취소", "저장하지 않은 변경 내용이 사라집니다.", "나가기",
            onConfirm = { confirmLeave = false; nav.pop() }, onDismiss = { confirmLeave = false }, destructive = true)
    }
}

private fun friendlyIssue(path: String, message: String): String {
    val where = when {
        path == "name" -> "이름"
        path.startsWith("condition") -> "조건"
        path.startsWith("fields") -> "필드 " + path.substringAfter("(").substringBefore(")")
        path == "sources" -> "수집 대상"
        path == "storagePolicy" -> "저장 방식"
        else -> path
    }
    return "$where: ${kr.signal.app.ui.SdkTextKo.message(message)}"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourcesEditor(app: SignalKitApp, sources: SourceFilter, onChange: (SourceFilter) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SourceType.entries.forEach { t ->
            SignalChip(t in sources.sourceTypes, {
                onChange(sources.copy(sourceTypes = if (t in sources.sourceTypes) sources.sourceTypes - t else sources.sourceTypes + t))
            }, { Text(if (t == SourceType.SMS) "문자" else "알림") })
        }
    }
    val senders = remember { app.settings.allowedSenders().sorted() }
    val pkgs = remember {
        app.settings.allowedPackages().sorted() + listOfNotNull(app.settings.messagingPackage?.takeIf { app.settings.isMessagingAppEnabled() })
    }
    if (SourceType.SMS in sources.sourceTypes) {
        Text("문자 발신번호 · 선택하지 않으면 허용한 번호 전체", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.m))
        if (senders.isEmpty()) Text("허용한 발신번호가 없습니다(설정 > 허용 발신번호).", style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            (senders + sources.senders.filter { it !in senders }).forEach { s ->
                SignalChip(s in sources.senders, {
                    onChange(sources.copy(senders = if (s in sources.senders) sources.senders - s else sources.senders + s))
                }, { Text(formatPhone(s)) })
            }
        }
    }
    if (SourceType.PUSH in sources.sourceTypes) {
        Text("알림 앱 · 선택하지 않으면 허용한 앱 전체", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.m))
        if (pkgs.isEmpty()) Text("허용한 앱이 없습니다(설정 > 허용 앱).", style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            (pkgs + sources.packages.filter { it !in pkgs }).forEach { p ->
                SignalChip(p in sources.packages, {
                    onChange(sources.copy(packages = if (p in sources.packages) sources.packages - p else sources.packages + p))
                }, {
                    // 앱 이름·아이콘 우선. 설치 정보가 없으면 패키지명(fallback)
                    val label = SignalNotificationListener.appLabel(app, p)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        kr.signal.app.ui.components.AppIcon(p, label, 18.dp)
                        Spacer(Modifier.width(Spacing.xs))
                        Text(label)
                    }
                })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimpleEditor(s: SimpleRule, sources: SourceFilter, onChange: (SimpleRule) -> Unit) {
    KeywordChips("포함할 키워드", "예: 승인", s.include) { onChange(s.copy(include = it)) }
    if (s.include.size > 1) {
        Row(Modifier.padding(top = Spacing.xs)) {
            SignalChip(!s.requireAll, { onChange(s.copy(requireAll = false)) }, { Text("하나라도 포함") })
            Spacer(Modifier.padding(start = Spacing.xs))
            SignalChip(s.requireAll, { onChange(s.copy(requireAll = true)) }, { Text("모두 포함") })
        }
    }
    Spacer(Modifier.height(Spacing.l))
    KeywordChips("제외할 키워드", "예: 광고", s.exclude) { onChange(s.copy(exclude = it)) }
    if (SourceType.PUSH in sources.sourceTypes) {
        Spacer(Modifier.height(Spacing.l))
        OutlinedTextField(s.titleContains, { onChange(s.copy(titleContains = it)) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("알림 제목(발신자 표시명)에 포함 · 선택") },
            supportingText = { Text("메시지 앱 알림이면 보통 보낸 사람 이름(예: 신한카드)이 제목입니다.") })
    }
    Spacer(Modifier.height(Spacing.s))
    Text("요약: " + s.summary(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeywordChips(label: String, hint: String, values: List<String>, onChange: (List<String>) -> Unit) {
    var input by remember { mutableStateOf("") }
    fun add() {
        val parts = input.split(',').map { it.trim() }.filter { it.isNotEmpty() && it !in values }
        if (parts.isNotEmpty()) onChange(values + parts)
        input = ""
    }
    Text(label, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        values.forEach { v ->
            InputChip(true, { onChange(values - v) }, { Text(v) }, trailingIcon = { Icon(Icons.Filled.Close, "삭제", Modifier.padding(0.dp)) })
        }
    }
    OutlinedTextField(
        input, { if (it.endsWith(",")) { input = it; add() } else input = it }, Modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text(hint) },
        trailingIcon = { IconButton(onClick = { add() }, enabled = input.isNotBlank()) { Icon(Icons.Filled.Add, "추가") } },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
    )
}

// ---------------- 고급: 조건 트리 ----------------

@Composable
private fun <T> Choice(current: T, options: List<T>, label: (T) -> String, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
            Text(label(current), style = MaterialTheme.typography.labelMedium); Icon(Icons.Filled.KeyboardArrowDown, null)
        }
        DropdownMenu(open, { open = false }) { options.forEach { o -> DropdownMenuItem({ Text(label(o)) }, { open = false; onSelect(o) }) } }
    }
}

@Composable
private fun SmallCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupEditor(group: ConditionGroup, depth: Int, onChange: (ConditionGroup) -> Unit, onDelete: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)).padding(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        FlowRow(verticalArrangement = Arrangement.Center) {
            Choice(group.operator, GroupOperator.entries.toList(), { if (it == GroupOperator.AND) "모두 만족 (AND)" else "하나 이상 (OR)" }) { onChange(group.copy(operator = it)) }
            SmallCheck("NOT", group.negate) { onChange(group.copy(negate = it)) }
            if (onDelete != null) TextButton(onClick = onDelete) { Text("그룹 삭제", color = MaterialTheme.colorScheme.error) }
        }
        group.children.forEachIndexed { i, child ->
            val replace: (Condition) -> Unit = { c -> onChange(group.copy(children = group.children.toMutableList().also { it[i] = c })) }
            val remove = { onChange(group.copy(children = group.children.filterIndexed { j, _ -> j != i })) }
            when (child) {
                is ConditionGroup -> GroupEditor(child, depth + 1, replace, remove)
                is MatchCondition -> LeafEditor(child, replace, remove)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            TextButton(onClick = { onChange(group.copy(children = group.children + MatchCondition(value = ""))) }) { Text("+ 조건") }
            if (depth < RuleValidator.MAX_DEPTH) TextButton(onClick = {
                onChange(group.copy(children = group.children + ConditionGroup(GroupOperator.OR, listOf(MatchCondition(value = "")))))
            }) { Text("+ 그룹") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeafEditor(c: MatchCondition, onChange: (Condition) -> Unit, onDelete: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.padding(Spacing.s)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.Center) {
                Choice(c.target, MatchTarget.entries.toList(), ::targetLabel) { onChange(c.copy(target = it)) }
                Choice(c.operator, MatchOperator.entries.toList(), { when (it) { MatchOperator.CONTAINS -> "포함"; MatchOperator.EXACT -> "일치"; MatchOperator.REGEX -> "정규식" } }) { onChange(c.copy(operator = it)) }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "조건 삭제", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            OutlinedTextField(c.value, { onChange(c.copy(value = it)) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("값") })
            FlowRow {
                SmallCheck("NOT", c.negate) { onChange(c.copy(negate = it)) }
                SmallCheck("대소문자 구분", c.caseSensitive) { onChange(c.copy(caseSensitive = it)) }
                SmallCheck("공백 정규화", c.normalizeWhitespace) { onChange(c.copy(normalizeWhitespace = it)) }
            }
        }
    }
}

// ---------------- 필드 ----------------

private fun formatKeywords(list: List<KeywordMapping>) =
    list.joinToString("\n") { if (it.keyword == it.value) it.keyword else "${it.keyword}=${it.value}" }

private fun parseKeywords(text: String) = text.lines().filter { it.isNotBlank() }.map { line ->
    val i = line.indexOf('=')
    if (i < 0) KeywordMapping(line.trim(), line.trim()) else KeywordMapping(line.substring(0, i).trim(), line.substring(i + 1).trim())
}

private fun typeLabel(t: FieldType) = when (t) {
    FieldType.STRING -> "문자열"; FieldType.INTEGER -> "정수"; FieldType.DECIMAL -> "소수"
    FieldType.DATETIME -> "날짜시간"; FieldType.BOOLEAN -> "예/아니오"; FieldType.ENUM -> "선택값"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldEditor(f: FieldSpec, canUp: Boolean, canDown: Boolean, onChange: (FieldSpec) -> Unit, onMove: (Int) -> Unit, onDelete: () -> Unit) {
    var keywordText by remember { mutableStateOf(formatKeywords(f.keywords)) }
    var groupText by remember { mutableStateOf(f.group.toString()) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(f.name, { onChange(f.copy(name = it)) }, Modifier.weight(1f), label = { Text("필드 이름") }, singleLine = true)
                IconButton(onClick = { onMove(-1) }, enabled = canUp) { Icon(Icons.Filled.KeyboardArrowUp, "위로") }
                IconButton(onClick = { onMove(1) }, enabled = canDown) { Icon(Icons.Filled.KeyboardArrowDown, "아래로") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "필드 삭제") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Choice(f.type, FieldType.entries.toList(), ::typeLabel) { onChange(f.copy(type = it)) }
                Choice(f.method, ExtractionMethod.entries.toList(), { if (it == ExtractionMethod.REGEX) "정규식" else "키워드 매핑" }) { onChange(f.copy(method = it)) }
                Choice(f.target, listOf(MatchTarget.TEXT, MatchTarget.TITLE, MatchTarget.BODY), ::targetLabel) { onChange(f.copy(target = it)) }
            }
            if (f.method == ExtractionMethod.REGEX) {
                OutlinedTextField(f.pattern, { onChange(f.copy(pattern = it)) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("정규식") }, supportingText = { Text("괄호로 묶은 부분이 값이 됩니다. 예: ([0-9,]+)원") })
                OutlinedTextField(groupText, {
                    groupText = it.filter(Char::isDigit).take(2); onChange(f.copy(group = groupText.toIntOrNull() ?: 0))
                }, label = { Text("그룹 번호") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            if (f.method == ExtractionMethod.KEYWORD_MAP || f.type == FieldType.ENUM) {
                OutlinedTextField(keywordText, { keywordText = it; onChange(f.copy(keywords = parseKeywords(it))) }, Modifier.fillMaxWidth(),
                    label = { Text(if (f.method == ExtractionMethod.REGEX) "허용값 (한 줄에 하나)" else "키워드=값 (한 줄에 하나)") }, minLines = 2)
            }
            if (f.type == FieldType.DATETIME) {
                OutlinedTextField(f.dateFormat.orEmpty(), { onChange(f.copy(dateFormat = it)) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("날짜 형식 (예: MM/dd HH:mm)") })
            }
            FlowRow {
                SmallCheck("필수", f.required) { onChange(f.copy(required = it)) }
                SmallCheck("대소문자 구분", f.caseSensitive) { onChange(f.copy(caseSensitive = it)) }
            }
        }
    }
}

// ---------------- 바로 테스트 ----------------

@Composable
private fun InlineTester(app: SignalKitApp, build: () -> Rule) {
    var text by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var origin by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(SourceType.SMS) }
    var output by remember { mutableStateOf<io.github.codebywoochan.signalkit.rules.RuleEvaluation?>(null) }
    var sensitive by remember { mutableStateOf(false) }
    SurfaceCard {
        Text("저장하지 않고 지금 편집 중인 규칙으로 시험합니다. 입력은 저장되지 않습니다.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(vertical = Spacing.xs)) {
            SignalChip(source == SourceType.SMS, { source = SourceType.SMS }, { Text("문자") })
            Spacer(Modifier.padding(start = Spacing.xs))
            SignalChip(source == SourceType.PUSH, { source = SourceType.PUSH }, { Text("알림") })
        }
        if (source == SourceType.PUSH) OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("알림 제목") })
        OutlinedTextField(origin, { origin = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (source == SourceType.SMS) "발신번호 (선택)" else "앱 패키지 (선택)") })
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text("샘플 메시지") })
        TextButton(onClick = {
            val rule = build()
            sensitive = app.store.sensitiveDetector().isSensitive(title, text)
            val input = RuleInput(source, if (source == SourceType.SMS) SenderNormalizer.normalize(origin).ifEmpty { null } else null,
                if (source == SourceType.PUSH) origin.ifBlank { null } else null, title.ifBlank { null }, text, System.currentTimeMillis())
            // 수집 대상 번호·앱을 비워 두고 시험할 수 있도록 출처 제한은 입력이 있을 때만 적용
            val r = if (origin.isBlank()) rule.copy(definition = rule.definition.copy(sources = rule.definition.sources.copy(senders = emptySet(), packages = emptySet()))) else rule
            output = RuleEngine().evaluateRule(input, r.copy(enabled = true))
        }, enabled = text.isNotBlank()) { Text("테스트 실행") }
        if (sensitive) NoticeBox("민감정보(인증번호 등)로 판단되어 실제로는 규칙 검사 없이 제외됩니다.", Tone.Danger)
        output?.let { RuleResult(it) }
    }
}

// ---------------- 버전 기록 ----------------

@Composable
private fun VersionHistory(app: SignalKitApp, current: Rule, draft: Rule, onRestored: (Rule) -> Unit) {
    val scope = rememberCoroutineScope()
    val versions by remember(current.id) { app.store.rules.observeVersions(current.id) }.collectAsState(emptyList())
    var open by remember { mutableStateOf<RuleVersion?>(null) }
    SurfaceCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.xs)) {
        if (versions.isEmpty()) Text("기록 없음", modifier = Modifier.padding(Spacing.l))
        versions.forEachIndexed { i, v ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            kr.signal.app.ui.components.SettingRow(
                "버전 ${v.version}" + if (v.version == current.version) " · 현재" else "",
                formatFull(v.createdAt), showChevron = true,
            ) { open = v }
        }
    }
    open?.let { v ->
        val before = ruleSummary(v.rule, detailed = true).lines().toSet()
        val now = ruleSummary(draft, detailed = true).lines().toSet()
        AlertDialog(
            onDismissRequest = { open = null },
            title = { Text("버전 ${v.version}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(ruleSummary(v.rule, detailed = true), style = MaterialTheme.typography.bodySmall)
                    if (before != now) {
                        Spacer(Modifier.height(Spacing.m))
                        Text("현재 편집 내용과 차이", style = MaterialTheme.typography.labelLarge)
                        (before - now).forEach { Text("− $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        (now - before).forEach { Text("+ $it", style = MaterialTheme.typography.bodySmall, color = kr.signal.app.ui.theme.SignalTheme.status.success) }
                    }
                }
            },
            confirmButton = {
                if (v.version != current.version) TextButton(onClick = {
                    scope.launch { app.store.rules.restore(v.ruleId, v.version)?.let(onRestored) }; open = null
                }) { Text("이 버전으로 되돌리기") }
            },
            dismissButton = { TextButton(onClick = { open = null }) { Text("닫기") } },
        )
    }
}
