package com.ibra.downloader.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.canvas.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.graphics.drawscope.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.ibra.downloader.R
import com.ibra.downloader.ui.theme.NeonColors
import com.ibra.downloader.util.AudioSynthesizer
import com.ibra.downloader.util.NeonCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Random

@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    val audioSynthesizer = remember { AudioSynthesizer() }
    val showFireworks = mutableStateOf(false)
    val welcomeAnimation = remember { mutableStateOf(0f) }
    val particleCount = 50

    // Fireworks state
    val fireworks = remember { mutableStateOf<MutableList<Firework>>(mutableListOf()) }

    LaunchedEffect(Unit) {
        // Animate welcome text entrance
        for (i in 1..100) {
            welcomeAnimation.value = i / 100f
            delay(16)
        }
    }

    return@WelcomeScreen Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Neon animated background
        NeonCanvas(modifier = Modifier.fillMaxSize())

        // Fireworks overlay
        if (showFireworks.value) {
            FireworksDisplay(
                fireworks = fireworks,
                onComplete = { showFireworks.value = false }
            )
        }

        // Welcome content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Developer message with animated entrance
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "إبراهيم الوزاني كيسلم عليك",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonColors.Cyan,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = welcomeAnimation.value
                            scaleX = welcomeAnimation.value
                            scaleY = welcomeAnimation.value
                        }
                )

                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))

                Text(
                    text = "تبرع ليا معا راسك",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = NeonColors.Pink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = welcomeAnimation.value
                            scaleX = welcomeAnimation.value
                            scaleY = welcomeAnimation.value
                        }
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(48.dp))

            // Continue button
            Button(
                onClick = {
                    audioSynthesizer.playClick()
                    // Trigger fireworks
                    showFireworks.value = true
                    fireworks.value.clear()
                    (1..8).forEach { _ ->
                        fireworks.value.add(Firework.random())
                    }
                    // Play celebration sound
                    audioSynthesizer.playCelebration()
                    // Navigate after fireworks
                    kotlinx.coroutines.GlobalScope.launch {
                        kotlinx.coroutines.delay(2500)
                        onContinue()
                    }
                },
                modifier = Modifier
                    .width(280.dp)
                    .height(60.dp)
                    .graphicsLayer {
                        alpha = welcomeAnimation.value
                        scaleX = welcomeAnimation.value
                        scaleY = welcomeAnimation.value
                    },
                shape = RoundedCornerShape(30.dp)
            ) {
                Text(
                    text = "مرحبا بسلامك اخي ابراهيم وشكرا",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.Center
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(24.dp))

            // Version info
            Text(
                text = "IBRA-DOWNLOADER PRO v2.0",
                fontSize = 14.sp,
                color = NeonColors.Muted,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

/**
 * Fireworks display with particle effects
 */
@Composable
fun FireworksDisplay(
    fireworks: MutableState<MutableList<Firework>>,
    onComplete: () -> Unit
) {
    val animationProgress = remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        for (i in 0..100) {
            animationProgress.value = i / 100f
            delay(20)
        }
        delay(500)
        onComplete()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        fireworks.value.forEach { firework ->
            firework.draw(this, animationProgress.value, width, height)
        }
    }
}

/**
 * Firework particle system
 */
data class Firework(
    val x: Float,
    val y: Float,
    val color: androidx.compose.ui.graphics.Color,
    val particles: List<Particle> = (1..40).map { Particle.random() }
) {
    companion object {
        fun random(): Firework {
            val random = Random()
            val colors = listOf(
                NeonColors.Cyan,
                NeonColors.Pink,
                NeonColors.Green,
                NeonColors.Blue,
                NeonColors.Purple,
                NeonColors.Orange,
                NeonColors.Yellow,
                NeonColors.Red
            )
            return Firework(
                x = random.nextFloat() * 0.8f + 0.1f,
                y = random.nextFloat() * 0.6f + 0.1f,
                color = colors.random()
            )
        }
    }

    fun draw(canvas: DrawScope, progress: Float, width: Float, height: Float) {
        val cx = x * width
        val cy = y * height

        particles.forEach { particle ->
            val p = progress
            val currentX = cx + particle.velocityX * p * 300
            val currentY = cy + particle.velocityY * p * 300 + particle.gravity * p * p * 500
            val alpha = (1f - p) * particle.initialAlpha
            val size = particle.size * (1f - p * 0.5f)

            if (alpha > 0.01f) {
                canvas.drawCircle(
                    color = color.copy(alpha = alpha),
                    center = Offset(currentX, currentY),
                    radius = size
                )
            }
        }

        // Central explosion flash
        if (progress < 0.3f) {
            val flashAlpha = (1f - progress / 0.3f) * 0.8f
            val flashRadius = progress * 200f
            canvas.drawCircle(
                color = color.copy(alpha = flashAlpha),
                center = Offset(cx, cy),
                radius = flashRadius,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
        }
    }
}

data class Particle(
    val velocityX: Float,
    val velocityY: Float,
    val gravity: Float,
    val size: Float,
    val initialAlpha: Float
) {
    companion object {
        fun random(): Particle {
            val random = Random()
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = random.nextFloat() * 0.8f + 0.3f
            return Particle(
                velocityX = kotlin.math.cos(angle) * speed,
                velocityY = kotlin.math.sin(angle) * speed,
                gravity = random.nextFloat() * 0.5f + 0.2f,
                size = random.nextFloat() * 4f + 2f,
                initialAlpha = random.nextFloat() * 0.5f + 0.5f
            )
        }
    }
}