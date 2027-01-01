package kr.signal.app.ui.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.insertSeparators
import androidx.paging.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.EventsUiState
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Period
import kr.signal.app.ui.Screen
import kr.signal.app.ui.components.EmptyState
import kr.signal.app.ui.components.EventRow
import kr.signal.app.ui.components.LoadingState
import kr.signal.app.ui.components.SearchField
import kr.signal.app.ui.components.SignalIcons
import kr.signal.app.ui.dayHeader
import kr.signal.app.ui.dayKey
import kr.signal.app.ui.formatPhone
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.storage.StoredEvent

private sealed interface ListRow {
    data class Header(val label: String, val key: String) : ListRow
    data class Item(val item: StoredEvent) : ListRow
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventsScreen(app: SignalKitApp, nav: Nav) {
    val st = nav.events
    var debounced by remember { mutableStateOf(st.query) }
    LaunchedEffect(st.query) { delay(300); debounced = st.query }
    var showFilters by remember { mutableStateOf(false) }
    val rules by app.store.rules.observeRules().collectAsState(emptyList())
    val messagingPkg = remember { app.settings.messagingPackage }
    val scope = rememberCoroutineScope()

    val filter = st.filter(debounced)
    val flow = remember(filter) {
        app.store.pagedEvents(filter).map { pd: PagingData<StoredEvent> ->
            pd.map<StoredEvent, ListRow> { ListRow.Item(it) }.insertSeparators { before, after ->
                val a = (after as? ListRow.Item)?.item ?: return@insertSeparators null
                val b = (before as? ListRow.Item)?.item
                if (b == null || dayKey(b.eventTime) != dayKey(a.eventTime)) {
                    ListRow.Header(dayHeader(a.eventTime), "h" + dayKey(a.eventTime))
                } else null
            }
        }.cachedIn(scope)
    }
    val rows = flow.collectAsLazyPagingItems()

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
            SearchField(
                st.query, { st.query = it }, "가맹점·금액·앱·번호 검색",
                trailing = {
                    IconButton(onClick = { showFilters = true }) {
                        BadgedBox(badge = { if (st.activeFilterCount > 0) Badge { Text("${st.activeFilterCount}") } }) {
                            Icon(SignalIcons.Filter, "필터")
                        }
                    }
                },
                onSearch = { app.prefs.addRecentSearch(st.query) },
            )
            if (st.query.isEmpty() && app.prefs.saveRecentSearches && app.prefs.recentSearches.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.padding(top = Spacing.s)) {
                    items(app.prefs.recentSearches) { q -> AssistChip(onClick = { st.query = q }, label = { Text(q) }) }
                }
            }
            // 기간 빠른 선택 + 적용 중인 조건
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.padding(top = Spacing.s)) {
                items(Period.entries) { p ->
                    SignalChip(st.period == p && !st.storedToday, { st.period = p; st.storedToday = false }, label = { Text(p.label) })
                }
            }
            if (st.activeFilterCount > 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    if (st.storedToday) InputChip(true, { st.storedToday = false }, { Text("오늘 저장 ✕") })
                    st.sourceType?.let { InputChip(true, { st.sourceType = null }, { Text((if (it == SourceType.SMS) "문자" else "알림") + " ✕") }) }
                    st.ruleId?.let { id -> InputChip(true, { st.ruleId = null }, { Text((rules.find { it.id == id }?.name ?: "규칙") + " ✕") }) }
                    st.sourcePackage?.let { InputChip(true, { st.sourcePackage = null }, { Text("앱 ✕") }) }
                    st.sender?.let { InputChip(true, { st.sender = null }, { Text(formatPhone(it) + " ✕") }) }
                    st.fieldName?.let { InputChip(true, { st.fieldName = null; st.fieldValue = "" }, { Text("$it ✕") }) }
                    if (st.minAmount.isNotBlank() || st.maxAmount.isNotBlank()) {
                        InputChip(true, { st.minAmount = ""; st.maxAmount = "" }, { Text("금액 범위 ✕") })
                    }
                    AssistChip(onClick = { st.reset() }, label = { Text("모두 지우기") })
                }
            }
        }

        when {
            rows.loadState.refresh is LoadState.Loading && rows.itemCount == 0 -> LoadingState("불러오는 중")
            rows.itemCount == 0 -> EmptyState(
                if (debounced.isNotBlank() || st.activeFilterCount > 0) "조건에 맞는 이벤트가 없어요" else "이벤트가 없어요",
                if (debounced.isNotBlank() || st.activeFilterCount > 0) "검색어나 필터를 바꿔 보세요."
                else "규칙에 맞는 문자나 알림이 오면 여기에 쌓입니다. 홈에서 수집 상태를 확인하세요.",
                action = if (st.activeFilterCount > 0 || debounced.isNotBlank()) "필터 초기화" else null,
                onAction = { st.reset(); st.query = "" },
            )
            else -> LazyColumn(state = st.listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xxxl)) {
                items(rows.itemCount, key = { i ->
                    when (val r = rows.peek(i)) { is ListRow.Header -> r.key; is ListRow.Item -> r.item.id; null -> "p$i" }
                }) { i ->
                    when (val r = rows[i]) {
                        is ListRow.Header -> Text(
                            r.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                                .padding(start = Spacing.xl, top = Spacing.l, bottom = Spacing.xs),
                        )
                        is ListRow.Item -> Box(Modifier.padding(horizontal = Spacing.s)) {
                            Box(Modifier.background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)) {
                                EventRow(r.item, { nav.push(Screen.EventDetail(r.item.id)) },
                                    isMessagingApp = r.item.sourcePackage != null && r.item.sourcePackage == messagingPkg)
                            }
                        }
                        null -> Spacer(Modifier.height(72.dp))
                    }
                    if (rows.peek(i) is ListRow.Item) Spacer(Modifier.height(Spacing.xs))
                }
            }
        }
    }

    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            FilterSheet(app, st) { showFilters = false }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(app: SignalKitApp, st: EventsUiState, onDone: () -> Unit) {
    val rules by app.store.rules.observeRules().collectAsState(emptyList())
    val packages by app.store.eventPackages().collectAsState(emptyList())
    val senders by app.store.eventSenders().collectAsState(emptyList())
    val fieldNames by app.store.fieldNames().collectAsState(emptyList())
    val numericFields by app.store.numericFieldNames().collectAsState(emptyList())

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.xl).padding(bottom = Spacing.xxl)) {
        Text("필터", style = MaterialTheme.typography.titleLarge)
        Label("기간")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Period.entries.forEach { p -> SignalChip(st.period == p && !st.storedToday, { st.period = p; st.storedToday = false }, { Text(p.label) }) }
            SignalChip(st.storedToday, { st.storedToday = !st.storedToday }, { Text("오늘 저장된 것") })
        }
        Label("출처")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            SignalChip(st.sourceType == null, { st.sourceType = null }, { Text("전체") })
            SignalChip(st.sourceType == SourceType.SMS, { st.sourceType = SourceType.SMS }, { Text("문자") })
            SignalChip(st.sourceType == SourceType.PUSH, { st.sourceType = SourceType.PUSH }, { Text("알림") })
        }
        if (rules.isNotEmpty()) {
            Label("규칙")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                rules.forEach { r -> SignalChip(st.ruleId == r.id, { st.ruleId = if (st.ruleId == r.id) null else r.id }, { Text(r.name) }) }
            }
        }
        if (packages.isNotEmpty()) {
            Label("앱")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                packages.forEach { p ->
                    val label = remember(p) { io.github.codebywoochan.signalkit.collector.SignalNotificationListener.appLabel(app, p) }
                    SignalChip(st.sourcePackage == p, { st.sourcePackage = if (st.sourcePackage == p) null else p }, { Text(label) })
                }
            }
        }
        if (senders.isNotEmpty()) {
            Label("발신번호")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                senders.forEach { s -> SignalChip(st.sender == s, { st.sender = if (st.sender == s) null else s }, { Text(formatPhone(s)) }) }
            }
        }
        if (fieldNames.isNotEmpty()) {
            Label("추출 필드")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                fieldNames.forEach { f -> SignalChip(st.fieldName == f, { st.fieldName = if (st.fieldName == f) null else f }, { Text(f) }) }
            }
            if (st.fieldName != null) {
                OutlinedTextField(st.fieldValue, { st.fieldValue = it }, Modifier.fillMaxWidth().padding(top = Spacing.s), singleLine = true,
                    label = { Text("${st.fieldName} 값 (정확히 일치, 숫자 범위만 쓰려면 비워 두기)") })
            }
        }
        Label("금액·숫자 범위" + (st.fieldName?.let { " ($it)" } ?: if (numericFields.isNotEmpty()) " (숫자 필드 전체)" else ""))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            OutlinedTextField(st.minAmount, { st.minAmount = it.filter(Char::isDigit) }, Modifier.weight(1f), singleLine = true,
                label = { Text("최소") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(st.maxAmount, { st.maxAmount = it.filter(Char::isDigit) }, Modifier.weight(1f), singleLine = true,
                label = { Text("최대") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Spacer(Modifier.height(Spacing.xl))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            OutlinedButton(onClick = { st.reset() }, modifier = Modifier.weight(1f)) { Text("초기화") }
            Button(onClick = onDone, modifier = Modifier.weight(1f)) { Text("적용") }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Spacing.l, bottom = Spacing.xs))
}

