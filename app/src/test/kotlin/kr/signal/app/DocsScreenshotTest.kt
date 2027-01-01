package kr.signal.app

import android.Manifest
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.github.codebywoochan.signalkit.core.CollectionPath
import io.github.codebywoochan.signalkit.core.RawSignal
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.storage.EventFilter
import io.github.codebywoochan.signalkit.storage.RunOptions
import kotlinx.coroutines.runBlocking
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.Tab
import kr.signal.app.ui.theme.SignalTheme
import io.github.codebywoochan.signalkit.storage.insertSyntheticRows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * README·GALLERY 용 스크린샷(공개 문서 전용 가상 데이터).
 * 실제 Compose 화면을 그대로 렌더링한다. 실제 개인정보·금융정보는 쓰지 않는다:
 * 발신번호는 1588-0000, 앱은 com.example.*, 상호는 "가상·예시" 접두어, 운송장 번호는 명백한 가짜 값.
 * 결과: app/build/docs-screenshots/(PNG 원본 + 720px WebP) → scripts/update-readme-screenshots.sh 로 WebP 를 docs/screenshots/ 에 복사.
 * 실행: ./gradlew :app:testDebugUnitTest --tests '*DocsScreenshotTest*'
 */
/** 테스트마다 SDK 싱글턴을 초기화해 화면마다 같은 가상 데이터만 보이게 한다(프로세스 재생성 흉내) */
class DocsApp : SignalKitApp() {
    override fun createHasher(): io.github.codebywoochan.signalkit.core.KeyHasher = io.github.codebywoochan.signalkit.core.Sha256Hasher
    @OptIn(io.github.codebywoochan.signalkit.core.SignalKitTestingApi::class)
    override fun onCreate() { io.github.codebywoochan.signalkit.SignalKit.resetForTesting(); super.onCreate() }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = DocsApp::class, qualifiers = "w412dp-h915dp-xxhdpi")
class DocsScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<DocsApp>()
    private val out = File("build/docs-screenshots").apply { mkdirs() }

    private val card = "1588-0000"
    private fun sms(body: String, minutesAgo: Long) = (System.currentTimeMillis() - minutesAgo * 60_000).let {
        RawSignal(CollectionPath.SMS_REALTIME, null, null, "15880000", null, body, it, it)
    }
    private fun push(pkg: String, appName: String, body: String, minutesAgo: Long) = (System.currentTimeMillis() - minutesAgo * 60_000).let {
        RawSignal(CollectionPath.PUSH_REALTIME, pkg, appName, null, appName, body, it, it, (minutesAgo % 1000).toInt(), "$pkg:$minutesAgo")
    }

    /** 가상 앱(이름·아이콘). 실제 단말처럼 패키지명 대신 앱 이름·아이콘이 보이게 한다 */
    private val demoApps = listOf(
        Triple("com.example.bank", "가상은행", 0xFF16A34A.toInt()),
        Triple("com.example.pay", "예시페이", 0xFF7C3AED.toInt()),
        Triple("com.example.parcel", "예시택배", 0xFFB45309.toInt()),
        Triple("com.example.music", "예시뮤직", 0xFF0D9488.toInt()),
    )

    private fun installDemoApp(pkg: String, label: String, color: Int) {
        val info = android.content.pm.PackageInfo().apply {
            packageName = pkg
            applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = pkg; nonLocalizedLabel = label; name = label }
        }
        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(info)
        // 단색 둥근 사각형 + 흰 원(가상 아이콘)
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).apply {
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            drawRoundRect(0f, 0f, 96f, 96f, 26f, 26f, paint)
            paint.color = android.graphics.Color.WHITE
            drawCircle(48f, 48f, 18f, paint)
        }
        pm.setApplicationIcon(pkg, android.graphics.drawable.BitmapDrawable(app.resources, bmp))
    }

    /** SDK 가 앱 이름을 프로세스 단위로 캐시하므로(다른 테스트 클래스가 먼저 패키지명으로 채울 수 있음) 비운다 — 테스트 전용 */
    private fun clearAppLabelCache() {
        val companion = io.github.codebywoochan.signalkit.collector.SignalNotificationListener::class.java.getDeclaredField("labels")
            .apply { isAccessible = true }
        (companion.get(null) as MutableMap<*, *>).clear()
    }

    /** 공개 문서용 가상 데이터: 카드 승인·취소, 입금·출금, 간편결제, 택배, 정기결제 */
    private fun seedDemo() = runBlocking {
        val s = app.settings
        clearAppLabelCache()
        s.setCollectionEnabled(true)
        s.setSenderAllowed(card, true)
        demoApps.forEach { (pkg, label, color) -> installDemoApp(pkg, label, color); s.setPackageAllowed(pkg, true) }
        app.prefs.updateSetupCollapsed(true)
        // 알림 접근 허용·리스너 연결 상태(실제 단말 설정과 같은 값)를 흉내
        val listener = android.content.ComponentName(app, kr.signal.collector.SignalNotificationListener::class.java)
        android.provider.Settings.Secure.putString(app.contentResolver, "enabled_notification_listeners", listener.flattenToString())
        runCatching { org.robolectric.Robolectric.buildService(kr.signal.collector.SignalNotificationListener::class.java).create().get().onListenerConnected() }
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
        RuleTemplates.templates.filter { it.title in setOf("신용카드 승인", "신용카드 취소", "은행 입금", "은행 출금", "간편결제", "택배 배송", "정기결제") }
            .forEach { app.store.rules.save(it.rule.copy(enabled = true)) }
        val day = 24 * 60L
        val store = app.store
        listOf(
            sms("[가상카드] 승인 12,300원 일시불 가상커피 누적 340,000원", 8),
            push("com.example.pay", "예시페이", "예시페이 결제완료 15,000원 가상서점", 42),
            push("com.example.bank", "가상은행", "입금 250,000원 가상회사 잔액 1,204,500원", 95),
            sms("[가상카드] 승인 4,500원 일시불 가상편의점 누적 327,700원", 180),
            push("com.example.parcel", "예시택배", "예시택배 배송완료 운송장 100000000000", 260),
            push("com.example.bank", "가상은행", "출금 58,000원 가상통신 잔액 954,500원", day + 30),
            sms("[가상카드] 승인취소 4,500원 가상편의점", day + 90),
            push("com.example.music", "예시뮤직", "예시뮤직 정기결제 10,900원 구독이 갱신되었습니다", day + 300),
            sms("[가상카드] 승인 89,000원 3개월 가상마트 누적 323,200원", 3 * day),
            push("com.example.bank", "가상은행", "입금 1,200,000원 가상급여 잔액 1,262,500원", 4 * day),
        ).forEach { store.accept(it) }
        // 지난 6일 수집 추이(가상 카드 승인 기록, 저장 시각 = 발생 시각)
        val approvalRule = store.rules.allRules().first { it.name == "신용카드 승인" }.id
        val now = System.currentTimeMillis()
        val perDay = listOf(3, 5, 2, 4, 6, 3)
        @OptIn(io.github.codebywoochan.signalkit.core.SignalKitTestingApi::class)
        store.insertSyntheticRows(perDay.flatMapIndexed { d, n ->
            (0 until n).map { i -> io.github.codebywoochan.signalkit.storage.SyntheticRow(true, "15880000",
                now - (d + 1) * 86_400_000L - i * 3_600_000L, "금액", listOf(8_900L, 15_000L, 32_500L, 6_700L, 48_000L, 12_000L)[(d + i) % 6]) }
        }, approvalRule, "demo")
        // 제외 사례(진단 화면용): 규칙 불일치 1건
        store.accept(push("com.example.pay", "예시페이", "이번 주 혜택을 확인하세요", 30))
        // 과거 문자 가져오기 1건
        val t = System.currentTimeMillis() - 6 * day * 60_000
        store.accept(RawSignal(CollectionPath.SMS_HISTORY, null, null, "15880000", null, "[가상카드] 승인 23,000원 일시불 가상식당 누적 234,200원", t, t),
            RunOptions(explicitUserAction = true))
    }

    private fun settle(rounds: Int = 15) = repeat(rounds) { Thread.sleep(80); compose.mainClock.advanceTimeBy(200); compose.waitForIdle() }

    private fun render(nav: Nav, dark: Boolean = false) {
        compose.setContent { SignalTheme(dark = dark) { SignalKitRoot(app, nav) } }
        settle()
    }

    /** 원본 PNG 와 문서용 WebP(가로 720px, 손실 압축 92) 저장 */
    private fun save(name: String) {
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val w = 720; val h = bmp.height * w / bmp.width
        val small = Bitmap.createScaledBitmap(bmp, w, h, true)
        File(out, "$name.webp").outputStream().use { small.compress(Bitmap.CompressFormat.WEBP_LOSSY, 92, it) }
    }

    private fun shot(name: String, dark: Boolean = false, nav: Nav = Nav()) { seedDemo(); render(nav, dark); save(name) }

    @Test fun dashboard() = shot("dashboard")
    @Test fun dashboardDark() = shot("dashboard-dark", dark = true)
    @Test fun dashboardTrend() {
        seedDemo()
        val nav = Nav()
        render(nav)
        compose.runOnIdle { runBlocking { nav.homeList.scrollToItem(3) } }   // 최근 이벤트 목록 아래 수집 추이
        settle(6)
        save("dashboard-trend")
    }
    @Test fun events() = shot("events", nav = Nav().apply { tab = Tab.EVENTS })
    @Test fun eventsDark() = shot("events-dark", dark = true, nav = Nav().apply { tab = Tab.EVENTS })
    @Test fun eventSearch() = shot("event-search", nav = Nav().apply { tab = Tab.EVENTS; events.query = "가상은행" })
    @Test fun rules() = shot("rules", nav = Nav().apply { tab = Tab.RULES })
    @Test fun settings() = shot("settings", nav = Nav().apply { tab = Tab.SETTINGS })
    @Test fun diagnostics() = shot("diagnostics", nav = Nav().apply { push(Screen.Diagnostics()) })
    @Test fun smsImport() = shot("import", nav = Nav().apply { tab = Tab.IMPORT })

    @Test fun eventDetail() {
        seedDemo()
        val id = runBlocking { app.store.listEvents(EventFilter(), 50).first { e -> e.fields.any { it.value == "12300" } }.id }
        render(Nav().apply { push(Screen.EventDetail(id)) }); save("event-detail")
    }

    @Test fun ruleEditor() {
        seedDemo()
        val id = runBlocking { app.store.rules.allRules().first { it.name == "신용카드 승인" }.id }
        render(Nav().apply { push(Screen.RuleEditor(id)) }); save("rule-editor")
    }

    @Test fun ruleTester() {
        seedDemo()
        render(Nav().apply { tab = Tab.RULES })
        compose.onNodeWithText("규칙 테스트").performClick(); settle(5)
        compose.onNodeWithText("발신번호").performTextInput(card)
        compose.onNodeWithText("본문").performTextInput("[가상카드] 승인 12,300원 일시불 가상커피 누적 340,000원")
        compose.onNodeWithText("테스트").performClick()
        settle(10)
        save("rule-tester")
        // 결과: 규칙별 결과의 추출된 값까지 스크롤
        compose.onNodeWithText("누적금액:", substring = true).performScrollTo()
        settle(6)
        save("rule-tester-result")
    }
}
