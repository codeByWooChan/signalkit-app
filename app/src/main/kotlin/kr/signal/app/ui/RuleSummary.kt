package kr.signal.app.ui

import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.rules.Condition
import io.github.codebywoochan.signalkit.rules.ConditionGroup
import io.github.codebywoochan.signalkit.rules.ExtractionMethod
import io.github.codebywoochan.signalkit.rules.GroupOperator
import io.github.codebywoochan.signalkit.rules.MatchCondition
import io.github.codebywoochan.signalkit.rules.MatchOperator
import io.github.codebywoochan.signalkit.rules.MatchTarget
import io.github.codebywoochan.signalkit.rules.Rule
import io.github.codebywoochan.signalkit.rules.RuleDefinition
import io.github.codebywoochan.signalkit.rules.SourceFilter
import io.github.codebywoochan.signalkit.rules.StoragePolicy

fun targetLabel(t: MatchTarget) = when (t) {
    MatchTarget.TEXT -> "제목+본문"; MatchTarget.TITLE -> "제목(발신자 표시명)"; MatchTarget.BODY -> "본문"
    MatchTarget.SENDER -> "발신번호"; MatchTarget.PACKAGE -> "앱 패키지"
}

fun policyLabel(p: StoragePolicy) = when (p) {
    StoragePolicy.EXTRACTED_ONLY -> "추출값만 저장"
    StoragePolicy.MASKED -> "가린 본문도 저장"
    StoragePolicy.ENCRYPTED -> "암호화 원문 저장"
    StoragePolicy.DISABLED -> "저장하지 않음"
}

fun policyDescription(p: StoragePolicy) = when (p) {
    StoragePolicy.EXTRACTED_ONLY -> "금액·상태 등 추출한 값과 시각·출처만 남깁니다. 원문은 저장하지 않습니다. (권장)"
    StoragePolicy.MASKED -> "추출값과 함께 전화·계좌·카드번호·이메일·4자리 이상 숫자를 가린 본문을 저장합니다."
    StoragePolicy.ENCRYPTED -> "암호화와 삭제 검증이 끝날 때까지 사용할 수 없습니다."
    StoragePolicy.DISABLED -> "일치 여부만 확인하고 저장하지 않습니다(테스트·일시 중지용)."
}

fun sourcesLabel(s: SourceFilter): String {
    val types = s.sourceTypes.sortedBy { it.ordinal }.joinToString("·") { if (it == SourceType.SMS) "문자" else "알림" }
    val narrow = listOfNotNull(
        s.senders.takeIf { it.isNotEmpty() }?.let { "번호 ${it.size}개" },
        s.packages.takeIf { it.isNotEmpty() }?.let { "앱 ${it.size}개" },
    )
    return if (narrow.isEmpty()) types else "$types (${narrow.joinToString(", ")})"
}

private fun leafText(c: MatchCondition): String {
    val v = "'${c.value}'"
    val what = when (c.operator) {
        MatchOperator.CONTAINS -> "$v 포함"
        MatchOperator.EXACT -> "$v 와 일치"
        MatchOperator.REGEX -> "정규식 $v"
    }
    val where = if (c.target == MatchTarget.TEXT) "" else "${targetLabel(c.target)}에 "
    return (if (c.negate) "NOT " else "") + where + what
}

/** 조건 트리를 한 줄 또는 여러 줄 문장으로 */
fun conditionText(c: Condition, depth: Int = 0): String = when (c) {
    is MatchCondition -> leafText(c)
    is ConditionGroup -> {
        if (c.children.isEmpty()) (if (c.negate) "NOT " else "") + (if (c.operator == GroupOperator.AND) "모든 메시지" else "(비어 있음)")
        else {
            val joiner = if (c.operator == GroupOperator.AND) " 그리고 " else " 또는 "
            val inner = c.children.joinToString(joiner) { conditionText(it, depth + 1) }
            val wrapped = if (depth > 0 && c.children.size > 1) "($inner)" else inner
            (if (c.negate) "NOT " else "") + wrapped
        }
    }
}

/** 규칙 목록용 짧은 요약 또는 상세 설명 */
fun ruleSummary(rule: Rule, detailed: Boolean = false): String {
    val d = rule.definition
    if (!detailed) {
        val simple = SimpleRule.from(rule)
        val cond = if (simple != null) simple.summary() else conditionText(d.condition)
        return "${sourcesLabel(d.sources)} · $cond"
    }
    return buildString {
        appendLine("대상: ${sourcesLabel(d.sources)}")
        appendLine("조건: ${conditionText(d.condition)}")
        if (d.fields.isNotEmpty()) {
            appendLine("추출 필드:")
            d.fields.forEach { f ->
                val how = if (f.method == ExtractionMethod.REGEX) "정규식 ${f.pattern}" else "키워드 ${f.keywords.joinToString { it.keyword + "→" + it.value }}"
                appendLine(" · ${f.name} (${f.type}${if (f.required) ", 필수" else ""}) $how")
            }
        }
        append("저장: ${policyLabel(rule.storagePolicy)}")
    }
}

/**
 * 간편 모드 모델: 포함 키워드(하나라도/모두) + 제외 키워드 + 발신자 표시명(알림 제목) 포함.
 * 이 형태로 표현할 수 없는 규칙은 고급 모드로만 편집한다. 추출 필드는 그대로 보존한다.
 */
data class SimpleRule(
    val include: List<String> = emptyList(),
    val requireAll: Boolean = false,
    val exclude: List<String> = emptyList(),
    val titleContains: String = "",
) {
    fun summary(): String {
        val parts = mutableListOf<String>()
        if (include.isNotEmpty()) parts += include.joinToString(if (requireAll) ", " else " 또는 ") { "'$it'" } + (if (requireAll) " 모두 포함" else " 포함")
        if (exclude.isNotEmpty()) parts += exclude.joinToString(", ") { "'$it'" } + " 제외"
        if (titleContains.isNotBlank()) parts += "제목에 '$titleContains'"
        return parts.joinToString(" · ").ifEmpty { "모든 메시지" }
    }

    fun toCondition(): ConditionGroup {
        val children = mutableListOf<Condition>()
        if (include.isNotEmpty()) {
            children += ConditionGroup(if (requireAll) GroupOperator.AND else GroupOperator.OR, include.map { MatchCondition(value = it) })
        }
        if (exclude.isNotEmpty()) children += ConditionGroup(GroupOperator.OR, exclude.map { MatchCondition(value = it) }, negate = true)
        if (titleContains.isNotBlank()) children += MatchCondition(MatchTarget.TITLE, MatchOperator.CONTAINS, titleContains.trim())
        return ConditionGroup(GroupOperator.AND, children)
    }

    companion object {
        private fun isPlain(c: Condition) = c is MatchCondition && c.target == MatchTarget.TEXT && c.operator == MatchOperator.CONTAINS &&
            !c.caseSensitive && c.normalizeWhitespace

        /** 간편 모드로 표현 가능한 규칙이면 변환, 아니면 null */
        fun from(rule: Rule): SimpleRule? = from(rule.definition)

        fun from(d: RuleDefinition): SimpleRule? {
            val root = d.condition
            if (root.negate) return null
            // 루트가 OR 이고 평범한 포함 조건만 있으면 "하나라도 포함"
            if (root.operator == GroupOperator.OR) {
                return if (root.children.all { isPlain(it) && !(it as MatchCondition).negate })
                    SimpleRule(include = root.children.map { (it as MatchCondition).value }) else null
            }
            var include: List<String>? = null
            var requireAll = false
            val exclude = mutableListOf<String>()
            var title = ""
            for (c in root.children) {
                when {
                    c is ConditionGroup && !c.negate && include == null && c.children.isNotEmpty() &&
                        c.children.all { isPlain(it) && !(it as MatchCondition).negate } -> {
                        include = c.children.map { (it as MatchCondition).value }; requireAll = c.operator == GroupOperator.AND
                    }
                    c is ConditionGroup && c.negate && c.operator == GroupOperator.OR &&
                        c.children.all { isPlain(it) && !(it as MatchCondition).negate } -> exclude += c.children.map { (it as MatchCondition).value }
                    c is MatchCondition && isPlain(c) && c.negate -> exclude += c.value
                    c is MatchCondition && isPlain(c) && !c.negate && include == null -> { include = listOf(c.value); requireAll = true }
                    c is MatchCondition && c.target == MatchTarget.TITLE && c.operator == MatchOperator.CONTAINS && !c.negate && title.isEmpty() -> title = c.value
                    else -> return null
                }
            }
            return SimpleRule(include.orEmpty(), requireAll, exclude, title)
        }
    }
}
