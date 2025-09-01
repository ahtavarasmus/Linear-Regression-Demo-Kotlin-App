package com.example.linearregressionapp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.linearregressionapp.ui.theme.LinearRegressionAppTheme
import kotlin.math.pow
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LinearRegressionAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PlotScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
data class Point(val x: Float, val y: Float)
@Composable
fun PlotScreen(modifier: Modifier = Modifier) {
    var points by remember { mutableStateOf(listOf<Point>()) }
    var lineParams by remember { mutableStateOf(Pair(0f, 0f)) } // (a: slope, b: intercept)
    var canvasSize by remember { mutableStateOf(IntSize(0, 0)) }
    // Calculate linear regression whenever points or canvas size change
    LaunchedEffect(points, canvasSize) {
        if (points.size >= 2 && canvasSize.width > 0 && canvasSize.height > 0) {
            val originX = canvasSize.width / 2f
            val originY = canvasSize.height / 2f
            // Transform points to centered coordinate system
            val transformedPoints = points.map { Point(it.x - originX, -(it.y - originY)) }
            val n = transformedPoints.size
            val sumX = transformedPoints.sumOf { it.x.toDouble() }
            val sumY = transformedPoints.sumOf { it.y.toDouble() }
            val sumXY = transformedPoints.sumOf { (it.x * it.y).toDouble() }
            val sumXX = transformedPoints.sumOf { it.x.toDouble().pow(2) }
            // Check for zero denominator (vertical line case)
            val denominator = n * sumXX - sumX * sumX
            if (denominator != 0.0) {
                val a = (n * sumXY - sumX * sumY) / denominator
                val b = (sumY * sumXX - sumX * sumXY) / denominator
                lineParams = Pair(a.toFloat(), b.toFloat())
            } else {
                // Handle vertical line case (no slope, intercept irrelevant)
                lineParams = Pair(Float.POSITIVE_INFINITY, 0f)
            }
        } else {
            lineParams = Pair(0f, 0f)
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    points = points + Point(offset.x, offset.y)
                }
            }
            .onSizeChanged { size ->
                canvasSize = size
            }
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val originX = canvasWidth / 2
        val originY = canvasHeight / 2
        // Draw X and Y axes
        drawLine(
            color = Color.Black,
            start = Offset(0f, originY),
            end = Offset(canvasWidth, originY),
            strokeWidth = 5f
        )
        drawLine(
            color = Color.Black,
            start = Offset(originX, 0f),
            end = Offset(originX, canvasHeight),
            strokeWidth = 5f
        )
        // Draw points
        points.forEach { point ->
            drawCircle(
                color = Color.Red,
                radius = 5f,
                center = Offset(point.x, point.y)
            )
        }
        // Draw regression line if there are enough points
        if (points.size >= 2) {
            val (a, b) = lineParams
            if (a.isFinite()) {
                // Transform back to screen coordinates
                val x1 = 0f
                val y1 = -a * (x1 - originX) - b + originY // Note the -b due to y-axis flip
                val x2 = canvasWidth
                val y2 = -a * (x2 - originX) - b + originY
                drawLine(
                    color = Color.Blue,
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            } else {
                // Draw vertical line at average x
                val avgX = points.map { it.x }.average().toFloat()
                drawLine(
                    color = Color.Blue,
                    start = Offset(avgX, 0f),
                    end = Offset(avgX, canvasHeight),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
