package kr.signal.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.codebywoochan.signalkit.core.SourceType
import kr.signal.app.ui.theme.CategoryColors
import kr.signal.app.ui.theme.SignalTheme

/**
 * 이벤트 종류(앱 표시 전용). 규칙 이름의 키워드로 추정한다 — SDK·DB 에는 종류가 없다(도메인 의미는 규칙=데이터).
 * 아이콘 모양과 규칙 이름이 함께 표시되므로 색만으로 구분하지 않는다. 모르는 규칙은 출처 아바타(문자/앱)를 쓴다.
 */
enum class EventCategory(val icon: ImageVector, val color: (CategoryColors) -> Color) {
    CANCEL(SignalIcons.Undo, { it.cancel }),
    DEPOSIT(SignalIcons.ArrowIn, { it.deposit }),
    WITHDRAW(SignalIcons.ArrowOut, { it.withdraw }),
    SUBSCRIPTION(SignalIcons.Repeat, { it.subscription }),
    TRADE(SignalIcons.Chart, { it.trade }),
    PARCEL(SignalIcons.Box, { it.parcel }),
    CARD(SignalIcons.Card, { it.card }),
    PAY(SignalIcons.Wallet, { it.pay });

    companion object {
        // 순서가 중요: "승인취소"는 취소, "정기결제"는 구독, "입금"은 출금 규칙의 제외어와 겹치지 않게 먼저 판단
        private val keywords = listOf(
            CANCEL to listOf("취소", "환불"),
            DEPOSIT to listOf("입금"),
            WITHDRAW to listOf("출금", "이체"),
            SUBSCRIPTION to listOf("정기", "구독", "자동결제"),
            TRADE to listOf("체결", "증권", "매수", "매도"),
            PARCEL to listOf("택배", "배송", "운송장"),
            CARD to listOf("카드", "승인"),
            PAY to listOf("결제", "페이"),
        )

        fun of(ruleName: String?): EventCategory? =
            ruleName?.let { n -> keywords.firstOrNull { (_, ks) -> ks.any { n.contains(it) } }?.first }
    }
}

/** 이벤트 아바타: 종류를 알면 종류 아이콘, 아니면 출처(문자/앱) 아바타 */
@Composable
fun EventAvatar(ruleName: String?, sourceType: SourceType, packageName: String?, label: String, size: Dp = 40.dp) {
    val category = EventCategory.of(ruleName)
    if (category == null) { SourceAvatar(sourceType, packageName, label, size); return }
    val c = category.color(SignalTheme.category)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(c.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { Icon(category.icon, null, tint = c, modifier = Modifier.size(size * 0.55f)) }
}
