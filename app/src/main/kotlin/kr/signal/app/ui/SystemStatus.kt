package kr.signal.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kr.signal.app.SignalKitApp
import kr.signal.app.ui.components.Tone
import io.github.codebywoochan.signalkit.collector.BackgroundStatus
import io.github.codebywoochan.signalkit.collector.CollectorPermissions
import io.github.codebywoochan.signalkit.collector.ListenerConnection
import io.github.codebywoochan.signalkit.collector.SignalCollector
import io.github.codebywoochan.signalkit.core.SourceType

enum class Health(val label: String, val tone: Tone) {
    OK("정상 수집 중", Tone.Success),
    CHECK("확인 필요", Tone.Warning),
    PAUSED("수집 중지", Tone.Neutral),
    ERROR("오류 발생", Tone.Danger),
}

/** 홈·설정·진단이 공유하는 현재 상태 스냅샷 */
data class SystemStatus(
    val collectionEnabled: Boolean,
    val smsEnabled: Boolean,
    val pushEnabled: Boolean,
    val messagingEnabled: Boolean,
    val receiveSmsGranted: Boolean,
    val readSmsGranted: Boolean,
    val notificationAccessGranted: Boolean,
    val listener: ListenerConnection,
    val batteryExempt: Boolean,
    val allowedApps: Int,
    val allowedSenders: Int,
    val activeRules: Int,
    val totalRules: Int,
    val recentFailureAt: Long?,
) {
    /** 시작하기 항목 */
    data class Step(val key: String, val title: String, val done: Boolean, val required: Boolean)

    val steps: List<Step>
        get() = listOf(
            Step("notification", "알림 접근 허용", notificationAccessGranted, required = true),
            Step("sms", "문자 수신 권한", receiveSmsGranted, required = false),
            Step("sources", "수집할 앱·발신번호 선택", allowedApps + allowedSenders > 0 || messagingEnabled, required = true),
            Step("rules", "규칙 1개 이상 켜기", activeRules > 0, required = true),
            Step("enable", "수집 켜기", collectionEnabled, required = true),
            Step("battery", "배터리 최적화 예외", batteryExempt, required = false),
        )

    val setupComplete: Boolean get() = steps.all { it.done || !it.required }
    val allStepsDone: Boolean get() = steps.all { it.done }

    /** 권한은 있는데 실제 리스너가 붙지 않은 상태 */
    val listenerProblem: Boolean
        get() = pushEnabled && notificationAccessGranted && listener != ListenerConnection.CONNECTED

    fun health(now: Long = System.currentTimeMillis()): Health = when {
        !collectionEnabled -> Health.PAUSED
        recentFailureAt != null && now - recentFailureAt < 6 * 3_600_000L -> Health.ERROR
        !setupComplete || listenerProblem -> Health.CHECK
        else -> Health.OK
    }

    /** 확인이 필요한 이유(사용자 문장) */
    fun issues(now: Long = System.currentTimeMillis()): List<String> = buildList {
        if (recentFailureAt != null && now - recentFailureAt < 6 * 3_600_000L) add("최근 6시간 안에 저장 실패가 있었습니다")
        if (!notificationAccessGranted) add("알림 접근 권한이 없습니다")
        else if (listenerProblem) add("알림 접근은 허용됐지만 리스너가 연결되지 않았습니다")
        if (activeRules == 0) add("켜진 규칙이 없어 아무것도 저장되지 않습니다")
        if (allowedApps + allowedSenders == 0 && !messagingEnabled) add("수집할 앱이나 발신번호가 없습니다")
    }
}

@Composable
fun rememberSystemStatus(app: SignalKitApp): SystemStatus {
    val context = LocalContext.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val tick by app.settings.changes().collectAsState(0)
    val listener by SignalCollector.listenerConnection.collectAsState()
    val rules by app.store.rules.observeRules().collectAsState(emptyList())
    val failure by app.store.lastFailureAt().collectAsState(null)
    return remember(resumed, tick, listener, rules, failure) {
        val s = app.settings
        SystemStatus(
            collectionEnabled = s.isCollectionEnabled(),
            smsEnabled = s.isSourceEnabled(SourceType.SMS),
            pushEnabled = s.isSourceEnabled(SourceType.PUSH),
            messagingEnabled = s.isMessagingAppEnabled(),
            receiveSmsGranted = CollectorPermissions.hasReceiveSms(context),
            readSmsGranted = CollectorPermissions.hasReadSms(context),
            notificationAccessGranted = CollectorPermissions.isNotificationAccessGranted(context),
            listener = listener,
            batteryExempt = BackgroundStatus.isIgnoringBatteryOptimizations(context),
            allowedApps = s.allowedPackages().size,
            allowedSenders = s.allowedSenders().size,
            activeRules = rules.count { it.enabled },
            totalRules = rules.size,
            recentFailureAt = failure,
        )
    }
}
