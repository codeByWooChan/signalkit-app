package kr.signal.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.codebywoochan.signalkit.collector.CollectorSettings
import io.github.codebywoochan.signalkit.core.KeyHasher
import io.github.codebywoochan.signalkit.SignalKit
import io.github.codebywoochan.signalkit.storage.SignalStore
import io.github.codebywoochan.signalkit.storage.StoreConfig

/** "이 문장으로 규칙 테스트" 로 넘길 문장. 메모리에만 있고 화면에서 사용하면 비운다. */
class TesterDraft(val sourceType: io.github.codebywoochan.signalkit.core.SourceType, val origin: String, val title: String, val body: String)

/** SDK 초기화(Application.onCreate). 시스템이 리스너/리시버를 만들기 전에 실행된다. */
open class SignalKitApp : Application() {
    lateinit var kit: SignalKit
        private set
    val settings: CollectorSettings get() = kit.settings!!
    val store: SignalStore get() = kit.store!!
    lateinit var prefs: AppPrefs
        private set

    var testerDraft: TesterDraft? by mutableStateOf(null)

    /** 테스트(Robolectric)에서는 Keystore 가 없으므로 교체한다. null 이면 SDK 기본(Keystore HMAC) */
    protected open fun createHasher(): KeyHasher? = null

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        // 기본 설정 이름 = 기존 앱과 동일(DB·설정·Keystore 키 유지)
        kit = SignalKit.initialize(this) {
            useStorage(StoreConfig(), createHasher())
        }
    }
}
