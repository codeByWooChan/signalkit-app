package kr.signal.app

/**
 * 자주 쓰는 금융기관 발신번호 프리셋.
 * 번호 선택은 "허용 목록 추가"일 뿐이며, 저장 여부는 여전히 사용자 규칙이 결정한다.
 *
 * [kind]
 * - TRANSACTION: 실제 거래(승인·입출금) 알림 문자의 발신번호로 확인된 번호
 * - NOTICE: 공식 안내의 대표번호·보안 안내 번호. 거래 알림 번호인지 확인되지 않음
 */
data class SenderPreset(val name: String, val numbers: List<String>, val kind: Kind, val source: String) {
    enum class Kind { TRANSACTION, NOTICE }
}

object SenderPresets {
    val all = listOf(
        SenderPreset("신한카드 승인알림", listOf("15447200"), SenderPreset.Kind.TRANSACTION,
            "실제 승인 알림 문자의 발신번호로 확인"),
        SenderPreset("신한카드 대표", listOf("15447000"), SenderPreset.Kind.NOTICE,
            "고객센터·안내 문자 번호(승인 알림은 1544-7200)"),
        SenderPreset("신한은행 보안안내", listOf("15778000"), SenderPreset.Kind.NOTICE,
            "신한 인사이트(2026.07.02) '중요 금융거래 통지서비스' SMS 발신번호. 비밀번호 변경·이체한도 변경 등 보안 안내이며 입출금 알림이 아님"),
        SenderPreset("신한은행 대표", listOf("15998000"), SenderPreset.Kind.NOTICE,
            "고객상담센터, 중요 금융거래 통지 카카오톡 발신 번호"),
        SenderPreset("KB국민은행 대표", listOf("15889999", "15999999", "16449999"), SenderPreset.Kind.NOTICE,
            "KB금융그룹 공식 사이트 고객센터 번호"),
        SenderPreset("우리은행 대표", listOf("15885000", "15995000", "15335000"), SenderPreset.Kind.NOTICE,
            "우리은행 공식 사이트 고객센터 번호"),
        SenderPreset("하나은행 대표", listOf("15991111", "15881111"), SenderPreset.Kind.NOTICE,
            "하나은행 고객센터 번호"),
        SenderPreset("NH농협은행 대표", listOf("16613000", "15223000"), SenderPreset.Kind.NOTICE,
            "NH농협은행 공식 앱 고객행복센터 번호"),
    )

    fun ownerOf(number: String): SenderPreset? = all.find { number in it.numbers }
}
