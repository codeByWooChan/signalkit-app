package kr.signal.app

import io.github.codebywoochan.signalkit.core.RawSignal
import io.github.codebywoochan.signalkit.core.SensitiveContentDetector

/**
 * 발신번호 찾기에서 "금융 거래 알림으로 보이는 문자"를 표시하기 위한 앱 수준 휴리스틱.
 * 라이브러리(core/collector)에는 넣지 않는다. 본문은 판단에만 쓰고 보관하지 않는다.
 */
object FinanceHint {
    private val keywords = Regex("입금|출금|승인|결제|잔액|이체|체크카드|신용카드|일시불|할부|누적")
    private val amount = Regex("[0-9][0-9,]*\\s*원")
    private val sensitive = SensitiveContentDetector()

    fun isSensitive(s: RawSignal) = sensitive.isSensitive(s.title, s.body)

    private val personalMobile = Regex("^01[016789][0-9]{7,8}$")

    /**
     * 개인 휴대전화 번호(010 등)인지. 금융 알림은 대표번호(15xx·16xx·02 등)로 오므로
     * 발신번호 찾기에서 개인 번호의 본문은 아예 읽지 않는다(건수만 표시).
     */
    fun isPersonalMobile(normalizedSender: String): Boolean = personalMobile.matches(normalizedSender)

    /** 거래 키워드와 금액 표기가 함께 있는 문자 */
    fun looksLikeTransaction(s: RawSignal): Boolean =
        !isSensitive(s) && keywords.containsMatchIn(s.body) && amount.containsMatchIn(s.body)
}

/** 발신번호 찾기 결과 한 줄(번호·건수·거래로 보이는 건수·최근 수신). 앱 전용 표시 모델 */
data class SenderStat(val sender: String, val count: Int, val hintHits: Int, val lastAt: Long)
