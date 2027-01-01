package kr.signal.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import kr.signal.app.ui.theme.SignalTheme
import kr.signal.app.ui.theme.Spacing
import java.time.LocalDate

data class DayBar(val date: LocalDate, val sms: Int, val push: Int)

/**
 * 일별 저장 건수 누적 막대(SMS 아래, PUSH 위). 차트 라이브러리 없이 Canvas 로 그린다.
 * 7일은 요일, 30일은 5일 간격 날짜를 표시한다.
 */
@Composable
fun DailyBarChart(bars: List<DayBar>, modifier: Modifier = Modifier) {
    val sms = SignalTheme.status.sms
    val push = SignalTheme.status.push
    val grid = MaterialTheme.colorScheme.outlineVariant
    val max = (bars.maxOfOrNull { it.sms + it.push } ?: 0).coerceAtLeast(1)
    val progress by animateFloatAsState(1f, label = "bars")
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val n = bars.size.coerceAtLeast(1)
            val slot = size.width / n
            val barW = (slot * 0.56f).coerceAtMost(28.dp.toPx())
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            bars.forEachIndexed { i, b ->
                val x = i * slot + (slot - barW) / 2
                val hSms = size.height * b.sms / max * progress
                val hPush = size.height * b.push / max * progress
                val r = CornerRadius(4.dp.toPx())
                if (b.sms + b.push == 0) {
                    drawRoundRect(grid, Offset(x, size.height - 2.dp.toPx()), Size(barW, 2.dp.toPx()), r)
                }
                if (b.sms > 0) drawRoundRect(sms, Offset(x, size.height - hSms), Size(barW, hSms), r)
                if (b.push > 0) drawRoundRect(push, Offset(x, size.height - hSms - hPush), Size(barW, hPush), r)
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(Modifier.fillMaxWidth()) {
            bars.forEachIndexed { i, b ->
                val show = bars.size <= 7 || i % 5 == 0 || i == bars.lastIndex
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (show) Text(
                        if (bars.size <= 7) b.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.KOREAN)
                        else "${b.date.monthValue}/${b.date.dayOfMonth}",
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        // 오늘은 강조(굵게·기본 글자색), 나머지는 보조색
                        color = if (i == bars.lastIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (i == bars.lastIndex) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Legend(sms, "문자 ${bars.sumOf { it.sms }}")
            Legend(push, "알림 ${bars.sumOf { it.push }}")
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
