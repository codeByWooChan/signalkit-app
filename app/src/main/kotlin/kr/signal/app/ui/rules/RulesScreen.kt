package kr.signal.app.ui.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kr.signal.app.RuleTemplates
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.components.ConfirmationDialog
import kr.signal.app.ui.components.EmptyState
import kr.signal.app.ui.components.SearchField
import kr.signal.app.ui.components.SettingRow
import kr.signal.app.ui.components.SignalIcons
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.relativeTime
import kr.signal.app.ui.ruleSummary
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.rules.Rule

@Composable
fun RulesScreen(app: SignalKitApp, nav: Nav) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var testerFocus by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(app.testerDraft) { if (app.testerDraft != null) tab = 1 }
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            val dim = MaterialTheme.colorScheme.onSurfaceVariant
            Tab(tab == 0, { tab = 0 }, text = { Text("규칙") }, unselectedContentColor = dim)
            Tab(tab == 1, { tab = 1 }, text = { Text("규칙 테스트") }, unselectedContentColor = dim)
        }
        if (tab == 0) RuleList(app, nav) { id -> testerFocus = id; tab = 1 }
        else RuleTesterScreen(app, testerFocus)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleList(app: SignalKitApp, nav: Nav, onTest: (Long) -> Unit) {
    val rules by app.store.rules.observeRules().collectAsState(emptyList())
    val todayStart = remember { app.store.todayStart() }
    val stats by remember { app.store.rules.observeStats(todayStart) }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Rule?>(null) }
    var creating by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }

    val shown = rules.filter { query.isBlank() || it.name.contains(query, true) || ruleSummary(it).contains(query, true) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = nav.rulesList, contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.m, bottom = 96.dp)) {
            if (rules.size > 3) item { SearchField(query, { query = it }, "규칙 검색"); Spacer(Modifier.height(Spacing.m)) }
            if (rules.isEmpty()) item {
                EmptyState("규칙이 없어요", "규칙에 맞는 문자·알림만 저장됩니다. 템플릿으로 시작하거나 키워드로 간단히 만들어 보세요.",
                    SignalIcons.Rule, "템플릿에서 시작", { picking = true })
            }
            items(shown, key = { it.id }) { rule ->
                val st = stats.find { it.ruleId == rule.id }
                RuleCard(rule, st?.today ?: 0, st?.lastAt,
                    onOpen = { nav.push(Screen.RuleEditor(rule.id)) },
                    onToggle = { on -> scope.launch { app.store.rules.setEnabled(rule.id, on) } },
                    onDuplicate = { scope.launch {
                        // SDK duplicate() 와 같은 동작(꺼진 새 규칙, v1)에 한국어 이름 접미사
                        app.store.rules.get(rule.id)?.let { r ->
                            app.store.rules.save(r.copy(id = 0, name = r.name + " 복사본", enabled = false, version = 1))
                        }
                    } },
                    onTest = { onTest(rule.id) },
                    onDelete = { deleting = rule })
                Spacer(Modifier.height(Spacing.s))
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("새 규칙") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.l),
        )
    }

    if (creating) {
        ModalBottomSheet(onDismissRequest = { creating = false }) {
            Column(Modifier.padding(bottom = Spacing.xxl)) {
                Text("새 규칙 만들기", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.s))
                SettingRow("간편하게 만들기", "포함·제외 키워드로 만들기 (추천)", showChevron = true) { creating = false; nav.push(Screen.RuleEditor(0)) }
                SettingRow("템플릿에서 시작", "카드 승인, 입출금, 택배 등 예시 8종", showChevron = true) { creating = false; picking = true }
                SettingRow("고급 편집", "AND·OR·NOT 중첩 조건, 정규식, 필드 추출", showChevron = true) { creating = false; nav.push(Screen.RuleEditor(0, advanced = true)) }
            }
        }
    }
    if (picking) {
        ModalBottomSheet(onDismissRequest = { picking = false }) {
            LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xxl)) {
                item {
                    Text("템플릿", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = Spacing.xl))
                    Text("실제 메시지 형식으로 검증되지 않은 예시입니다. 꺼진 상태로 추가되며 수집 대상(앱·번호)은 바뀌지 않습니다.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.s))
                }
                items(RuleTemplates.templates.size) { i ->
                    val t = RuleTemplates.templates[i]
                    SettingRow(t.title, t.description, trailing = { StatusBadge(if (t.verified) "검증됨" else "예시 · 검증 필요", if (t.verified) Tone.Success else Tone.Warning) }) {
                        picking = false; nav.push(Screen.RuleEditor(0, templateIndex = i))
                    }
                }
            }
        }
    }
    deleting?.let { r ->
        ConfirmationDialog("규칙 삭제", "'${r.name}' 규칙을 삭제합니다. 이 규칙으로 추출된 값은 함께 삭제되고, 이벤트와 규칙 버전 기록은 남습니다.",
            "삭제", onConfirm = { scope.launch { app.store.rules.delete(r.id) }; deleting = null }, onDismiss = { deleting = null }, destructive = true)
    }
}

@Composable
private fun RuleCard(
    rule: Rule, today: Int, lastAt: Long?, onOpen: () -> Unit, onToggle: (Boolean) -> Unit,
    onDuplicate: () -> Unit, onTest: () -> Unit, onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onOpen).padding(start = Spacing.l, top = Spacing.m, bottom = Spacing.m, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .background(if (rule.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(rule.name.take(1), style = MaterialTheme.typography.titleMedium,
                color = if (rule.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(rule.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ruleSummary(rule), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("오늘 ${today}건 · 마지막 ${relativeTime(lastAt)} · v${rule.version}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        Switch(rule.enabled, onToggle)
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "더보기") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("편집") }, { menu = false; onOpen() })
                DropdownMenuItem({ Text("복제") }, { menu = false; onDuplicate() })
                DropdownMenuItem({ Text("테스트") }, { menu = false; onTest() })
                DropdownMenuItem({ Text("삭제", color = MaterialTheme.colorScheme.error) }, { menu = false; onDelete() })
            }
        }
    }
}
