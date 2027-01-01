package kr.signal.app

import android.Manifest
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kr.signal.app.ui.Nav
import kr.signal.app.ui.Screen
import kr.signal.app.ui.Tab
import kr.signal.app.ui.theme.SignalTheme
import io.github.codebywoochan.signalkit.core.CollectionPath
import io.github.codebywoochan.signalkit.core.KeyHasher
import io.github.codebywoochan.signalkit.core.RawSignal
import io.github.codebywoochan.signalkit.core.Sha256Hasher
import io.github.codebywoochan.signalkit.storage.EventFilter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Robolectric 에서는 Android Keystore 가 없으므로 SHA-256 사용 */
class TestApp : SignalKitApp() {
    override fun createHasher(): KeyHasher? = Sha256Hasher
}

/**
 * 화면 렌더링 검토용 스크린샷(가상 데이터). app/build/screenshots/ 에 PNG 저장.
 * Galaxy S25 Edge 에 가까운 412dp 폭 화면에서 라이트/다크/큰 글자/빈 화면/오류 상태를 그린다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = TestApp::class, qualifiers = "w412dp-h915dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<TestApp>()
    private val out = File("build/screenshots").apply { mkdirs() }

    private fun shot(name: String, dark: Boolean = false, fontScale: Float = 1f, nav: Nav = Nav()) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
                SignalTheme(dark = dark) { SignalKitRoot(app, nav) }
            }
        }
        // DB 비동기 로딩(Room IO 스레드)을 기다린다
        repeat(15) { Thread.sleep(80); compose.mainClock.advanceTimeBy(200); compose.waitForIdle() }
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun seed(withFailure: Boolean = false) = runBlocking {
        val s = app.settings
        s.setCollectionEnabled(true)
        s.setSenderAllowed("1588-0000", true); s.setSenderAllowed("1544-7200", true)
        s.setPackageAllowed("com.example.pay", true)
        val rules = app.store.rules
        RuleTemplates.templates.take(3).forEach { rules.save(it.rule.copy(enabled = true)) }
        val now = System.currentTimeMillis()
        val p = app.store
        val day = 86_400_000L
        val samples = listOf(
            Triple("15447200", "[가상카드] 승인 12,300원 일시불 가상커피 누적 340,000원", now - 5 * 60_000),
            Triple("15880000", "[가상은행] 입금 250,000원 가상회사 잔액 1,204,500원", now - 2 * 3_600_000),
            Triple("15447200", "[가상카드] 승인 4,500원 일시불 가상편의점 누적 327,700원", now - day - 3_600_000),
            Triple("15880000", "[가상은행] 출금 58,000원 가상통신 잔액 954,500원", now - day - 7_200_000),
            Triple("15447200", "[가상카드] 승인 89,000원 3개월 가상마트 누적 323,200원", now - 3 * day),
        )
        samples.forEach { (from, body, at) -> p.accept(RawSignal(CollectionPath.SMS_REALTIME, null, null, from, null, body, at, at)) }
        p.accept(RawSignal(CollectionPath.PUSH_REALTIME, "com.example.pay", "가상페이", null, "가상페이", "가상카드 승인 15,000원 가상서점", now - 40 * 60_000, now, 1, "k1"))
        p.accept(RawSignal(CollectionPath.PUSH_REALTIME, "com.example.pay", "가상페이", null, "가상페이", "가상카드 승인 15,000원 가상서점 (적립 150원)", now - 39 * 60_000, now, 1, "k1"))
        // 과거 가져오기에서 시각이 달라 중복 의심으로 표시되는 경우
        p.accept(RawSignal(CollectionPath.SMS_HISTORY, null, null, "15880000", null, samples[1].second, samples[1].third + 3_000, now),
            io.github.codebywoochan.signalkit.storage.RunOptions(explicitUserAction = true))
        p.accept(RawSignal(CollectionPath.SMS_REALTIME, null, null, "15880000", null, "[가상은행] 이벤트 안내", now - 10 * 60_000, now))
        if (withFailure) app.store.logLifecycle("FAILED", "SQLiteException")
    }

    @Test fun home_empty() = shot("01_home_empty")
    @Test fun home_light() { seed(); shot("02_home_light") }
    @Test fun home_scrolled() {
        seed()
        val nav = Nav()
        compose.setContent { SignalTheme { SignalKitRoot(app, nav) } }
        repeat(10) { Thread.sleep(80); compose.mainClock.advanceTimeBy(200); compose.waitForIdle() }
        compose.runOnIdle { runBlocking { nav.homeList.scrollToItem(3) } }
        repeat(5) { Thread.sleep(80); compose.mainClock.advanceTimeBy(200); compose.waitForIdle() }
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(out, "02b_home_scrolled.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun home_dark() { seed(); shot("03_home_dark", dark = true) }
    @Test fun home_largeFont() { seed(); shot("04_home_font130", fontScale = 1.3f) }
    @Test fun home_error() { seed(withFailure = true); shot("05_home_error") }
    @Test fun home_paused() { seed(); app.settings.setCollectionEnabled(false); shot("06_home_paused") }
    @Test fun events_light() { seed(); shot("07_events_light", nav = Nav().apply { tab = Tab.EVENTS }) }
    @Test fun events_dark() { seed(); shot("08_events_dark", dark = true, nav = Nav().apply { tab = Tab.EVENTS }) }
    @Test fun events_empty_filtered() { seed(); shot("09_events_empty", nav = Nav().apply { tab = Tab.EVENTS; events.query = "없는검색어" }) }
    @Test fun event_detail() {
        seed()
        val id = runBlocking { app.store.listEvents(EventFilter(), 20).first { it.duplicateSuspectOf != null }.id }
        shot("10_event_detail", nav = Nav().apply { push(Screen.EventDetail(id)) })
    }
    @Test fun rules_list() { seed(); shot("11_rules", nav = Nav().apply { tab = Tab.RULES }) }
    @Test fun rule_editor_template() { shot("12_rule_editor_simple", nav = Nav().apply { push(Screen.RuleEditor(0, templateIndex = 0)) }) }
    @Test fun rule_editor_advanced() { shot("13_rule_editor_advanced", nav = Nav().apply { push(Screen.RuleEditor(0, advanced = true, templateIndex = 0)) }) }
    @Test fun import_noPermission() { seed(); shot("14_import_no_permission", nav = Nav().apply { tab = Tab.IMPORT }) }
    @Test fun import_step1() {
        seed(); Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_SMS)
        shot("15_import_step1", nav = Nav().apply { tab = Tab.IMPORT })
    }
    @Test fun settings_light() { seed(); shot("16_settings", nav = Nav().apply { tab = Tab.SETTINGS }) }
    @Test fun settings_dark() { seed(); shot("17_settings_dark", dark = true, nav = Nav().apply { tab = Tab.SETTINGS }) }
    @Test fun diagnostics() { seed(); shot("18_diagnostics", nav = Nav().apply { push(Screen.Diagnostics()) }) }
    @Test fun senders() { seed(); shot("19_senders", nav = Nav().apply { push(Screen.Senders) }) }
}
