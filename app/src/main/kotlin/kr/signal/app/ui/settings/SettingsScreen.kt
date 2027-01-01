package kr.signal.app.ui.settings

import kr.signal.collector.LegacyComponents
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import kotlinx.coroutines.launch
import kr.signal.app.BuildConfig
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.components.ConfirmationDialog
import kr.signal.app.ui.components.SettingRow
import kr.signal.app.ui.components.SettingsGroup
import kr.signal.app.ui.components.StatusBadge
import kr.signal.app.ui.components.ToggleRow
import kr.signal.app.ui.components.Tone
import kr.signal.app.ui.formatBytes
import kr.signal.app.ui.formatCount
import kr.signal.app.ui.policyDescription
import kr.signal.app.ui.policyLabel
import kr.signal.app.ui.rememberSystemStatus
import kr.signal.app.ui.relativeTime
import kr.signal.app.ui.theme.Spacing
import io.github.codebywoochan.signalkit.collector.BackgroundStatus
import io.github.codebywoochan.signalkit.collector.CollectorPermissions
import io.github.codebywoochan.signalkit.collector.ListenerConnection
import io.github.codebywoochan.signalkit.collector.SignalNotificationListener
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.rules.StoragePolicy
import io.github.codebywoochan.signalkit.storage.Checkpoints

@Composable
fun SettingsScreen(app: SignalKitApp, nav: Nav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status = rememberSystemStatus(app)
    val total by app.store.totalEvents().collectAsState(0)
    val checkpoints by app.store.checkpoints().collectAsState(emptyList())
    val keywords by app.store.sensitiveKeywords.collectAsState()
    val cp = checkpoints.associate { it.key to it.value }
    var retention by remember { mutableIntStateOf(app.store.retentionDays) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var permTick by remember { mutableIntStateOf(0) }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permTick++ }
    val readLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permTick++ }
    val messagingLabel = remember { app.settings.messagingPackage?.let { SignalNotificationListener.appLabel(app, it) } ?: "메시지 앱" }

    LazyColumn(state = nav.settingsList, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xxxl)) {
        item {
            SettingsGroup("수집") {
                ToggleRow("수집", if (status.collectionEnabled) "새 문자·알림을 처리합니다" else "일시정지됨", status.collectionEnabled) {
                    app.settings.setCollectionEnabled(it)
                }
                Divider()
                ToggleRow("문자(SMS) 수집", "허용한 발신번호의 새 문자", status.smsEnabled) { app.settings.setSourceEnabled(SourceType.SMS, it) }
                Divider()
                ToggleRow("앱 알림 수집", "허용한 앱의 알림", status.pushEnabled) { app.settings.setSourceEnabled(SourceType.PUSH, it) }
                Divider()
                ToggleRow("$messagingLabel 알림 수집", "RCS(채팅+) 등 문자 알림. 켜면 모든 문자 알림이 규칙 검사를 거칩니다",
                    status.messagingEnabled) { on -> if (on) dialog = "messaging" else app.settings.setMessagingAppEnabled(false) }
                Divider()
                SettingRow("허용 발신번호", "${status.allowedSenders}개", showChevron = true) { nav.push(Screen.Senders) }
                Divider()
                SettingRow("허용 앱", "${status.allowedApps}개", showChevron = true) { nav.push(Screen.Apps) }
            }
        }
        item {
            SettingsGroup("권한 및 상태") {
                PermissionRow("문자 수신 권한", status.receiveSmsGranted) { smsLauncher.launch(Manifest.permission.RECEIVE_SMS) }
                Divider()
                PermissionRow("기존 문자 조회 권한", status.readSmsGranted, "과거 문자 가져오기에만 사용") { readLauncher.launch(Manifest.permission.READ_SMS) }
                Divider()
                PermissionRow("알림 접근", status.notificationAccessGranted) {
                    context.startActivity(CollectorPermissions.notificationAccessSettings(context, LegacyComponents.notificationListener))
                }
                Divider()
                SettingRow("알림 리스너", "연결 ${relativeTime(cp[Checkpoints.LISTENER_CONNECTED_AT])} · 해제 ${relativeTime(cp[Checkpoints.LISTENER_DISCONNECTED_AT])}",
                    trailing = {
                        StatusBadge(when (status.listener) { ListenerConnection.CONNECTED -> "연결됨"; ListenerConnection.DISCONNECTED -> "끊김"; else -> "확인 안 됨" },
                            when (status.listener) { ListenerConnection.CONNECTED -> Tone.Success; ListenerConnection.DISCONNECTED -> Tone.Danger; else -> Tone.Warning })
                    }) { nav.push(Screen.Diagnostics()) }
                Divider()
                PermissionRow("배터리 최적화 예외", status.batteryExempt, "백그라운드 수집 유지") { BackgroundStatus.requestIgnoreBatteryOptimizations(context) }
                if (BackgroundStatus.isSamsung) {
                    Divider()
                    SettingRow("삼성 절전 예외 앱", "목록에 없으면 이미 '제한 없음' 상태일 수 있어요", showChevron = true) {
                        BackgroundStatus.openSamsungNeverSleepingApps(context)
                    }
                }
                Divider()
                SettingRow("앱 정보", "권한 회수, 제한된 설정 허용", showChevron = true) { context.startActivity(CollectorPermissions.appDetailsSettings(context)) }
            }
        }
        item {
            SettingsGroup("개인정보") {
                SettingRow("저장 방식", "규칙마다 선택 · 기본은 추출값만 저장", showChevron = true) { dialog = "policy" }
                Divider()
                SettingRow("민감정보 제외 키워드", "기본(인증번호·OTP·비밀번호 등) + 직접 추가 ${keywords.size}개", showChevron = true) { nav.push(Screen.SensitiveKeywords) }
                Divider()
                SettingRow("마스킹 정책", "가린 본문 저장 시 가리는 항목", showChevron = true) { dialog = "mask" }
                Divider()
                SettingRow("데이터 보관 기간", if (retention == 0) "무기한" else "${retention}일 (이벤트 발생 시각 기준)", showChevron = true) { dialog = "retention" }
                Divider()
                ToggleRow("최근 검색어 저장", "검색어에 금액·가맹점이 들어갈 수 있어 기본은 꺼짐", app.prefs.saveRecentSearches) { app.prefs.updateSaveRecentSearches(it) }
                Divider()
                ToggleRow("화면 캡처 허용", "금융 내용이 캡처될 수 있어 기본은 꺼짐. 켜도 최근 앱 미리보기는 가려짐", app.prefs.allowScreenCapture) { app.prefs.updateAllowScreenCapture(it) }
            }
        }
        item {
            SettingsGroup("데이터 관리") {
                SettingRow("저장된 이벤트", "${formatCount(total)}건 · DB ${formatBytes(app.store.databaseBytes())}", showChevron = true) { nav.push(Screen.DataManagement) }
                Divider()
                SettingRow("중복·오류 통계", "처리 로그(최근 30일, 내용 미기록)", showChevron = true) { nav.push(Screen.Diagnostics()) }
            }
        }
        item {
            SettingsGroup("위험 영역") {
                SettingRow("수집 데이터 전체 삭제", "이벤트 ${formatCount(total)}건과 처리 로그 삭제 · 규칙과 설정은 유지",
                    titleColor = MaterialTheme.colorScheme.error) { dialog = "deleteAll" }
            }
        }
        item {
            SettingsGroup("앱 정보") {
                SettingRow("버전", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_TYPE}")
                Divider()
                SettingRow("초기 설정 다시 보기", showChevron = true) { app.prefs.updateSetupCollapsed(false); nav.push(Screen.Setup) }
                Divider()
                SettingRow("개발자 진단", "리스너·체크포인트·처리 로그·알림 구조", showChevron = true) { nav.push(Screen.Diagnostics()) }
            }
        }
    }

    when (dialog) {
        "messaging" -> ConfirmationDialog(
            "$messagingLabel 알림 수집",
            "RCS(채팅+)처럼 표준 문자로 오지 않는 메시지를 알림으로 받습니다.\n\n" +
                "· 모든 문자 알림이 기기 안에서 규칙 검사를 거치고, 규칙에 맞는 것만 저장됩니다.\n" +
                "· 일반 문자로도 오는 메시지는 '문자'와 '알림' 두 건으로 저장될 수 있습니다.\n" +
                "· 메시지 앱 알림이라고 모두 RCS 는 아닙니다.\n" +
                "· 규칙에서 '알림 제목(발신자 표시명)' 조건으로 범위를 좁히는 것을 권장합니다.",
            "켜기", onConfirm = { app.settings.setMessagingAppEnabled(true); dialog = null }, onDismiss = { dialog = null })
        "deleteAll" -> ConfirmationDialog("전체 삭제", "이벤트 ${formatCount(total)}건, 추출값, 처리 로그를 모두 삭제합니다. 규칙·규칙 기록·허용 목록은 유지됩니다. 되돌릴 수 없습니다.",
            "모두 삭제", onConfirm = { scope.launch { app.store.deleteAllEvents() }; dialog = null }, onDismiss = { dialog = null }, destructive = true)
        "policy" -> InfoDialog("저장 방식", { dialog = null }) {
            StoragePolicy.entries.forEach { p ->
                Text(policyLabel(p), style = MaterialTheme.typography.titleSmall)
                Text(policyDescription(p), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Spacing.s))
            }
            Text("여러 규칙이 일치하면: '저장하지 않음'이 아닌 규칙이 하나라도 있으면 저장하고, 그중 '가린 본문'이 있으면 가린 본문도 저장합니다. '저장하지 않음' 규칙의 추출값은 저장되지 않습니다.",
                style = MaterialTheme.typography.bodySmall)
        }
        "mask" -> InfoDialog("마스킹 정책", { dialog = null }) {
            Text("'가린 본문도 저장' 규칙에서 다음을 '*'로 가립니다.\n· 이메일\n· 하이픈·공백으로 이어진 8자리 이상 숫자(전화·계좌·카드번호)\n· 4자리 이상 연속 숫자(운송장·인증번호 등)\n\n" +
                "쉼표가 있는 금액(35,000원)은 유지합니다. 이름과 주소는 형식이 일정하지 않아 자동으로 가리지 못합니다.\n\n" +
                "추출 필드는 사용자가 지정한 값이므로 가리지 않습니다. 대신 본문 대부분이나 120자 넘는 값을 정규식으로 그대로 추출하는 필드는 저장하지 않습니다(저장 방식 우회 방지).",
                style = MaterialTheme.typography.bodyMedium)
        }
        "retention" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text("데이터 보관 기간") }, text = {
            Column {
                listOf(30, 90, 180, 365, 730, 0).forEach { d ->
                    Row(Modifier.fillMaxWidth().selectable(retention == d, role = Role.RadioButton) {
                        retention = d; app.store.retentionDays = d
                        scope.launch { app.store.purgeExpired() }; dialog = null
                    }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(retention == d, null)
                        Text(if (d == 0) "무기한" else if (d >= 365) "${d / 365}년" else "${d}일", Modifier.padding(start = Spacing.s))
                    }
                }
                Text("기간이 지난 이벤트는 자동으로 삭제됩니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }, confirmButton = { TextButton(onClick = { dialog = null }) { Text("닫기") } })
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(start = Spacing.l), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun PermissionRow(title: String, granted: Boolean, subtitle: String? = null, onRequest: () -> Unit) {
    SettingRow(title, subtitle, trailing = { StatusBadge(if (granted) "허용됨" else "허용 필요", if (granted) Tone.Success else Tone.Warning) },
        onClick = if (granted) null else onRequest)
}

@Composable
private fun InfoDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Column { content() } },
        confirmButton = { TextButton(onClick = onDismiss) { Text("확인") } })
}
