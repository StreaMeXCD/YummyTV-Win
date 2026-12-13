package su.afk.yummy.tv.desktop.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * LazyRow для мыши. На Android ряды листают пальцем или пультом, а Compose Desktop не листает
 * их перетаскиванием мышью, и колесо по умолчанию крутит их только с Shift. Здесь ряд можно
 * тянуть мышью, а при наведении по краям появляются стрелки «назад/вперёд» на ширину ряда.
 *
 * Сборка подставляет его вместо каждого вызова `LazyRow(` в исходниках репозитория
 * (см. collectRepoSources в shared/build.gradle.kts), сигнатура совпадает с LazyRow.
 */
@Composable
fun DesktopLazyRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal =
        if (!reverseLayout) Arrangement.Start else Arrangement.End,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    flingBehavior: FlingBehavior = ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    overscrollEffect: OverscrollEffect? = rememberOverscrollEffect(),
    content: LazyListScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val direction = if (reverseLayout) 1f else -1f
    val dragState = rememberDraggableState { delta -> state.dispatchRawDelta(delta * direction) }

    Box(modifier.hoverable(hoverSource), propagateMinConstraints = true) {
        LazyRow(
            modifier = Modifier.draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                enabled = userScrollEnabled,
            ),
            state = state,
            contentPadding = contentPadding,
            reverseLayout = reverseLayout,
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = verticalAlignment,
            flingBehavior = flingBehavior,
            userScrollEnabled = userScrollEnabled,
            overscrollEffect = overscrollEffect,
            content = content,
        )
        if (userScrollEnabled) {
            fun page(forward: Boolean) {
                val width = state.layoutInfo.viewportSize.width
                val step = (width * 0.8f).coerceAtLeast(1f)
                scope.launch { state.animateScrollBy(if (forward) step else -step) }
            }
            RowArrow(
                visible = hovered && state.canScrollBackward,
                forward = false,
                onClick = { page(forward = false) },
                modifier = Modifier.align(Alignment.CenterStart),
            )
            RowArrow(
                visible = hovered && state.canScrollForward,
                forward = true,
                onClick = { page(forward = true) },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
private fun RowArrow(visible: Boolean, forward: Boolean, onClick: () -> Unit, modifier: Modifier) {
    // Внешний Box передаёт минимумы ряда детям: wrapContentSize ставит стрелку к краю в её размере.
    val alignment = if (forward) Alignment.CenterEnd else Alignment.CenterStart
    Box(modifier.wrapContentSize(alignment).padding(horizontal = 4.dp)) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            FilledTonalIconButton(
                onClick = onClick,
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                ),
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = if (forward) {
                        Icons.AutoMirrored.Filled.KeyboardArrowRight
                    } else {
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft
                    },
                    contentDescription = if (forward) "Вперёд" else "Назад",
                )
            }
        }
    }
}
