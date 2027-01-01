package kr.signal.app.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import kr.signal.app.ui.components.SignalIcons
import io.github.codebywoochan.signalkit.core.SourceType
import io.github.codebywoochan.signalkit.storage.EventFilter
import java.time.LocalDate
import java.time.ZoneId

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("홈", Icons.Filled.Home),
    EVENTS("이벤트", Icons.AutoMirrored.Filled.List),
    RULES("규칙", SignalIcons.Rule),
    IMPORT("가져오기", SignalIcons.Import),
    SETTINGS("설정", Icons.Filled.Settings),
}

/** 탭 위에 겹쳐 열리는 화면 */
sealed interface Screen {
    data class EventDetail(val eventRowId: Long) : Screen
    data class RuleEditor(val ruleId: Long, val advanced: Boolean = false, val templateIndex: Int? = null) : Screen
    data object Senders : Screen
    data object Apps : Screen
    data object SensitiveKeywords : Screen
    data class Diagnostics(val logKind: String? = null) : Screen
    data object SenderDiscovery : Screen
    data object Setup : Screen
    data object DataManagement : Screen
}

enum class Period(val label: String, val days: Long?) {
    TODAY("오늘", 0), WEEK("7일", 7), MONTH("30일", 30), QUARTER("90일", 90), YEAR("1년", 365), ALL("전체", null)
}

/** 이벤트 탭 상태(탭을 옮겨도 유지) */
class EventsUiState {
    var query by mutableStateOf("")
    var period by mutableStateOf(Period.MONTH)
    var sourceType by mutableStateOf<SourceType?>(null)
    var ruleId by mutableStateOf<Long?>(null)
    var fieldName by mutableStateOf<String?>(null)
    var fieldValue by mutableStateOf("")
    var minAmount by mutableStateOf("")
    var maxAmount by mutableStateOf("")
    var sender by mutableStateOf<String?>(null)
    var sourcePackage by mutableStateOf<String?>(null)
    /** 홈 "오늘 저장" 처럼 저장 시각 기준으로 볼 때 */
    var storedToday by mutableStateOf(false)
    val listState = LazyListState()

    fun filter(debouncedQuery: String): EventFilter {
        val zone = ZoneId.systemDefault()
        val from = period.days?.let { LocalDate.now(zone).minusDays(it).atStartOfDay(zone).toInstant().toEpochMilli() }
        return EventFilter(
            from = if (storedToday) null else from,
            sourceType = sourceType, ruleId = ruleId, keyword = debouncedQuery.ifBlank { null },
            fieldName = fieldName, fieldValue = fieldValue.ifBlank { null },
            minNumber = minAmount.filter(Char::isDigit).toDoubleOrNull(),
            maxNumber = maxAmount.filter(Char::isDigit).toDoubleOrNull(),
            sender = sender, sourcePackage = sourcePackage,
            storedFrom = if (storedToday) LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli() else null,
        )
    }

    /** 기간 외 적용 조건 수 */
    val activeFilterCount: Int
        get() = listOf(sourceType != null, ruleId != null, fieldName != null, minAmount.isNotBlank(), maxAmount.isNotBlank(),
            sender != null, sourcePackage != null, storedToday).count { it }

    fun reset() {
        period = Period.MONTH; sourceType = null; ruleId = null; fieldName = null; fieldValue = ""
        minAmount = ""; maxAmount = ""; sender = null; sourcePackage = null; storedToday = false
    }
}

class Nav {
    var tab by mutableStateOf(Tab.HOME)
    val stack = mutableStateListOf<Screen>()
    val events = EventsUiState()
    val homeList = LazyListState()
    val rulesList = LazyListState()
    val settingsList = LazyListState()

    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun go(t: Tab) { stack.clear(); tab = t }

    /** 홈 통계 → 조건이 적용된 이벤트 목록 */
    fun openEvents(configure: EventsUiState.() -> Unit) {
        events.reset(); events.query = ""; events.configure(); go(Tab.EVENTS)
    }
}
