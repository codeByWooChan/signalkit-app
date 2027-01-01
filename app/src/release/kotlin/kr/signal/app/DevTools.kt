package kr.signal.app

/** release 빌드에는 개발 도구를 넣지 않는다(성능 측정 모듈 미포함). */
object DevTools {
    const val available = false
    @Suppress("UNUSED_PARAMETER")
    suspend fun runBench(app: SignalKitApp, out: (String) -> Unit) {}
}
