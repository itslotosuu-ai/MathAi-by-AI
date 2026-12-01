package com.mathai.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.mathai.core.FormulaLibrary

private val Green = Color(0xFF75E6A5)
private val Dark = Color(0xFF101411)

class WatchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { WatchHome() } }
}

@Composable
private fun WatchHome() {
    var screen by remember { mutableStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Green, background = Dark, surface = Color(0xFF1A241E))) {
        Column(Modifier.fillMaxSize().background(Dark).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("MathAI", color = Green, style = MaterialTheme.typography.titleLarge)
            if (screen == 0) {
                Button(onClick = { screen = 1 }, modifier = Modifier.fillMaxWidth()) { Text("✎ HANDWRITE") }
                Button(onClick = { screen = 2 }, modifier = Modifier.fillMaxWidth()) { Text("∑ FORMULAS") }
            } else if (screen == 1) {
                WatchInkPad()
                TextButton(onClick = { screen = 0 }) { Text("Назад") }
            } else {
                Column(Modifier.weight(1f)) {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(FormulaLibrary.all.size) { i ->
                            val f = FormulaLibrary.all[i]
                            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Text(f.name, color = Green, style = MaterialTheme.typography.labelLarge)
                                Text(f.expression, color = Color.White, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                TextButton(onClick = { screen = 0 }) { Text("Назад") }
            }
        }
    }
}

@Composable
private fun WatchInkPad() {
    var lines by remember { mutableStateOf(listOf<List<Offset>>()) }
    var active by remember { mutableStateOf(listOf<Offset>()) }
    Canvas(Modifier.fillMaxWidth().height(170.dp).background(Color(0xFF1A241E), CircleShape).pointerInput(Unit) {
        detectDragGestures(onDragStart = { active = listOf(it) }, onDrag = { change, _ -> active = active + change.position }, onDragEnd = { lines = lines + listOf(active); active = emptyList() })
    }) {
        (lines + listOf(active)).forEach { points ->
            if (points.size > 1) { val p = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }; drawPath(p, Green, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)) }
        }
    }
    Text("Рисуй пальцем", color = Green, style = MaterialTheme.typography.labelSmall)
}
