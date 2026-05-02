package com.sagar.orbis.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sagar.orbis.viewmodel.AssistantState
import com.sagar.orbis.viewmodel.VoiceAssistantViewModel

@Composable
fun ModernAssistantOverlay(
    viewModel: VoiceAssistantViewModel
) {
    val state by viewModel.state.collectAsState()
    val recognizedText by viewModel.recognizedText.collectAsState()
    val rmsLevel by viewModel.rmsLevel.collectAsState()

    if (state !is AssistantState.Idle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(enabled = false) { }
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF000000).copy(alpha = 0.9f), Color(0xFF001100).copy(alpha = 0.9f))
                        )
                    )
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                VoicePulseRing(
                    rmsLevel = rmsLevel,
                    onClick = { viewModel.handleTrigger() }
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = when (state) {
                        is AssistantState.Listening -> "LISTENING..."
                        is AssistantState.Processing -> "PROCESSING..."
                        is AssistantState.Generating -> "ORBIS GENERATING..."
                        is AssistantState.Success -> "COMPLETE"
                        is AssistantState.Error -> "ERROR"
                        else -> ""
                    },
                    color = Color(0xFF00FF41),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = if (recognizedText.isEmpty()) "Speak your command" else recognizedText,
                    color = Color.White,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 28.sp
                )
                
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    "NEURAL INTERFACE ACTIVE",
                    color = Color(0xFF00FF41).copy(alpha = 0.4f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                if (state !is AssistantState.Listening && state !is AssistantState.Idle) {
                    Button(
                        onClick = { viewModel.resetState() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF41).copy(alpha = 0.1f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("DISMISS", color = Color(0xFF00FF41), letterSpacing = 2.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun VoicePulseRing(rmsLevel: Float, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .scale(scale * (1f + rmsLevel * 0.5f))
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF00FF41).copy(alpha = 0.3f), Color.Transparent)
                    )
                )
                .blur(25.dp)
        )
        
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF00FF41), Color(0xFF008F11))
                    )
                )
                .clickable { onClick() }
        )
    }
}
