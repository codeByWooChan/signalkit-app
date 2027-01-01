package kr.signal.app

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import kr.signal.app.ui.theme.Spacing
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.Tab
import kr.signal.app.ui.events.EventDetailScreen
import kr.signal.app.ui.events.EventsScreen
import kr.signal.app.ui.home.HomeScreen
import kr.signal.app.ui.importer.ImportScreen
import kr.signal.app.ui.importer.ImportState
import kr.signal.app.ui.importer.SenderDiscoveryScreen
import kr.signal.app.ui.rules.RuleEditorScreen
import kr.signal.app.ui.rules.RulesScreen
import kr.signal.app.ui.settings.AppsScreen
import kr.signal.app.ui.settings.DataManagementScreen
import kr.signal.app.ui.settings.DiagnosticsScreen
import kr.signal.app.ui.settings.SendersScreen
import kr.signal.app.ui.settings.SensitiveKeywordsScreen
import kr.signal.app.ui.settings.SettingsScreen
import kr.signal.app.ui.settings.SetupScreen
import kr.signal.app.ui.theme.SignalTheme

class MainActivity : ComponentActivity() {
    /**
     * 금융 알림 내용이 화면에 보일 수 있으므로 기본은 스크린샷·최근 앱 미리보기 차단(FLAG_SECURE).
     * 사용자가 캡처를 허용하면 FLAG_SECURE 를 풀되, Android 13+ 에서는 최근 앱 미리보기는 계속 가린다.
     */
    private fun applyCapturePolicy(allow: Boolean) {
        if (allow) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)   // 최근 앱 미리보기는 항상 가림
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as SignalKitApp
        applyCapturePolicy(app.prefs.allowScreenCapture)
        setContent {
            // 설정에서 바꾸면 바로 적용
            LaunchedEffect(app.prefs.allowScreenCapture) { applyCapturePolicy(app.prefs.allowScreenCapture) }
            SignalTheme { SignalKitRoot(app) }
        }
        // 디버그 빌드: adb 로 성능 측정 실행(별도 DB, 숫자만 로그)
        if (DevTools.available && intent.getBooleanExtra("signalkit.bench", false)) {
            lifecycleScope.launch { DevTools.runBench(app) {} }
        }
    }
}

private fun screenTitle(s: Screen) = when (s) {
    is Screen.EventDetail -> "이벤트 상세"
    is Screen.RuleEditor -> if (s.ruleId == 0L) "새 규칙" else "규칙 편집"
    Screen.Senders -> "허용 발신번호"
    Screen.Apps -> "허용 앱"
    Screen.SensitiveKeywords -> "민감정보 제외 키워드"
    is Screen.Diagnostics -> "상세 상태 · 진단"
    Screen.SenderDiscovery -> "금융 발신번호 찾기"
    Screen.Setup -> "초기 설정"
    Screen.DataManagement -> "데이터 관리"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignalKitRoot(app: SignalKitApp, nav: Nav = remember { Nav() }) {
    val importState = remember { ImportState() }
    val top = nav.stack.lastOrNull()
    if (top != null) BackHandler { nav.pop() } else if (nav.tab != Tab.HOME) BackHandler { nav.go(Tab.HOME) }
    // "이 문장으로 테스트" 요청이 오면 규칙 탭으로
    androidx.compose.runtime.LaunchedEffect(app.testerDraft) { if (app.testerDraft != null) nav.go(Tab.RULES) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (top == null) {
                TopAppBar(
                    title = {
                        if (nav.tab == Tab.HOME) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                kr.signal.app.ui.components.BrandMark(30.dp)
                                Spacer(Modifier.width(Spacing.s))
                                Text("SignalKit", style = MaterialTheme.typography.headlineSmall)
                            }
                        } else Text(nav.tab.label, style = MaterialTheme.typography.headlineSmall)
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            } else {
                CenterAlignedTopAppBar(
                    title = { Text(screenTitle(top), style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = { IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            }
        },
        bottomBar = {
            if (top == null) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = nav.tab == t, onClick = { nav.go(t) },
                        icon = { Icon(t.icon, null) }, label = { Text(t.label, maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        // 키보드가 올라오면 그만큼 화면을 줄여 입력창이 가려지지 않게 한다
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
            AnimatedContent(
                targetState = top ?: nav.tab,
                transitionSpec = {
                    if (targetState is Screen && initialState !is Screen || targetState is Screen && initialState is Screen)
                        (slideInHorizontally { it / 5 } + fadeIn()) togetherWith fadeOut()
                    else fadeIn() togetherWith fadeOut()
                },
                label = "screen",
            ) { target ->
                when (target) {
                    Tab.HOME -> HomeScreen(app, nav)
                    Tab.EVENTS -> EventsScreen(app, nav)
                    Tab.RULES -> RulesScreen(app, nav)
                    Tab.IMPORT -> ImportScreen(app, nav, importState)
                    Tab.SETTINGS -> SettingsScreen(app, nav)
                    is Screen.EventDetail -> EventDetailScreen(app, nav, target.eventRowId)
                    is Screen.RuleEditor -> RuleEditorScreen(app, nav, target.ruleId, target.advanced, target.templateIndex)
                    Screen.Senders -> SendersScreen(app, nav)
                    Screen.Apps -> AppsScreen(app)
                    Screen.SensitiveKeywords -> SensitiveKeywordsScreen(app)
                    is Screen.Diagnostics -> DiagnosticsScreen(app, target.logKind)
                    Screen.SenderDiscovery -> SenderDiscoveryScreen(app)
                    Screen.Setup -> SetupScreen(app, nav)
                    Screen.DataManagement -> DataManagementScreen(app, nav)
                }
            }
        }
    }
}

