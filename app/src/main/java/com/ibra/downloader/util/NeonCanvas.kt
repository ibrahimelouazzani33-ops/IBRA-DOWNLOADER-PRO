package com.ibra.downloader.util

import android.graphics.Color
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.canvas.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.px
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Floating Neon Canvas - 60fps animated background with geometric symbols
 * Pure Compose implementation, no heavy images or videos
 */
@Composable
fun NeonCanvas(
    modifier: Modifier = Modifier.fillMaxSize(),
    particleCount: Int = 60,
    symbolCount: Int = 12
) {
    val infiniteTransition = rememberInfiniteTransition(label = "neon_canvas")

    // Animation values
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = { it }),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "time"
    )

    val glowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f, // 2 * PI
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = { it }),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "glow"
    )

    // Generate particles once
    val particles = remember(particleCount) {
        (1..particleCount).map { NeonParticle.random() }
    }

    // Generate symbols once
    val symbols = remember(symbolCount) {
        (1..symbolCount).map { NeonSymbol.random() }
    }

    // Generate grid lines
    val gridLines = remember {
        generateGridLines()
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val centerX = width / 2
        val centerY = height / 2

        // Draw grid background
        drawGrid(gridLines, time, width, height)

        // Draw particles
        particles.forEach { particle ->
            particle.draw(this, time, glowPhase, width, height)
        }

        // Draw floating symbols
        symbols.forEach { symbol ->
            symbol.draw(this, time, glowPhase, width, height)
        }

        // Draw center glow
        drawCenterGlow(this, centerX, centerY, glowPhase, width, height)

        // Draw scan lines
        drawScanLines(this, time, width, height)
    }
}

data class NeonParticle(
    val x: Float, // 0-1 normalized
    val y: Float,
    val baseRadius: Float,
    val speed: Float,
    val angle: Float,
    val colorIndex: Int,
    val pulsePhase: Float,
    val trailLength: Int
) {
    companion object {
        private val random = java.util.Random()
        private val colors = listOf(
            NeonColors.Cyan,
            NeonColors.Pink,
            NeonColors.Green,
            NeonColors.Blue,
            NeonColors.Purple,
            NeonColors.Orange
        )

        fun random(): NeonParticle {
            return NeonParticle(
                x = random.nextFloat(),
                y = random.nextFloat(),
                baseRadius = random.nextFloat() * 2f + 1f,
                speed = random.nextFloat() * 0.0005f + 0.0001f,
                angle = random.nextFloat() * 6.28318f,
                colorIndex = random.nextInt(colors.size),
                pulsePhase = random.nextFloat() * 6.28318f,
                trailLength = random.nextInt(5) + 1
            )
        }
    }

    fun draw(canvas: DrawScope, time: Float, glowPhase: Float, width: Float, height: Float) {
        val color = colors[colorIndex]
        val currentX = (x + cos(angle + time * speed * 1000) * 0.02f) * width
        val currentY = (y + sin(angle + time * speed * 1000) * 0.02f) * height

        // Pulsing radius
        val pulse = (sin(time * 0.005 + pulsePhase) + 1f) / 2f
        val radius = (baseRadius + pulse * 3f).px

        // Glow effect
        val glowAlpha = (sin(glowPhase + pulsePhase) + 1f) / 2f * 0.3f + 0.1f

        // Draw glow
        canvas.drawCircle(
            color = color.copy(alpha = glowAlpha),
            center = Offset(currentX, currentY),
            radius = radius * 3
        )

        // Draw core
        canvas.drawCircle(
            color = color.copy(alpha = 0.8f),
            center = Offset(currentX, currentY),
            radius = radius
        )

        // Draw trail
        (1..trailLength).forEach { i ->
            val trailAlpha = (1f - i / trailLength.toFloat()) * 0.3f
            val trailRadius = radius * (1f - i / trailLength.toFloat() * 0.7f)
            val trailX = currentX - cos(angle + time * speed * 1000) * i * 8f
            val trailY = currentY - sin(angle + time * speed * 1000) * i * 8f
            canvas.drawCircle(
                color = color.copy(alpha = trailAlpha),
                center = Offset(trailX, trailY),
                radius = trailRadius
            )
        }
    }
}

data class NeonSymbol(
    val x: Float, // 0-1 normalized
    val y: Float,
    val symbolType: SymbolType,
    val size: Float,
    val rotationSpeed: Float,
    val colorIndex: Int,
    val pulseSpeed: Float,
    val orbitRadius: Float,
    val orbitSpeed: Float,
    val orbitPhase: Float
) {
    enum class SymbolType {
        CIRCLE, TRIANGLE, SQUARE, HEXAGON, DIAMOND, CROSS, STAR, TECH
    }

    companion object {
        private val random = java.util.Random()
        private val colors = listOf(
            NeonColors.Cyan,
            NeonColors.Pink,
            NeonColors.Green,
            NeonColors.Blue,
            NeonColors.Purple,
            NeonColors.Orange,
            NeonColors.Yellow,
            NeonColors.Red
        )

        fun random(): NeonSymbol {
            return NeonSymbol(
                x = random.nextFloat(),
                y = random.nextFloat(),
                symbolType = SymbolType.values().random(),
                size = random.nextFloat() * 30f + 20f,
                rotationSpeed = (random.nextFloat() - 0.5f) * 0.001f,
                colorIndex = random.nextInt(colors.size),
                pulseSpeed = random.nextFloat() * 0.002f + 0.001f,
                orbitRadius = random.nextFloat() * 50f + 20f,
                orbitSpeed = random.nextFloat() * 0.0003f + 0.0001f,
                orbitPhase = random.nextFloat() * 6.28318f
            )
        }
    }

    fun draw(canvas: DrawScope, time: Float, glowPhase: Float, width: Float, height: Float) {
        val color = colors[colorIndex]

        // Orbit motion
        val orbitX = cos(time * orbitSpeed * 1000 + orbitPhase) * orbitRadius
        val orbitY = sin(time * orbitSpeed * 1000 + orbitPhase) * orbitRadius

        val currentX = (x * width) + orbitX
        val currentY = (y * height) + orbitY

        // Pulsing size
        val pulse = (sin(time * pulseSpeed * 1000) + 1f) / 2f
        val currentSize = (size + pulse * 10f).px

        // Rotation
        val rotation = time * rotationSpeed * 1000

        // Glow intensity
        val glowIntensity = (sin(glowPhase + orbitPhase) + 1f) / 2f * 0.4f + 0.2f

        canvas.drawIntoCanvas { canvas ->
            canvas.translate(currentX, currentY)
            canvas.rotate(rotation.degrees)

            // Outer glow
            drawSymbolShape(canvas, symbolType, currentSize * 1.5f, color.copy(alpha = glowIntensity * 0.3f))

            // Main symbol
            drawSymbolShape(canvas, symbolType, currentSize, color.copy(alpha = 0.9f))

            // Inner highlight
            drawSymbolShape(canvas, symbolType, currentSize * 0.5f, Color.White.copy(alpha = 0.3f))
        }
    }

    private fun DrawScope.drawSymbolShape(canvas: DrawScope, type: SymbolType, size: Float, color: androidx.compose.ui.graphics.Color) {
        val half = size / 2
        when (type) {
            SymbolType.CIRCLE -> canvas.drawCircle(color, Offset(0f, 0f), half, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
            SymbolType.TRIANGLE -> drawTriangle(canvas, size, color)
            SymbolType.SQUARE -> drawSquare(canvas, size, color)
            SymbolType.HEXAGON -> drawPolygon(canvas, 6, size, color)
            SymbolType.DIAMOND -> drawDiamond(canvas, size, color)
            SymbolType.CROSS -> drawCross(canvas, size, color)
            SymbolType.STAR -> drawStar(canvas, size, color)
            SymbolType.TECH -> drawTechSymbol(canvas, size, color)
        }
    }

    private fun DrawScope.drawTriangle(canvas: DrawScope, size: Float, color: androidx.compose.ui.graphics.Color) {
        val half = size / 2
        val height = size * 0.866f
        val path = Path().apply {
            moveTo(0f, -height * 2f / 3f)
            lineTo(-half, height / 3f)
            lineTo(half, height / 3f)
            close()
        }
        canvas.drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
    }

    private fun DrawScope.drawSquare(canvas: DrawScope, size: Float, color: androidx.compose.ui.graphics.Color) {
        val half = size / 2
        val path = Path().apply {
            moveTo(-half, -half)
            lineTo(half, -half)
            lineTo(half, half)
            lineTo(-half, half)
            close()
        }
        canvas.drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
    }

    private fun DrawScope.drawPolygon(canvas: DrawScope, sides: Int, size: Float, color: androidx.compose.ui.graphics.Color) {
        val radius = size / 2
        val path = Path()
        for (i in 0..sides) {
            val angle = (i * 2 * 3.14159f / sides) - 3.14159f / 2
            val x = cos(angle) * radius
            val y = sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
    }

    private fun DrawScope.drawDiamond(canvas: DrawScope, size: Float, color: androidx.compose.ui.graphics.Color) {
        val half = size / 2
        val path = Path().apply {
            moveTo(0f, -half)
            lineTo(half, 0f)
            lineTo(0f, half)
            lineTo(-half, 0f)
            close()
        }
        canvas.drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
    }

    private fun DrawScope.drawCross(canvas: DrawScope, size: Float, color: androidx.compose.ui.graphics.Color) {
        val half = size / 2
        val thickness = size * 0.15f
        canvas.drawRect(
            color = color,
            topLeft = Offset(-thickness / 2, -half),
            size = Size(thickness, size)
        )
        canvas.drawRect(
            color = color,
            topLeft = Offset(-half, -thickness / 2),
            size = Size(size, thickness)
        )
    }

    private fun DrawScope.drawStar(canvas: DrawScope, size: Float, color: androidx.compose.ui.graphics.Color) {
        val outerRadius = size / 2
        val innerRadius = size / 5
        val path = Path()
        for (i in 0..9) {
            val angle = (i * 3.14159f / 5) - 3.14159f / 2
            val radius = if (i % 2 == 0) outerRadius else innerRadius
            val x = cos(angle) * radius
            val y = sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
    }

    private fun DrawScope.drawTechSymbol(canvas: DrawScope, size: Float, color: androidx.compose.ui.graphics.Color) {
        // Circuit-like symbol: square with corners
        val half = size / 2
        val cornerSize = size * 0.2f

        // Center square
        canvas.drawRect(
            color = color,
            topLeft = Offset(-half / 2, -half / 2),
            size = Size(half, half),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
        )

        // Corner brackets
        val corners = listOf(
            Offset(-half, -half) to Offset(1f, 1f),
            Offset(half, -half) to Offset(-1f, 1f),
            Offset(-half, half) to Offset(1f, -1f),
            Offset(half, half) to Offset(-1f, -1f)
        )

        corners.forEach { (corner, dir) ->
            val cx = corner.x
            val cy = corner.y
            val dx = dir.x * cornerSize
            val dy = dir.y * cornerSize

            canvas.drawLine(
                color = color,
                start = Offset(cx, cy),
                end = Offset(cx + dx, cy),
                strokeWidth = 2f
            )
            canvas.drawLine(
                color = color,
                start = Offset(cx, cy),
                end = Offset(cx, cy + dy),
                strokeWidth = 2f
            )
        }
    }
}

private fun generateGridLines(): List<GridLine> {
    val lines = mutableListOf<GridLine>()
    val random = java.util.Random()

    // Horizontal lines
    (0..10).forEach { i ->
        val y = i / 10f
        val speed = (random.nextFloat() - 0.5f) * 0.0001f
        val alpha = random.nextFloat() * 0.1f + 0.02f
        lines.add(GridLine(true, y, speed, alpha))
    }

    // Vertical lines
    (0..10).forEach { i ->
        val x = i / 10f
        val speed = (random.nextFloat() - 0.5f) * 0.0001f
        val alpha = random.nextFloat() * 0.1f + 0.02f
        lines.add(GridLine(false, x, speed, alpha))
    }

    return lines
}

data class GridLine(
    val isHorizontal: Boolean,
    val position: Float, // 0-1
    val speed: Float,
    val baseAlpha: Float
)

private fun DrawScope.drawGrid(lines: List<GridLine>, time: Float, width: Float, height: Float) {
    lines.forEach { line ->
        val animatedPos = (line.position + time * line.speed * 1000) % 1f
        val alpha = line.baseAlpha * (0.5f + 0.5f * kotlin.math.sin(time * 0.001f + line.position * 6.28318f))

        if (line.isHorizontal) {
            val y = animatedPos * height
            drawLine(
                color = NeonColors.Cyan.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 0.5f
            )
        } else {
            val x = animatedPos * width
            drawLine(
                color = NeonColors.Pink.copy(alpha = alpha),
                start = Offset(x, 0f),
                end = Offset(x, height),
                strokeWidth = 0.5f
            )
        }
    }
}

private fun DrawScope.drawCenterGlow(canvas: DrawScope, centerX: Float, centerY: Float, glowPhase: Float, width: Float, height: Float) {
    val maxRadius = kotlin.math.min(width, height) * 0.4f
    val pulse = (kotlin.math.sin(glowPhase) + 1f) / 2f
    val radius = maxRadius * (0.3f + pulse * 0.4f)

    // Multiple glow layers
    listOf(
        NeonColors.Cyan.copy(alpha = 0.04f),
        NeonColors.Pink.copy(alpha = 0.03f),
        NeonColors.Blue.copy(alpha = 0.02f)
    ).forEachIndexed { i, color ->
        val r = radius * (1f + i * 0.3f)
        drawCircle(
            color = color,
            center = Offset(centerX, centerY),
            radius = r,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
        )
    }

    // Center point
    drawCircle(
        color = NeonColors.Cyan.copy(alpha = 0.6f),
        center = Offset(centerX, centerY),
        radius = 4f
    )
}

private fun DrawScope.drawScanLines(canvas: DrawScope, time: Float, width: Float, height: Float) {
    val lineCount = 3
    val scanSpeed = 0.0005f

    (0 until lineCount).forEach { i ->
        val phase = (time * scanSpeed * 1000 + i * 2.094f) % 6.28318f // 2*PI/3
        val y = (phase / 6.28318f) * height
        val alpha = (kotlin.math.sin(phase) + 1f) / 2f * 0.05f

        drawLine(
            color = NeonColors.Cyan.copy(alpha = alpha),
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1f
        )
    }
}

// NeonColors object for easy access
object NeonColors {
    val Black = Color(0xFF0A0A0F)
    val Dark = Color(0xFF0D0D1A)
    val Darker = Color(0xFF050508)
    val Cyan = Color(0xFF00FFFF)
    val Pink = Color(0xFFFF00FF)
    val Green = Color(0xFF39FF14)
    val Blue = Color(0xFF0080FF)
    val Purple = Color(0xFFBC13FE)
    val Orange = Color(0xFFFF6600)
    val Yellow = Color(0xFFFFFF00)
    val Red = Color(0xFFFF073A)
    val White = Color(0xFFFFFFFF)
    val Primary = Color(0xFFB0B0C0)
    val Secondary = Color(0xFF8080A0)
    val Muted = Color(0xFF606080)
    val SurfaceDark = Color(0xFF1A1A2E)
    val SurfaceCard = Color(0xFF16162A)
    val SurfaceElevated = Color(0xFF1E1E3A)
    val DividerNeon = Color(0xFF303050)
    val SuccessGreen = Color(0xFF00FF88)
    val WarningOrange = Color(0xFFFFB800)
    val ErrorRed = Color(0xFFFF3366)
    val InfoBlue = Color(0xFF00D4FF)
}