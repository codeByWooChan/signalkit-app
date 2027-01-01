package kr.signal.app

import io.github.codebywoochan.signalkit.collector.Capabilities
import io.github.codebywoochan.signalkit.collector.CapabilityInputs
import io.github.codebywoochan.signalkit.collector.Feature
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.rules.ConditionGroup
import io.github.codebywoochan.signalkit.rules.ExtractionMethod
import io.github.codebywoochan.signalkit.rules.FieldSpec
import io.github.codebywoochan.signalkit.rules.FieldType
import io.github.codebywoochan.signalkit.rules.KeywordMapping
import io.github.codebywoochan.signalkit.rules.MatchCondition
import io.github.codebywoochan.signalkit.rules.MatchOperator
import io.github.codebywoochan.signalkit.rules.Rule
import io.github.codebywoochan.signalkit.rules.RuleDefinition
import io.github.codebywoochan.signalkit.rules.RuleEngine
import io.github.codebywoochan.signalkit.rules.RuleInput
import io.github.codebywoochan.signalkit.rules.RuleValidator
import io.github.codebywoochan.signalkit.rules.SourceFilter
import io.github.codebywoochan.signalkit.rules.StoragePolicy
import kr.signal.app.ui.SdkTextKo
import org.junit.Assert.assertTrue
import org.junit.Test

/** SDK 가 영어 문구로 바뀌어도 이 앱 화면에는 한국어가 보이는지(모르는 문구가 생기면 실패) */
class SdkTextKoTest {
    private val hangul = Regex("[가-힣]")
    private fun assertKorean(english: String) =
        assertTrue("한국어 번역 없음: $english", hangul.containsMatchIn(SdkTextKo.message(english)))

    @Test fun everyFeatureHasKoreanLabel() = Feature.entries.forEach { assertTrue(hangul.containsMatchIn(SdkTextKo.feature(it))) }

    @Test fun everyCapabilityReasonIsTranslated() {
        val flags = listOf(true, false)
        val reasons = mutableSetOf<String>()
        for (a in flags) for (b in flags) for (c in flags) for (d in flags) for (e in flags) for (f in flags) for (g in 0..1) for (sdk in listOf(30, 35)) {
            val inputs = CapabilityInputs(sdk, a, b, c, d, e, e, e, f, g == 1, if (a) 1 else 0, if (c) 1 else 0, d, f)
            Capabilities.evaluate(inputs).forEach { reasons += it.reason }
        }
        reasons.forEach(::assertKorean)
    }

    @Test fun validatorAndEngineMessagesAreTranslated() {
        val bad = Rule(0, "", storagePolicy = StoragePolicy.ENCRYPTED, definition = RuleDefinition(
            sources = SourceFilter(sourceTypes = emptySet()),
            condition = ConditionGroup(children = listOf(MatchCondition(value = ""), MatchCondition(operator = MatchOperator.REGEX, value = "("))),
            fields = listOf(
                FieldSpec("a b"), FieldSpec("x"), FieldSpec("x"),
                FieldSpec("g", pattern = "(a)", group = 3),
                FieldSpec("k", method = ExtractionMethod.KEYWORD_MAP),
                FieldSpec("e", FieldType.ENUM, pattern = "(a)"),
                FieldSpec("b", FieldType.BOOLEAN, method = ExtractionMethod.KEYWORD_MAP, keywords = listOf(KeywordMapping("", "maybe"))),
                FieldSpec("d", FieldType.DATETIME, pattern = "(a)"),
                FieldSpec("d2", FieldType.DATETIME, pattern = "(a)", dateFormat = "qqqq-zzz{"),
            ),
        ))
        RuleValidator.validate(bad).map { it.message }.forEach(::assertKorean)
        RuleValidator.validate(Rule(0, "empty")).map { it.message }.forEach(::assertKorean)

        val rule = Rule(1, "r", definition = RuleDefinition(condition = ConditionGroup(children = listOf(MatchCondition(value = "가상"))), fields = listOf(
            FieldSpec("n", FieldType.INTEGER, pattern = "가상 (\\S+)"),
            FieldSpec("d", FieldType.DECIMAL, pattern = "가상 (\\S+)"),
            FieldSpec("req", pattern = "없음 (\\d+)", required = false),
            FieldSpec("all", pattern = "(.*)"),
        )))
        RuleEngine().evaluateRule(RuleInput(SourceType.SMS, "15880000", null, null, "가상 abc 가상 안내 문구 입니다", 0), rule)
            .fieldErrors.map { it.message }.forEach(::assertKorean)
        listOf("Required field not found", "Regex timed out", "Not true or false", "Not an allowed value",
            "Does not match date format MM/dd", "Value is longer than 80 characters", "OTHER (99)",
            "EXEMPTED (system exemption, least restricted)", "ACTIVE (not restricted)", "RARE (restricted)", "RESTRICTED (strongly restricted)",
        ).forEach(::assertKorean)
    }
}
