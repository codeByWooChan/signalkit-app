package kr.signal.collector

/*
 * 기존 컴포넌트 이름 유지용 호환 클래스(v0.6.0, SDK 분리).
 * 알림 접근 권한은 Manifest 의 컴포넌트 이름에 묶여 있다. SDK 패키지가 바뀌어도 이 이름을 그대로 두면
 * 사용자가 알림 접근을 다시 허용하지 않아도 된다. 동작은 전부 SDK 클래스가 한다.
 */

/** Manifest: kr.signal.collector.SignalNotificationListener (기존 이름) */
class SignalNotificationListener : io.github.codebywoochan.signalkit.collector.SignalNotificationListener()

/** Manifest: kr.signal.collector.SmsReceiver (기존 이름) */
class SmsReceiver : io.github.codebywoochan.signalkit.collector.SmsReceiver()

object LegacyComponents {
    /** 알림 접근 설정 화면·재연결 요청에 쓰는 실제 선언 컴포넌트 */
    val notificationListener: Class<*> = SignalNotificationListener::class.java
}
