package com.appshare.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LocalContentColor

/** Colours for a 3D button: a top-to-bottom gradient face, a darker "side", and the content colour. */
data class Palette3D(val top: Color, val bottom: Color, val side: Color, val content: Color)

object Palettes {
    val WhatsApp = Palette3D(Color(0xFF3FE07F), Color(0xFF14A850), Color(0xFF0B7A3A), Color.White)
    val Bluetooth = Palette3D(Color(0xFF62A0FF), Color(0xFF2465E6), Color(0xFF17479F), Color.White)
    val More = Palette3D(Color(0xFFA594FF), Color(0xFF6A4FEA), Color(0xFF4732B3), Color.White)
    val Brand = Palette3D(Color(0xFF2BB597), Color(0xFF0F6E5C), Color(0xFF084A3D), Color.White)
    val Light = Palette3D(Color(0xFFFFFFFF), Color(0xFFE9EFEE), Color(0xFFC3CFCC), Color(0xFF17302A))
}

/**
 * A simple tactile button: a glossy gradient face sitting on a darker base.
 * Pressing it pushes the face down onto the base.
 */
@Composable
fun Button3D(
    onClick: () -> Unit,
    palette: Palette3D,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    depth: Dp = 5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val push by animateDpAsState(if (pressed) depth else 0.dp, label = "press")
    val lift by animateDpAsState(if (pressed) 1.dp else 8.dp, label = "shadow")

    Box(modifier) {
        // Base / side of the button, with a soft drop shadow.
        Box(
            Modifier
                .matchParentSize()
                .padding(top = depth)
                .shadow(lift, shape, ambientColor = palette.side, spotColor = palette.side)
                .clip(shape)
                .background(palette.side),
        )
        // Face.
        Box(
            Modifier
                .padding(bottom = depth)
                .offset(y = push)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.05f))),
                    shape,
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides palette.content) {
                content()
            }
        }
    }
}
