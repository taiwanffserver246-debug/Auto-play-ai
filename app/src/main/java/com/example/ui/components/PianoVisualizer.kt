package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.RobloxPianoScale
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PianoBlackKey
import com.example.ui.theme.PianoWhiteKey
import com.example.ui.theme.VoidBlack

/**
 * Interactive Roblox Piano Keyboard Visualizer.
 * Displays:
 * 1. A 61-key glowing heatmap strip showing where active chords sit across C2-C7.
 * 2. A scrollable playable octave deck (mid/upper Roblox registers) where tapping any key plays real audio.
 */
@Composable
fun PianoVisualizer(
    activeKeys: List<Char>,
    isPlaying: Boolean,
    onKeyTap: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSet = activeKeys.toSet()
    val pulseTransition = rememberInfiniteTransition(label = "piano_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .padding(12.dp)
            .testTag("piano_visualizer")
    ) {
        // 61-key full spectrum bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "61-KEY SPECTRUM  •  C2–C7",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (activeKeys.isEmpty()) "READY" else "ACTIVE: ${activeKeys.joinToString(" ")}",
                style = MaterialTheme.typography.labelSmall,
                color = if (activeKeys.isEmpty()) NeonVioletBright else NeonCyan
            )
        }

        Spacer(Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(VoidBlack)
        ) {
            val total = RobloxPianoScale.SCALE_CHARS.length
            val cellW = size.width / total
            RobloxPianoScale.SCALE_CHARS.forEachIndexed { idx, ch ->
                val isActive = ch in activeSet
                val isBlack = RobloxPianoScale.isBlackKey(ch)
                val color = when {
                    isActive && isBlack -> NeonViolet
                    isActive -> NeonCyan
                    isBlack -> Color(0xFF1F1F32)
                    else -> Color(0xFF333650)
                }
                drawRoundRect(
                    color = color.copy(alpha = if (isActive && isPlaying) pulseAlpha else 1f),
                    topLeft = Offset(idx * cellW + 0.5f, if (isBlack) 0f else 3f),
                    size = Size((cellW - 1f).coerceAtLeast(1f), if (isBlack) size.height * 0.65f else size.height - 3f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Interactive scrollable white+black keys covering the popular middle registers (1-0, q-p, a-l)
        val playableWhiteKeys = listOf(
            '1', '2', '3', '4', '5', '6', '7',
            '8', '9', '0', 'q', 'w', 'e', 'r',
            't', 'y', 'u', 'i', 'o', 'p', 'a',
            's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'
        )
        // Map white key index to trailing black key char if one exists
        val blackAfterWhite = mapOf(
            '1' to '!', '2' to '@', '4' to '$', '5' to '%', '6' to '^',
            '8' to '*', '9' to '(', 'q' to 'Q', 'w' to 'W', 'e' to 'E',
            't' to 'T', 'y' to 'Y', 'i' to 'I', 'o' to 'O', 'p' to 'P',
            's' to 'S', 'd' to 'D', 'g' to 'G', 'h' to 'H', 'j' to 'J'
        )

        val scrollState = rememberScrollState(initial = 260)
        val whiteW = 36.dp
        val blackW = 24.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .horizontalScroll(scrollState)
        ) {
            Row(modifier = Modifier.fillMaxHeight()) {
                playableWhiteKeys.forEach { wKey ->
                    val active = wKey in activeSet
                    Box(
                        modifier = Modifier
                            .width(whiteW)
                            .fillMaxHeight()
                            .padding(horizontal = 1.5.dp)
                            .clip(RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp, topStart = 3.dp, topEnd = 3.dp))
                            .background(
                                if (active) {
                                    Brush.verticalGradient(listOf(NeonCyan, Color(0xFF00A8C6)))
                                } else {
                                    Brush.verticalGradient(listOf(PianoWhiteKey, Color(0xFFC9CCE0)))
                                }
                            )
                            .border(
                                width = if (active) 1.5.dp else 0.5.dp,
                                color = if (active) Color.White else Color(0xFF1A1B2E),
                                shape = RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp, topStart = 3.dp, topEnd = 3.dp)
                            )
                            .clickable { onKeyTap(wKey) },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = wKey.toString(),
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) VoidBlack else Color(0xFF282A3D),
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                }
            }

            // Overlay sharp/black keys
            playableWhiteKeys.forEachIndexed { idx, wKey ->
                val bKey = blackAfterWhite[wKey]
                if (bKey != null) {
                    val active = bKey in activeSet
                    val xOffset = whiteW * (idx + 1) - (blackW / 2)
                    Box(
                        modifier = Modifier
                            .offset(x = xOffset)
                            .width(blackW)
                            .height(62.dp)
                            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                            .background(
                                if (active) {
                                    Brush.verticalGradient(listOf(NeonVioletBright, NeonViolet))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF252638), PianoBlackKey))
                                }
                            )
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) NeonCyan else Color(0xFF34354F),
                                shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                            )
                            .clickable { onKeyTap(bKey) },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = bKey.toString(),
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) VoidBlack else Color(0xFFB3B6D1),
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
