package com.zeroxapp.mynotes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.zeroxapp.mynotes.data.model.DrawingStroke
import com.zeroxapp.mynotes.data.model.PointData
import com.zeroxapp.mynotes.data.model.StrokeType
import kotlin.math.sqrt

@Composable
fun DrawingCanvas(
    modifier: Modifier = Modifier,
    strokes: List<DrawingStroke>,
    onStrokesChanged: (List<DrawingStroke>) -> Unit,
    currentColor: Color,
    currentWidth: Float,
    currentTool: StrokeType,
    isEnabled: Boolean = true
) {
    var activePoints = remember { mutableStateListOf<PointData>() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isEnabled, currentTool, currentColor, currentWidth) {
                if (!isEnabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        activePoints.clear()
                        activePoints.add(PointData(offset.x, offset.y))
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            val newStroke = DrawingStroke(
                                points = activePoints.toList(),
                                color = currentColor.toArgb(),
                                width = currentWidth,
                                type = currentTool
                            )
                            onStrokesChanged(strokes + newStroke)
                            activePoints.clear()
                        }
                    },
                    onDragCancel = {
                        activePoints.clear()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val lastPoint = activePoints.lastOrNull()
                        val newPoint = PointData(
                            x = change.position.x,
                            y = change.position.y
                        )
                        
                        if (currentTool == StrokeType.ERASER) {
                            // Erase mode: erase any stroke that intersects with the eraser position
                            val currentPos = Offset(change.position.x, change.position.y)
                            val remainingStrokes = strokes.filterNot { stroke ->
                                stroke.points.any { pt ->
                                    val dist = distance(Offset(pt.x, pt.y), currentPos)
                                    dist < currentWidth // within eraser radius
                                }
                            }
                            if (remainingStrokes.size != strokes.size) {
                                onStrokesChanged(remainingStrokes)
                            }
                        } else {
                            activePoints.add(newPoint)
                        }
                    }
                )
            }
    ) {
        // Draw completed strokes
        strokes.forEach { stroke ->
            drawStroke(stroke)
        }

        // Draw active stroke in progress
        if (activePoints.isNotEmpty() && currentTool != StrokeType.ERASER) {
            val activeStroke = DrawingStroke(
                points = activePoints.toList(),
                color = currentColor.toArgb(),
                width = currentWidth,
                type = currentTool
            )
            drawStroke(activeStroke)
        }
    }
}

private fun distance(p1: Offset, p2: Offset): Float {
    val dx = p1.x - p2.x
    val dy = p1.y - p2.y
    return sqrt(dx * dx + dy * dy)
}

private fun Color.toArgb(): Int {
    return (this.alpha * 255.0f + 0.5f).toInt() shl 24 or
           ((this.red * 255.0f + 0.5f).toInt() shl 16) or
           ((this.green * 255.0f + 0.5f).toInt() shl 8) or
           (this.blue * 255.0f + 0.5f).toInt()
}

private fun Int.toColor(): Color {
    return Color(
        alpha = ((this shr 24) and 0xFF) / 255f,
        red = ((this shr 16) and 0xFF) / 255f,
        green = ((this shr 8) and 0xFF) / 255f,
        blue = (this and 0xFF) / 255f
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: DrawingStroke) {
    if (stroke.points.size < 2) return

    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x, first.y)
        for (i in 1 until stroke.points.size) {
            val pt = stroke.points[i]
            lineTo(pt.x, pt.y)
        }
    }

    val color = stroke.color.toColor()

    when (stroke.type) {
        StrokeType.PEN -> {
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = stroke.width,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        StrokeType.PENCIL -> {
            // Pencil: slightly transparent and thinner
            drawPath(
                path = path,
                color = color.copy(alpha = 0.6f),
                style = Stroke(
                    width = stroke.width * 0.7f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        StrokeType.MARKER -> {
            // Marker: flat thick stroke
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = stroke.width * 1.5f,
                    cap = StrokeCap.Square,
                    join = StrokeJoin.Bevel
                )
            )
        }
        StrokeType.HIGHLIGHTER -> {
            // Highlighter: semi-transparent, broad, drawn with BlendMode.Multiply or alpha
            drawPath(
                path = path,
                color = color.copy(alpha = 0.3f),
                style = Stroke(
                    width = stroke.width * 2.5f,
                    cap = StrokeCap.Square,
                    join = StrokeJoin.Bevel
                )
            )
        }
        else -> {} // Eraser is handled in input touch processing
    }
}
