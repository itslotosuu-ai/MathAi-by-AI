package com.mathai.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.mathai.core.ExpressionEngine
import com.mathai.core.FormulaLibrary
import com.mathai.core.EquationSolver
import com.mathai.core.MathTextParser

private val Ink = Color(0xFF75E6A5)
private val Bg = Color(0xFF101411)
private val Panel = Color(0xFF1A241E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MathAIApp() } }
}

@Composable
private fun MathAIApp() {
    var page by remember { mutableStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Ink, background = Bg, surface = Panel)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(selected = page == 0, onClick = { page = 0 }, icon = { Text("✎") }, label = { Text("HANDWRITE") })
                NavigationBarItem(selected = page == 1, onClick = { page = 1 }, icon = { Text("∑") }, label = { Text("FORMULAS") })
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
                Text("MathAI", style = MaterialTheme.typography.headlineLarge, color = Ink)
                Text(if (page == 0) "Математика начинается с записи" else "Справочник формул", color = Color.LightGray)
                Spacer(Modifier.height(16.dp))
                if (page == 0) HandwriteScreen(Modifier.weight(1f)) else FormulaScreen(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HandwriteScreen(modifier: Modifier = Modifier) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf(listOf<Offset>()) }
    var typed by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Нарисуй пример или введи уравнение. Распознавание рукописи ещё подключается.") }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Поле для записи", color = Ink)
        Canvas(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Panel)
                .clipToBounds()
                .pointerInput(Unit) {
                    fun keepInside(point: Offset) = Offset(
                        x = point.x.coerceIn(0f, size.width.toFloat()),
                        y = point.y.coerceIn(0f, size.height.toFloat())
                    )
                    detectDragGestures(
                        onDragStart = { current = listOf(keepInside(it)) },
                        onDrag = { change, _ -> current = current + keepInside(change.position) },
                        onDragEnd = {
                            if (current.isNotEmpty()) strokes.add(current)
                            current = emptyList()
                        },
                        onDragCancel = { current = emptyList() }
                    )
                }
        ) {
            (strokes.toList() + listOf(current)).forEach { points ->
                if (points.size > 1) { val path = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }; drawPath(path, Ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 7f)) }
            }
        }
        OutlinedTextField(value = typed, onValueChange = { typed = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Пока можно ввести выражение вручную") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { strokes.clear(); current = emptyList(); typed = ""; result = "Поле очищено." }) { Text("Очистить") }
            Button(onClick = {
                result = runCatching {
                    val parsed = MathTextParser.normalize(typed)
                    require(parsed.isNotBlank()) { "Введи пример или задачу словами." }
                    val answer = if (parsed.contains("=")) EquationSolver.solve(parsed)
                        else "Результат: " + ExpressionEngine.evaluate(parsed)
                    "Распознано: " + parsed + "\\n\\n" + answer
                }.getOrElse { "Не удалось решить: " + it.message }
            }) { Text("Решить") }
        }
        Text(result, color = Color.White, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FormulaScreen(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var ascending by remember { mutableStateOf(true) }
    val formulas = remember(query, ascending) { FormulaLibrary.all.filter { it.name.contains(query, true) || it.category.contains(query, true) }.let { if (ascending) it.sortedBy { f -> f.name.lowercase() } else it.sortedByDescending { f -> f.name.lowercase() } } }
    Column(modifier) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Поиск формулы") }, singleLine = true)
        TextButton(onClick = { ascending = !ascending }) { Text(if (ascending) "Сортировка: А–Я" else "Сортировка: Я–А") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(formulas) { f -> Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) { Text(f.name, color = Ink, style = MaterialTheme.typography.titleMedium); Text(f.category, color = Color.Gray); Text(f.expression, color = Color.White); Text(f.note, color = Color.LightGray) }
            } }
        }
    }
}
