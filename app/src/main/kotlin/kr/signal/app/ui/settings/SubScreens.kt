package kr.signal.app.ui.settings

import kr.signal.collector.LegacyComponents
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import kr.signal.app.ui.components.SignalChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.signal.app.SenderPreset
import kr.signal.app.SenderPresets
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.Tab
import kr.signal.app.ui.components.AppIcon
import kr.signal.app.ui.components.ConfirmationDialog
import kr.signal.app.ui.components.EmptyState
import kr.signal.app.ui.components.NoticeBox
import kr.signal.app.ui.components.SearchField
import kr.signal.app.ui.components.SectionHeader
import kr.signal.app.ui.components.SettingRow
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.SurfaceCard
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.formatCount
import kr.signal.app.ui.formatDate
import kr.signal.app.ui.formatPhone
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.SignalNotificationListener
import io.github.codebywoochan.signalkit.core.SensitiveContentDetector
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

// ---------------- 허용 발신번호 ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendersScreen(app: SignalKitApp, nav: Nav) {
    val tick by app.settings.changes().collectAsState(0)
    val allowed = remember(tick) { app.settings.allowedSenders().sorted() }
    var input by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<String?>(null) }
    fun add() {
        val n = app.settings.setSenderAllowed(input, true)
        note = if (n.isEmpty()) "올바른 번호가 아니에요" else "${formatPhone(n)} 추가됨"
        if (n.isNotEmpty()) input = ""
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            SurfaceCard {
                OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("발신번호 추가") },
                    placeholder = { Text("예: 1588-0000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                    trailingIcon = { IconButton(onClick = { add() }, enabled = input.isNotBlank()) { Icon(Icons.Filled.Add, "추가") } })
                note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.height(Spacing.s))
                TextButton(onClick = { nav.push(Screen.SenderDiscovery) }) { Text("문자함에서 찾기 →") }
            }
        }
        item { SectionHeader("허용한 번호 ${allowed.size}개") }
        item {
            SurfaceCard(contentPadding = PaddingValues(vertical = Spacing.xs)) {
                if (allowed.isEmpty()) EmptyState("허용한 번호가 없어요", "번호를 추가하거나 아래 금융기관을 선택하세요.")
                allowed.forEachIndexed { i, n ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = Spacing.l), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(formatPhone(n), SenderPresets.ownerOf(n)?.name, trailing = {
                        IconButton(onClick = { removing = n }) { Icon(Icons.Filled.Close, "삭제", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    })
                }
            }
        }
        item { SectionHeader("금융기관에서 선택") }
        item {
            SurfaceCard {
                Text("거래 알림 번호 (사용자 확인)", style = MaterialTheme.typography.labelLarge)
                PresetChips(app, allowed, SenderPreset.Kind.TRANSACTION)
                Spacer(Modifier.height(Spacing.m))
                Text("대표번호 · 보안 안내 (거래 알림 번호 아님 또는 미확인)", style = MaterialTheme.typography.labelLarge)
                PresetChips(app, allowed, SenderPreset.Kind.NOTICE)
                Spacer(Modifier.height(Spacing.s))
                Text("실제 알림 문자가 다른 번호로 오면 그 번호를 직접 추가하세요. RCS(채팅+)로 오는 경우 번호를 추가해도 받을 수 없고, 설정의 메시지 앱 알림 수집을 켜야 합니다.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    removing?.let { n ->
        ConfirmationDialog("번호 삭제", "${formatPhone(n)} 의 새 문자를 더 이상 수집하지 않습니다. 이미 저장된 이벤트는 유지됩니다.", "삭제",
            onConfirm = { app.settings.setSenderAllowed(n, false); removing = null }, onDismiss = { removing = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetChips(app: SignalKitApp, allowed: List<String>, kind: SenderPreset.Kind) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        SenderPresets.all.filter { it.kind == kind }.forEach { p ->
            val on = p.numbers.all { it in allowed }
            SignalChip(on, { p.numbers.forEach { app.settings.setSenderAllowed(it, !on) } }, { Text(p.name) })
        }
    }
}

// ---------------- 허용 앱 ----------------

private data class InstalledApp(val label: String, val pkg: String)

@Composable
fun AppsScreen(app: SignalKitApp) {
    val context = LocalContext.current
    val tick by app.settings.changes().collectAsState(0)
    val allowed = remember(tick) { app.settings.allowedPackages() }
    var query by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var shade by remember { mutableStateOf<List<String>?>(null) }
    var manual by remember { mutableStateOf("") }
    val messagingPkg = remember { app.settings.messagingPackage }
    LaunchedEffect(Unit) {
        installed = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = if (Build.VERSION.SDK_INT >= 33) pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            else @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)
            list.map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .filter { it.pkg != context.packageName && it.pkg != messagingPkg }.distinctBy { it.pkg }.sortedBy { it.label }
        }
    }
    val selected = installed.filter { it.pkg in allowed } + allowed.filter { p -> installed.none { it.pkg == p } }.map { InstalledApp(it, it) }
    val candidates = installed.filter { it.pkg !in allowed && (query.isBlank() || it.label.contains(query, true) || it.pkg.contains(query, true)) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            SearchField(query, { query = it }, "앱 이름 검색")
            Spacer(Modifier.height(Spacing.s))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                OutlinedButton(onClick = { shade = SignalNotificationListener.activeNotificationPackages() ?: emptyList() }) { Text("알림창에서 고르기") }
            }
            shade?.let { pkgs ->
                val c = pkgs.filter { it !in allowed && it != messagingPkg }
                Spacer(Modifier.height(Spacing.s))
                SurfaceCard(contentPadding = PaddingValues(vertical = Spacing.xs)) {
                    Text("지금 알림창에 있는 앱", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs))
                    if (c.isEmpty()) Text("추가할 앱이 없어요(알림창이 비었거나 리스너 미연결).", style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
                    c.forEach { p -> AppRow(p, SignalNotificationListener.appLabel(context, p), false) { app.settings.setPackageAllowed(p, true) } }
                }
            }
        }
        item { SectionHeader("수집 중인 앱 ${selected.size}개") }
        item {
            SurfaceCard(contentPadding = PaddingValues(vertical = Spacing.xs)) {
                if (selected.isEmpty()) Text("아직 없어요. 아래에서 앱을 추가하세요.", modifier = Modifier.padding(Spacing.l),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                selected.forEach { a -> AppRow(a.pkg, a.label, true) { app.settings.setPackageAllowed(a.pkg, false) } }
                if (messagingPkg != null) Text("메시지 앱 알림은 설정 > 수집의 별도 스위치로 관리합니다.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s))
            }
        }
        item { SectionHeader("설치된 앱") }
        items(candidates.take(200), key = { it.pkg }) { a ->
            AppRow(a.pkg, a.label, false) { app.settings.setPackageAllowed(a.pkg, true) }
        }
        item {
            Spacer(Modifier.height(Spacing.l))
            OutlinedTextField(manual, { manual = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("패키지명 직접 입력") },
                trailingIcon = { IconButton(onClick = { if (manual.isNotEmpty()) { app.settings.setPackageAllowed(manual, true); manual = "" } }) { Icon(Icons.Filled.Add, "추가") } })
        }
    }
}

@Composable
private fun AppRow(pkg: String, label: String, selected: Boolean, onToggle: () -> Unit) {
    SettingRow(label, pkg, leading = { AppIcon(pkg, label, 36.dp) }, trailing = {
        if (selected) TextButton(onClick = onToggle) { Text("제거", color = MaterialTheme.colorScheme.error) }
        else FilledTonalButton(onClick = onToggle) { Text("추가") }
    })
}

// ---------------- 민감정보 제외 키워드 ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensitiveKeywordsScreen(app: SignalKitApp) {
    val keywords by app.store.sensitiveKeywords.collectAsState()
    var input by remember { mutableStateOf("") }
    fun add() {
        val k = input.trim()
        if (k.isNotEmpty()) app.store.setSensitiveKeywords(keywords + k)
        input = ""
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            NoticeBox("이 키워드가 제목이나 본문에 있으면 규칙과 관계없이 처리하지 않고, 저장·기록하지 않습니다. 변경은 바로 적용됩니다.")
            Spacer(Modifier.height(Spacing.m))
            SurfaceCard {
                Text("직접 추가한 키워드", style = MaterialTheme.typography.titleSmall)
                if (keywords.isEmpty()) Text("없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    keywords.sorted().forEach { k -> InputChip(true, { app.store.setSensitiveKeywords(keywords - k) }, { Text(k) },
                        trailingIcon = { Icon(Icons.Filled.Close, "삭제") }) }
                }
                OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("예: 보안승인") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
                    trailingIcon = { IconButton(onClick = { add() }, enabled = input.isNotBlank()) { Icon(Icons.Filled.Add, "추가") } })
            }
            SectionHeader("기본 제외 항목")
            SurfaceCard {
                Text(SensitiveContentDetector.DEFAULT_PATTERNS.joinToString(" · ") { it.replace("\\s?", "").replace("\\b", "").replace("(entication)?", "") },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------- 데이터 관리 ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataManagementScreen(app: SignalKitApp, nav: Nav) {
    val scope = rememberCoroutineScope()
    val total by app.store.totalEvents().collectAsState(0)
    val counts by remember { app.store.logCountsSince(System.currentTimeMillis() - 30L * 86_400_000) }.collectAsState(emptyList())
    var range by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var rangeCount by remember { mutableStateOf<Int?>(null) }
    var picker by remember { mutableStateOf(false) }
    // 삭제 기준: false = 메시지 날짜(발생 시각), true = 앱에 저장한 날짜(가져온 날 등)
    var byStored by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val zone = ZoneId.systemDefault()
    fun daysAgo(d: Long) = LocalDate.now(zone).minusDays(d).atStartOfDay(zone).toInstant().toEpochMilli()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            SurfaceCard {
                Text("저장된 이벤트 ${formatCount(total)}건", style = MaterialTheme.typography.titleMedium)
                Text("DB ${kr.signal.app.ui.formatBytes(app.store.databaseBytes())} · 보관 기간 ${if (app.store.retentionDays == 0) "무기한" else "${app.store.retentionDays}일"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionHeader("최근 30일 처리 결과")
            SurfaceCard {
                if (counts.isEmpty()) Text("기록 없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                counts.sortedByDescending { it.count }.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(kr.signal.app.ui.outcomeLabel(c.kind), Modifier.weight(1f))
                        Text(formatCount(c.count))
                    }
                }
                TextButton(onClick = { nav.push(Screen.Diagnostics()) }) { Text("상세 로그 보기") }
            }
            SectionHeader("기간별 삭제")
            SurfaceCard {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    SignalChip(!byStored, { byStored = false; message = null }, { Text("메시지 날짜") })
                    SignalChip(byStored, { byStored = true; message = null }, { Text("저장한 날짜") })
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(if (byStored) "앱에 저장된 날짜 기준입니다. 과거 문자 가져오기는 가져온 날 저장됩니다."
                     else "문자·알림을 받은 날짜 기준입니다. 가져온 과거 문자는 원래 받은 날짜로 계산됩니다.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Spacing.s))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    if (byStored) {
                        OutlinedButton(onClick = { range = daysAgo(0) to daysAgo(-1) }) { Text("오늘 저장분") }
                    } else {
                        OutlinedButton(onClick = { range = 0L to daysAgo(90) }) { Text("90일 이전") }
                        OutlinedButton(onClick = { range = 0L to daysAgo(365) }) { Text("1년 이전") }
                    }
                    OutlinedButton(onClick = { picker = true }) { Text("직접 지정") }
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = Spacing.s)) }
            }
        }
    }
    LaunchedEffect(range, byStored) {
        rangeCount = null   // 이전 건수가 잠깐 보이지 않게
        rangeCount = range?.let { if (byStored) app.store.countStoredInRange(it.first, it.second) else app.store.countInRange(it.first, it.second) }
    }
    val r = range
    val n = rangeCount
    if (r != null && n != null) {
        ConfirmationDialog("기간 삭제",
            (if (byStored) "저장한 날짜 " else "메시지 날짜 ") +
            (if (r.first == 0L) "${formatDate(r.second)} 이전" else "${formatDate(r.first)} ~ ${formatDate(r.second - 1)}") +
                " 이벤트 ${formatCount(n)}건과 추출값을 삭제합니다. 되돌릴 수 없습니다." +
                (if (n == 0) "\n\n해당 기간에 이벤트가 없습니다." + (if (!byStored) " 가져온 문자를 지우려면 '저장한 날짜'를 선택하세요." else "") else ""),
            "삭제", onConfirm = {
                scope.launch {
                    val d = if (byStored) app.store.deleteStoredInRange(r.first, r.second) else app.store.deleteInRange(r.first, r.second)
                    message = "${formatCount(d)}건 삭제했어요"
                }
                range = null
            }, onDismiss = { range = null }, destructive = n > 0)
    }
    if (picker) {
        val ps = rememberDateRangePickerState()
        DatePickerDialog(onDismissRequest = { picker = false }, confirmButton = {
            TextButton(onClick = {
                fun local(utc: Long) = java.time.Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
                val s = ps.selectedStartDateMillis?.let(::local)
                val e = (ps.selectedEndDateMillis ?: ps.selectedStartDateMillis)?.let(::local)
                if (s != null && e != null) range = s to e + 86_400_000L
                picker = false
            }) { Text("확인") }
        }, dismissButton = { TextButton(onClick = { picker = false }) { Text("취소") } }) { DateRangePicker(ps, Modifier.weight(1f)) }
    }
}

// ---------------- 초기 설정 ----------------

@Composable
fun SetupScreen(app: SignalKitApp, nav: Nav) {
    val context = LocalContext.current
    val status = kr.signal.app.ui.rememberSystemStatus(app)
    val smsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)) {
        item {
            SurfaceCard(contentPadding = PaddingValues(vertical = Spacing.xs)) {
                status.steps.forEachIndexed { i, s ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = Spacing.l), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(s.title, if (s.required) null else "선택", trailing = {
                        if (s.done) StatusBadge("완료", Tone.Success) else FilledTonalButton(onClick = {
                            when (s.key) {
                                "notification" -> context.startActivity(io.github.codebywoochan.signalkit.collector.CollectorPermissions.notificationAccessSettings(context, LegacyComponents.notificationListener))
                                "sms" -> smsLauncher.launch(android.Manifest.permission.RECEIVE_SMS)
                                "sources" -> nav.push(Screen.Senders)
                                "rules" -> nav.go(Tab.RULES)
                                "enable" -> app.settings.setCollectionEnabled(true)
                                "battery" -> io.github.codebywoochan.signalkit.collector.BackgroundStatus.requestIgnoreBatteryOptimizations(context)
                            }
                        }) { Text("설정") }
                    })
                }
            }
            Spacer(Modifier.height(Spacing.m))
            NoticeBox("알림 접근·문자 권한이 회색으로 막혀 있으면: 설정 > 애플리케이션 > SignalKit > ⋮ > 제한된 설정 허용 후 다시 시도하세요.")
        }
    }
}

