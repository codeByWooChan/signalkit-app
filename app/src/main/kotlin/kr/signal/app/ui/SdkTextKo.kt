package kr.signal.app.ui

import io.github.codebywoochan.signalkit.collector.Feature

/**
 * SignalKit SDK 의 영어 안내·오류 문구를 이 앱의 한국어 화면용 문구로 바꾼다.
 * SDK 는 코드(Feature·CapabilityStatus·검증 path)와 고정 영어 문구를 주고, 화면 언어는 앱이 정한다.
 * 모르는 문구는 원문을 그대로 보여준다(SdkTextKoTest 가 SDK 가 만드는 문구를 모두 확인한다).
 */
object SdkTextKo {
    fun feature(f: Feature): String = when (f) {
        Feature.SMS_REALTIME -> "새 문자(SMS) 실시간 수신"
        Feature.SMS_HISTORY -> "과거 문자 가져오기"
        Feature.MMS_HISTORY -> "과거 장문(LMS/MMS) 가져오기"
        Feature.MMS_REALTIME -> "장문(LMS/MMS) 실시간 수신"
        Feature.PUSH_REALTIME -> "앱 알림 실시간 수신"
        Feature.PUSH_RECOVERY -> "알림 누락 복구"
        Feature.RCS_REALTIME -> "RCS(채팅+) 실시간 수신"
        Feature.RCS_HISTORY -> "RCS(채팅+) 과거 가져오기"
        Feature.BACKGROUND -> "백그라운드 상시 수집"
    }

    private val exact = mapOf(
        // 기능 상태(Capabilities)
        "READ_SMS permission required" to "READ_SMS 권한이 필요합니다",
        "No allowed senders" to "허용 발신번호가 없습니다",
        "Reads only the standard inbox of the default SMS app. Android 17 hides OTP messages from queries for 3 hours" to
            "기본 문자 앱이 저장한 표준 문자함만 읽습니다. Android 17 은 OTP 문자를 3시간 동안 조회에서 뺍니다",
        "Reads text parts only (no images or other attachments)" to "텍스트 부분만 읽습니다(이미지 등 첨부 제외)",
        "MMS does not arrive as SMS_RECEIVED. Collect it through messaging app notifications instead" to
            "장문 문자는 SMS_RECEIVED 브로드캐스트로 오지 않습니다. 메시지 앱 알림 수집으로 대신 받을 수 있습니다",
        "Recovers only notifications still in the shade when the listener reconnects (not dismissed ones or those from before a reboot)" to
            "리스너가 다시 연결될 때 알림창에 남아 있는 알림만 복구합니다(지운 알림·재부팅 전 알림은 불가)",
        "Notification access required" to "알림 접근 권한이 필요합니다",
        "No default messaging app found" to "기본 메시지 앱을 찾을 수 없습니다",
        "Turn on messaging app notification collection" to "메시지 앱 알림 수집을 켜야 합니다",
        "Received through messaging app notifications. Muted or hidden chats are missed, and text may be shortened by the notification" to
            "메시지 앱 알림으로 받습니다. 알림을 끄거나 대화방 알림을 숨기면 받을 수 없고, 알림 문구에 따라 본문이 잘릴 수 있습니다",
        "RCS is not in the standard SMS provider and has no public query API (vendor-private stores are not used)" to
            "RCS 는 표준 문자함에 없고 공식 조회 API 가 없습니다(제조사 비공개 저장소는 사용하지 않음)",
        "Battery optimization exemption required" to "배터리 최적화 예외가 필요합니다",
        "Battery optimization exemption required (Samsung: add to never-sleeping apps)" to "배터리 최적화 예외가 필요합니다(삼성: 절전 예외 앱 권장)",
        "After a force stop, collection may pause until the app is opened again. Long-term vendor power management is device-dependent" to
            "강제 종료하면 다시 열 때까지 문자 수신이 멈출 수 있습니다. 장기 사용 중 절전 정책은 단말 검증 필요",
        "RECEIVE_SMS permission required (may need 'Allow restricted settings')" to "RECEIVE_SMS 권한이 필요합니다(제한된 설정 허용이 필요할 수 있음)",
        "Collection or SMS collection is off" to "수집 또는 문자 수집이 꺼져 있습니다",
        "Regular SMS only (RCS and MMS are separate)" to "일반 SMS 만 해당합니다(RCS·장문은 별도)",
        "Notification access required (may need 'Allow restricted settings')" to "알림 접근 권한이 필요합니다(제한된 설정 허용이 필요할 수 있음)",
        "Collection or app notification collection is off" to "수집 또는 앱 알림 수집이 꺼져 있습니다",
        "No allowed apps" to "허용 앱이 없습니다",
        "Access granted but the listener is not connected yet" to "권한은 있지만 리스너가 아직 연결되지 않았습니다",
        "Android hides the text of OTP notifications" to "인증번호(OTP) 알림은 Android 가 본문을 가립니다",
        "Notifications from allowed apps" to "허용한 앱의 알림",
        // 앱 대기 버킷(BackgroundStatus)
        "EXEMPTED (system exemption, least restricted)" to "EXEMPTED (시스템 예외, 가장 약한 제한)",
        "ACTIVE (not restricted)" to "ACTIVE (제한 없음)",
        "RARE (restricted)" to "RARE (제한 있음)",
        "RESTRICTED (strongly restricted)" to "RESTRICTED (강한 제한)",
        // 규칙 검증(RuleValidator)
        "Rule name is required" to "규칙 이름을 입력하세요",
        "ENCRYPTED storage is not available yet" to "ENCRYPTED 정책은 암호화·삭제 검증 전까지 사용할 수 없습니다",
        "Select SMS, PUSH or both" to "SMS 또는 PUSH 중 하나 이상 선택하세요",
        "Condition value is empty" to "조건 값이 비어 있습니다",
        "Add at least one condition, or limit the rule to specific senders or apps" to
            "조건(포함 키워드 등)을 1개 이상 입력하세요. 조건 없이 쓰려면 적용 번호나 앱을 지정하세요",
        "Field name must be 1-40 letters, digits or underscores" to "필드 이름은 문자·숫자·_ 1~40자",
        "Duplicate field name" to "필드 이름이 중복됩니다",
        "Add at least one keyword mapping" to "키워드 매핑을 1개 이상 입력하세요",
        "Keyword is empty" to "빈 키워드가 있습니다",
        "ENUM fields need keyword mappings for allowed values" to "ENUM 은 허용값(키워드 매핑)이 필요합니다",
        "BOOLEAN mapping values must be true or false" to "BOOLEAN 매핑 값은 true/false 여야 합니다",
        "DATETIME fields need a date format (e.g. MM/dd HH:mm)" to "DATETIME 은 날짜 형식이 필요합니다 (예: MM/dd HH:mm)",
        "Regex is empty" to "정규표현식이 비어 있습니다",
        // 필드 추출(RuleEngine)
        "Required field not found" to "필수 필드를 찾지 못했습니다",
        "Regex timed out" to "정규표현식 실행 시간 초과",
        "Timed out" to "시간 초과",
        "Conversion failed" to "변환 실패",
        "Field captures most of the message; not stored" to "본문 대부분을 그대로 추출하는 필드는 저장하지 않습니다",
        "Not an integer" to "정수로 변환할 수 없습니다",
        "Not a decimal number" to "소수로 변환할 수 없습니다",
        "Not true or false" to "true/false 로 변환할 수 없습니다",
        "Not an allowed value" to "허용값이 아닙니다",
        "Date format missing" to "날짜 형식 없음",
    )

    private val patterns: List<Pair<Regex, (MatchResult) -> String>> = listOf(
        Regex("^Conditions can be nested at most (\\d+) levels$") to { m -> "조건 중첩은 ${m.groupValues[1]}단계까지 가능합니다" },
        Regex("^At most (\\d+) conditions are allowed$") to { m -> "조건은 ${m.groupValues[1]}개 이하여야 합니다" },
        Regex("^At most (\\d+) fields are allowed$") to { m -> "추출 필드는 ${m.groupValues[1]}개 이하여야 합니다" },
        Regex("^Group number is outside the (\\d+) groups of the regex$") to { m -> "그룹 번호가 정규표현식 그룹 수(${m.groupValues[1]})를 벗어납니다" },
        Regex("^Invalid date format: (.*)$") to { m -> "잘못된 날짜 형식: ${m.groupValues[1]}" },
        Regex("^Regex must be at most (\\d+) characters$") to { m -> "정규표현식은 ${m.groupValues[1]}자 이하여야 합니다" },
        Regex("^Invalid regex: (.*) \\(at index (-?\\d+)\\)$") to { m -> "잘못된 정규표현식: ${m.groupValues[1]} (위치 ${m.groupValues[2]})" },
        Regex("^Value is longer than (\\d+) characters$") to { m -> "값이 너무 깁니다(${m.groupValues[1]}자 초과)" },
        Regex("^Does not match date format (.*)$") to { m -> "날짜 형식(${m.groupValues[1]})과 맞지 않습니다" },
        Regex("^OTHER \\((.*)\\)$") to { m -> "기타(${m.groupValues[1]})" },
    )

    /** SDK 가 만든 문구의 한국어. 모르는 문구는 원문 */
    fun message(english: String): String =
        exact[english] ?: patterns.firstNotNullOfOrNull { (re, f) -> re.matchEntire(english)?.let(f) } ?: english
}
