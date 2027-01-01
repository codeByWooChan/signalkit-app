package kr.signal.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kr.signal.app.ui.theme.SignalTheme
import kr.signal.app.ui.theme.Spacing
import java.util.concurrent.ConcurrentHashMap

/** 상태 톤 */
enum class Tone { Success, Warning, Danger, Neutral, Primary }

@Composable
fun toneColors(tone: Tone): Pair<Color, Color> {
    val s = SignalTheme.status
    return when (tone) {
        Tone.Success -> s.success to s.successContainer
        Tone.Warning -> s.warning to s.warningContainer
        Tone.Danger -> s.danger to s.dangerContainer
        Tone.Neutral -> s.neutral to s.neutralContainer
        Tone.Primary -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }
}

/** 작은 상태 배지 */
@Composable
fun StatusBadge(text: String, tone: Tone = Tone.Neutral, modifier: Modifier = Modifier) {
    val (fg, bg) = toneColors(tone)
    Text(
        text, modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 7.dp, vertical = 2.dp),
        color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1,
    )
}

/** 상태 점 */
@Composable
fun StatusDot(tone: Tone, size: Dp = 10.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(toneColors(tone).first))
}

/** 화면 안의 흰 카드(그림자 없이 면 대비로 구분, 중첩하지 않는다) */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.l),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier.fillMaxWidth().clip(shape).let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** 섹션 제목 + 우측 동작 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = Spacing.xxl, bottom = Spacing.s, start = Spacing.xs, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(6.dp),
            )
        }
    }
}

/** 숫자 지표 카드 */
@Composable
fun StatCard(
    label: String, value: String, modifier: Modifier = Modifier, tone: Tone? = null,
    /** 핵심 지표(수신·저장): 큰 숫자 */
    emphasized: Boolean = false,
    /** 이상 상태(실패 > 0 등): 톤 배경으로 강조 */
    alert: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val (toneFg, toneBg) = tone?.let { toneColors(it) } ?: (MaterialTheme.colorScheme.onSurface to MaterialTheme.colorScheme.surfaceContainerLow)
    val valueColor = if (tone != null) toneFg else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.medium).let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = MaterialTheme.shapes.medium,
        color = if (alert) toneBg else MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = Spacing.m, vertical = if (emphasized) Spacing.l else Spacing.m)) {
            Text(label, style = if (emphasized) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                color = if (alert) toneFg else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(Spacing.xs))
            Text(value, style = if (emphasized) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                color = valueColor, maxLines = 1)
        }
    }
}

/** 앱 로고(런처 아이콘과 같은 마크). 색은 런처 배경 리소스를 쓴다 */
@Composable
fun BrandMark(size: androidx.compose.ui.unit.Dp = 28.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f))
            .background(androidx.compose.ui.res.colorResource(kr.signal.app.R.color.ic_launcher_background)),
        contentAlignment = Alignment.Center,
    ) {
        // 적응형 아이콘 전경은 108dp 중 가운데 약 60% 만 그리므로 확대해서 잘라 쓴다
        Image(androidx.compose.ui.res.painterResource(kr.signal.app.R.drawable.ic_launcher_foreground), null,
            Modifier.requiredSize(size * 1.6f))
    }
}

/** 빈 화면 */
@Composable
fun EmptyState(
    title: String,
    message: String? = null,
    icon: ImageVector = Icons.Filled.Info,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.xxl, vertical = Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.height(Spacing.l))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (message != null) {
            Spacer(Modifier.height(Spacing.s))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(Spacing.l))
            OutlinedButton(onClick = onAction) { Text(action) }
        }
    }
}

/** 오류 화면 */
@Composable
fun ErrorState(title: String, message: String? = null, onRetry: (() -> Unit)? = null) =
    EmptyState(title, message, Icons.Filled.Warning, if (onRetry != null) "다시 시도" else null, onRetry)

/** 로딩 */
@Composable
fun LoadingState(message: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(Spacing.xxxl), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp)
        if (message != null) {
            Spacer(Modifier.height(Spacing.m))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 둥근 검색창(지우기 버튼 포함) */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = { Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) IconButton(onClick = { onValueChange("") }) { Icon(Icons.Filled.Clear, "검색어 지우기") }
                trailing?.invoke()
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(26.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

/** 확인 대화상자. [destructive] 면 확인 버튼을 오류 색으로 */
@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (destructive) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors(),
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

/** 설정 목록 한 줄 */
@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
    showChevron: Boolean = false,
    titleColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .heightIn(min = 56.dp).padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(Spacing.m)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) { Spacer(Modifier.width(Spacing.s)); trailing() }
        if (showChevron) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
    }
}

/** 스위치 한 줄 */
@Composable
fun ToggleRow(title: String, subtitle: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    SettingRow(title, subtitle, onClick = if (enabled) ({ onChange(!checked) }) else null, trailing = {
        Switch(checked, onChange, enabled = enabled)
    })
}

/** 설정 그룹(흰 면 하나에 여러 행) */
@Composable
fun SettingsGroup(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) {
        Text(
            title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = Spacing.xs, top = Spacing.xxl, bottom = Spacing.s),
        )
    }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

/** 안내 박스(경고/정보) */
@Composable
fun NoticeBox(text: String, tone: Tone = Tone.Neutral, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val (fg, bg) = toneColors(tone)
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = bg) {
        Column(Modifier.padding(Spacing.m)) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = if (tone == Tone.Neutral) MaterialTheme.colorScheme.onSurfaceVariant else fg)
            if (action != null && onAction != null) {
                Text(
                    action, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = Spacing.xs).clip(RoundedCornerShape(6.dp)).clickable(onClick = onAction).padding(vertical = 4.dp),
                )
            }
        }
    }
}

private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

/** 앱 아이콘(없으면 이름 첫 글자) */
@Composable
fun AppIcon(packageName: String?, fallbackText: String, size: Dp = 40.dp, background: Color = MaterialTheme.colorScheme.primaryContainer) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        packageName?.let { pkg ->
            iconCache[pkg] ?: runCatching {
                context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()?.also { iconCache[pkg] = it }
        }
    }
    if (bitmap != null) {
        Image(bitmap, null, Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)))
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(background), contentAlignment = Alignment.Center) {
            Text(
                fallbackText.take(1), style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Clip,
            )
        }
    }
}

/** 선택 칩: 선택되면 체크 표시(선택 여부가 색만으로 구분되지 않도록) */
@Composable
fun SignalChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, enabled: Boolean = true) {
    androidx.compose.material3.FilterChip(
        selected = selected, onClick = onClick, label = label, enabled = enabled,
        leadingIcon = if (selected) ({ Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }) else null,
    )
}

/** 화면 기본 배경 + 세로 스크롤 영역에서 쓰는 좌우 여백 */
val ScreenPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)

@Composable
fun FullScreenBox(content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }

@Composable
fun Reveal(visible: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(visible) { content() }
