package kr.signal.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** 기본 아이콘 세트에 없는 단순 아이콘(직접 그림) */
object SignalIcons {
    /** 필터(위가 넓고 아래가 좁은 세 줄) */
    val Filter: ImageVector by lazy {
        ImageVector.Builder("Filter", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(7f, 12f); lineTo(17f, 12f)
                moveTo(10f, 17f); lineTo(14f, 17f)
            }
        }.build()
    }

    /** 말풍선(문자) */
    val Message: ImageVector by lazy {
        ImageVector.Builder("Message", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 4f); lineTo(20f, 4f)
                quadTo(22f, 4f, 22f, 6f); lineTo(22f, 15f)
                quadTo(22f, 17f, 20f, 17f); lineTo(9f, 17f)
                lineTo(5f, 21f); lineTo(5f, 17f); lineTo(4f, 17f)
                quadTo(2f, 17f, 2f, 15f); lineTo(2f, 6f)
                quadTo(2f, 4f, 4f, 4f); close()
            }
        }.build()
    }

    /** 내려받기(가져오기) */
    val Import: ImageVector by lazy {
        ImageVector.Builder("Import", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 3f); lineTo(12f, 15f)
                moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
                moveTo(4f, 19f); lineTo(20f, 19f)
            }
        }.build()
    }

    /** 규칙(체크리스트) */
    val Rule: ImageVector by lazy {
        ImageVector.Builder("Rule", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f); lineTo(6f, 9f); lineTo(9f, 5f)
                moveTo(12f, 7f); lineTo(20f, 7f)
                moveTo(4f, 15f); lineTo(6f, 17f); lineTo(9f, 13f)
                moveTo(12f, 15f); lineTo(20f, 15f)
            }
        }.build()
    }

    private fun stroke(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round,
                strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round, pathBuilder = block)
        }.build()

    /** 카드 */
    val Card: ImageVector by lazy {
        stroke("Card") {
            moveTo(5f, 5f); lineTo(19f, 5f); quadTo(21f, 5f, 21f, 7f); lineTo(21f, 17f); quadTo(21f, 19f, 19f, 19f)
            lineTo(5f, 19f); quadTo(3f, 19f, 3f, 17f); lineTo(3f, 7f); quadTo(3f, 5f, 5f, 5f); close()
            moveTo(3f, 10f); lineTo(21f, 10f)
            moveTo(7f, 15f); lineTo(10f, 15f)
        }
    }

    /** 되돌리기(취소) */
    val Undo: ImageVector by lazy {
        stroke("Undo") {
            moveTo(9f, 5f); lineTo(4f, 10f); lineTo(9f, 15f)
            moveTo(4f, 10f); lineTo(14f, 10f); quadTo(20f, 10f, 20f, 15f); quadTo(20f, 20f, 14f, 20f); lineTo(11f, 20f)
        }
    }

    /** 들어옴(입금) */
    val ArrowIn: ImageVector by lazy {
        stroke("ArrowIn") { moveTo(12f, 4f); lineTo(12f, 18f); moveTo(6f, 12f); lineTo(12f, 18f); lineTo(18f, 12f); moveTo(5f, 21f); lineTo(19f, 21f) }
    }

    /** 나감(출금) */
    val ArrowOut: ImageVector by lazy {
        stroke("ArrowOut") { moveTo(12f, 20f); lineTo(12f, 6f); moveTo(6f, 12f); lineTo(12f, 6f); lineTo(18f, 12f); moveTo(5f, 3f); lineTo(19f, 3f) }
    }

    /** 지갑(간편결제) */
    val Wallet: ImageVector by lazy {
        stroke("Wallet") {
            moveTo(4f, 7f); lineTo(18f, 7f); quadTo(20f, 7f, 20f, 9f); lineTo(20f, 18f); quadTo(20f, 20f, 18f, 20f)
            lineTo(6f, 20f); quadTo(4f, 20f, 4f, 18f); lineTo(4f, 7f); lineTo(15f, 4f); lineTo(16f, 7f)
            moveTo(16f, 13.5f); lineTo(17f, 13.5f)
        }
    }

    /** 상자(택배) */
    val Box: ImageVector by lazy {
        stroke("Box") {
            moveTo(12f, 3f); lineTo(20f, 7f); lineTo(20f, 17f); lineTo(12f, 21f); lineTo(4f, 17f); lineTo(4f, 7f); close()
            moveTo(4f, 7f); lineTo(12f, 11f); lineTo(20f, 7f)
            moveTo(12f, 11f); lineTo(12f, 21f)
        }
    }

    /** 반복(정기결제·구독) */
    val Repeat: ImageVector by lazy {
        stroke("Repeat") {
            moveTo(17f, 3f); lineTo(20f, 6f); lineTo(17f, 9f)
            moveTo(20f, 6f); lineTo(8f, 6f); quadTo(4f, 6f, 4f, 10f); lineTo(4f, 11f)
            moveTo(7f, 21f); lineTo(4f, 18f); lineTo(7f, 15f)
            moveTo(4f, 18f); lineTo(16f, 18f); quadTo(20f, 18f, 20f, 14f); lineTo(20f, 13f)
        }
    }

    /** 차트(증권 체결) */
    val Chart: ImageVector by lazy {
        stroke("Chart") { moveTo(4f, 20f); lineTo(20f, 20f); moveTo(5f, 15f); lineTo(10f, 10f); lineTo(14f, 13f); lineTo(20f, 6f); moveTo(16f, 6f); lineTo(20f, 6f); lineTo(20f, 10f) }
    }
}
