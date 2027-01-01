package kr.signal.app

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.codebywoochan.signalkit.storage.KeystoreHmacHasher
import io.github.codebywoochan.signalkit.storage.StoreConfig
import io.github.codebywoochan.signalkit.testing.SyntheticBench

/**
 * 디버그 빌드 전용 개발 도구(release 소스셋에는 빈 구현).
 * 실제 단말 성능 측정: 사용자 DB 와 분리된 signalkit-bench.db 를 만들고 끝나면 삭제한다. 결과는 숫자만.
 * adb: adb shell am start -n kr.signal.app/.MainActivity --ez signalkit.bench true → adb logcat -s SignalKitBench
 */
object DevTools {
    const val available = true
    private const val DB = "signalkit-bench.db"
    private const val ALIAS = "signalkit_bench_hmac"
    private val config = StoreConfig(databaseName = DB, settingsName = "signalkit_bench_settings", keystoreAlias = ALIAS)

    suspend fun runBench(app: SignalKitApp, out: (String) -> Unit) = withContext(Dispatchers.IO) {
        fun emit(s: String) { Log.i("SignalKitBench", s); out(s) }
        emit("기기: ${android.os.Build.MODEL} / Android ${android.os.Build.VERSION.RELEASE}")
        for ((events, rules) in listOf(1_000 to 10, 1_000 to 50, 1_000 to 100, 10_000 to 10)) {
            app.deleteDatabase(DB)
            val b = SyntheticBench(app, KeystoreHmacHasher(ALIAS), config)
            b.seedRules(rules)
            val (lat, outcomes) = b.ingest(events)
            emit("수집 이벤트 $events / 규칙 $rules: ${SyntheticBench.format(lat)} 결과=$outcomes")
            emit("  재처리 200건: ${b.reingest(events, 200)} (모두 DUPLICATE 여야 함)")
            emit("  저장 건수 ${b.eventCount()} / DB ${app.getDatabasePath(DB).length() / 1024}KB / 메모리 %.1fMB".format(b.usedMemoryMb()))
        }
        app.deleteDatabase(DB)
        val b = SyntheticBench(app, KeystoreHmacHasher(ALIAS), config)
        b.seedRules(10)
        for (n in listOf(1_000, 9_000, 90_000)) {
            b.bulkInsert(n)
            emit("검색 ${b.eventCount()}건: " + b.queries().entries.joinToString(", ") { "${it.key} %.1fms".format(it.value) })
        }
        app.deleteDatabase(DB)
        app.deleteSharedPreferences("signalkit_bench_settings")
        runCatching { java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
        emit("완료(측정 DB·설정·측정용 키 삭제됨)")
    }
}
