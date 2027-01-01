package kr.signal.app

import kr.signal.app.ui.SimpleRule
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.rules.ExtractionMethod
import io.github.codebywoochan.signalkit.rules.FieldSpec
import io.github.codebywoochan.signalkit.rules.FieldType
import io.github.codebywoochan.signalkit.rules.KeywordMapping
import io.github.codebywoochan.signalkit.rules.Rule
import io.github.codebywoochan.signalkit.rules.RuleDefinition
import io.github.codebywoochan.signalkit.rules.SourceFilter

/**
 * 시작용 예시 규칙. 실제 금융사·택배사 메시지 양식을 검증하지 않은 일반 키워드 기반이다.
 * - 항상 "비활성"으로 추가되며, 허용 앱·발신번호(수집 범위)를 바꾸지 않는다.
 * - 실제 수신 메시지로 규칙 테스트를 해 본 뒤 켜서 쓴다.
 */
data class RuleTemplate(val title: String, val description: String, val rule: Rule, val verified: Boolean = false)

object RuleTemplates {
    private val amount = FieldSpec("금액", FieldType.INTEGER, pattern = "([0-9][0-9,]*)\\s*원")
    private val sources = SourceFilter(setOf(SourceType.SMS, SourceType.PUSH))

    private fun rule(name: String, simple: SimpleRule, fields: List<FieldSpec>) =
        Rule(0, name, enabled = false, definition = RuleDefinition(sources, simple.toCondition(), fields))

    val templates: List<RuleTemplate> = listOf(
        RuleTemplate("신용카드 승인", "'승인'이 있고 '취소·거절·광고'가 없는 메시지의 금액·누적금액·할부",
            rule("신용카드 승인", SimpleRule(listOf("승인"), exclude = listOf("취소", "거절", "광고")), listOf(
                amount,
                FieldSpec("할부", pattern = "(일시불|[0-9]{1,2}\\s*개월)"),
                FieldSpec("누적금액", FieldType.INTEGER, pattern = "누적\\s*([0-9][0-9,]*)"),
            ))),
        RuleTemplate("신용카드 취소", "'취소'(승인취소 포함) 메시지의 금액",
            rule("신용카드 취소", SimpleRule(listOf("승인취소", "취소"), exclude = listOf("광고")), listOf(amount))),
        RuleTemplate("은행 입금", "'입금' 메시지의 금액·잔액",
            rule("은행 입금", SimpleRule(listOf("입금"), exclude = listOf("광고", "입금예정")), listOf(
                FieldSpec("금액", FieldType.INTEGER, pattern = "입금\\s*([0-9][0-9,]*)"),
                FieldSpec("잔액", FieldType.INTEGER, pattern = "잔액\\s*([0-9][0-9,]*)"),
            ))),
        RuleTemplate("은행 출금", "'출금'·'이체' 메시지의 금액·잔액",
            rule("은행 출금", SimpleRule(listOf("출금", "이체"), exclude = listOf("광고", "입금")), listOf(
                FieldSpec("금액", FieldType.INTEGER, pattern = "(?:출금|이체)\\s*([0-9][0-9,]*)"),
                FieldSpec("잔액", FieldType.INTEGER, pattern = "잔액\\s*([0-9][0-9,]*)"),
            ))),
        RuleTemplate("간편결제", "'결제' 완료 메시지의 금액(취소 제외)",
            rule("간편결제", SimpleRule(listOf("결제완료", "결제 완료", "결제되었습니다"), exclude = listOf("취소", "광고")), listOf(amount))),
        RuleTemplate("택배 배송", "배송 상태와 운송장 번호",
            rule("택배 배송", SimpleRule(listOf("배송", "택배", "운송장")), listOf(
                FieldSpec("배송상태", FieldType.ENUM, ExtractionMethod.KEYWORD_MAP, keywords = listOf(
                    KeywordMapping("배송완료", "배송완료"), KeywordMapping("배송 완료", "배송완료"),
                    KeywordMapping("배송출발", "배송출발"), KeywordMapping("배송 출발", "배송출발"),
                    KeywordMapping("집화", "집화"),
                )),
                FieldSpec("운송장번호", pattern = "([0-9]{10,14})"),
            ))),
        RuleTemplate("증권 체결", "매수·매도 체결의 구분·수량·단가",
            rule("증권 체결", SimpleRule(listOf("체결")), listOf(
                FieldSpec("구분", FieldType.ENUM, ExtractionMethod.KEYWORD_MAP,
                    keywords = listOf(KeywordMapping("매수", "매수"), KeywordMapping("매도", "매도"))),
                FieldSpec("수량", FieldType.INTEGER, pattern = "([0-9][0-9,]*)\\s*주"),
                FieldSpec("단가", FieldType.INTEGER, pattern = "([0-9][0-9,]*)\\s*원"),
            ))),
        RuleTemplate("정기결제", "정기·자동결제, 구독 갱신 금액",
            rule("정기결제", SimpleRule(listOf("정기결제", "자동결제", "구독", "자동이체")), listOf(amount))),
    )
}
