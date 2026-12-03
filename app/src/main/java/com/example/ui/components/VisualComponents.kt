package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MindMapNode
import org.json.JSONArray

@Composable
fun StudyWeeklyBarChart(
    dailyMinutes: List<Pair<String, Int>>,
    maxMinutes: Int = 90,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barWidth = size.width / (dailyMinutes.size * 2f)
                val spacing = size.width / dailyMinutes.size

                dailyMinutes.forEachIndexed { index, pair ->
                    val fraction = (pair.second.toFloat() / maxMinutes).coerceIn(0.05f, 1f)
                    val barHeight = size.height * fraction * 0.85f
                    val x = index * spacing + (spacing - barWidth) / 2
                    val y = size.height - barHeight

                    // Track background bar
                    drawRoundRect(
                        color = surfaceVariant.copy(alpha = 0.5f),
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )

                    // Active progress bar
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dailyMinutes.forEach { (day, mins) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = day,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${mins}m",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun CircularTimerProgress(
    remainingSeconds: Int,
    totalSeconds: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "pomodoro_progress")
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    Box(
        modifier = modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
            val arcSize = Size(diameter, diameter)

            // Background Circle
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Progress Arc
            drawArc(
                color = primaryColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeFormatted,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun MindMapCanvasView(
    nodesJson: String,
    modifier: Modifier = Modifier
) {
    val nodes = parseMindMapNodes(nodesJson)
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "🧠 Interactive Concept Hierarchy",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Visual tree extracted from study notes for fast mental mapping",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        nodes.forEach { node ->
            val indent = (node.depth * 20).dp
            val isRoot = node.depth == 0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = indent, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isRoot) {
                    Text(
                        text = "└─ ",
                        color = primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            if (isRoot) primary else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = node.label,
                        color = if (isRoot) Color.White else onSurface,
                        fontWeight = if (isRoot) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (isRoot) 14.sp else 12.sp
                    )
                }
            }
        }
    }
}

fun parseMindMapNodes(json: String): List<MindMapNode> {
    if (json.isBlank()) {
        return listOf(
            MindMapNode("1", "Main Topic", null, 0),
            MindMapNode("2", "Foundational Principles", "1", 1),
            MindMapNode("3", "Equations & Laws", "1", 1),
            MindMapNode("4", "Exam Scenarios", "1", 1)
        )
    }
    return try {
        val array = JSONArray(json)
        val list = mutableListOf<MindMapNode>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                MindMapNode(
                    id = obj.optString("id", "$i"),
                    label = obj.optString("label", "Concept"),
                    parentId = if (obj.isNull("parentId")) null else obj.optString("parentId"),
                    depth = obj.optInt("depth", 0)
                )
            )
        }
        if (list.isEmpty()) {
            listOf(MindMapNode("1", "Topic Overview", null, 0))
        } else list
    } catch (e: Exception) {
        listOf(
            MindMapNode("1", "Overview", null, 0),
            MindMapNode("2", "Key Concepts", "1", 1),
            MindMapNode("3", "Practice Points", "1", 1)
        )
    }
}
