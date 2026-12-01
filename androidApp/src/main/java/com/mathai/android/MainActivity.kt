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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.mathai.core.ExpressionEngine
import com.mathai.core.FormulaLibrary
import com.mathai.core.EquationSolver
import com.mathai.core.MathTextParser
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.Ink as MlInk
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.RecognitionContext
import com.google.mlkit.vision.digitalink.recognition.WritingArea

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
    var recognitionAlternatives by remember { mutableStateOf(listOf<String>()) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }
    var canvasHeight by remember { mutableFloatStateOf(1f) }
    var result by remember { mutableStateOf("Нарисуй пример, затем нажми «Распознать запись».") }
    var handStatus by remember { mutableStateOf("Hand AI не загружен.") }
    var recognizer by remember { mutableStateOf<DigitalInkRecognizer?>(null) }
    val model = remember {
        val identifier = requireNotNull(DigitalInkRecognitionModelIdentifier.fromLanguageTag("ru")) {
            "Русская модель рукописного ввода недоступна."
        }
        DigitalInkRecognitionModel.builder(identifier).build()
    }

    fun prepareHandAi() {
        handStatus = "Проверяю русскую модель Hand AI..."
        val manager = RemoteModelManager.getInstance()
        manager.isModelDownloaded(model)
            .addOnSuccessListener { downloaded ->
                if (downloaded) {
                    recognizer = DigitalInkRecognition.getClient(
                        DigitalInkRecognizerOptions.builder(model).build()
                    )
                    handStatus = "Hand AI готов. Можно писать без интернета."
                } else {
                    handStatus = "Загружаю русскую модель (~20 МБ)..."
                    manager.download(model, DownloadConditions.Builder().build())
                        .addOnSuccessListener {
                            recognizer = DigitalInkRecognition.getClient(
                                DigitalInkRecognizerOptions.builder(model).build()
                            )
                            handStatus = "Hand AI готов. Теперь распознавание работает офлайн."
                        }
                        .addOnFailureListener { error ->
                            handStatus = "Не удалось загрузить модель: ${error.localizedMessage ?: "ошибка"}"
                        }
                }
            }
            .addOnFailureListener { error ->
                handStatus = "Ошибка проверки модели: ${error.localizedMessage ?: "ошибка"}"
            }
    }

    fun recognizeHandwriting() {
        val activeRecognizer = recognizer
        if (activeRecognizer == null) {
            handStatus = "Сначала нажми «Подготовить Hand AI» и загрузи модель."
            return
        }
        if (strokes.isEmpty() && current.isEmpty()) {
            handStatus = "Сначала что-нибудь напиши в поле."
            return
        }
        handStatus = "Распознаю..."
        val inkBuilder = MlInk.builder()
        val allStrokes = strokes.toList() + listOf(current).filter { it.isNotEmpty() }
        val recognitionStartTime = System.currentTimeMillis()
        allStrokes.forEachIndexed { strokeIndex, points ->
            if (points.isNotEmpty()) {
                val strokeBuilder = MlInk.Stroke.builder()
                points.forEachIndexed { pointIndex, point ->
                    strokeBuilder.addPoint(
                        MlInk.Point.create(
                            point.x,
                            point.y,
                            recognitionStartTime + strokeIndex * 100000L + pointIndex * 10L
                        )
                    )
                }
                inkBuilder.addStroke(strokeBuilder.build())
            }
        }
        val context = RecognitionContext.builder()
            .setWritingArea(WritingArea(canvasWidth.coerceAtLeast(1f), canvasHeight.coerceAtLeast(1f)))
            .build()
        activeRecognizer.recognize(inkBuilder.build(), context)
            .addOnSuccessListener { recognition ->
                val candidates = recognition.candidates.map { it.text }.filter { it.isNotBlank() }.distinct().take(5)
                recognitionAlternatives = candidates
                val candidate = candidates.firstOrNull().orEmpty()
                if (candidate.isBlank()) {
                    handStatus = "Не удалось распознать запись. Попробуй написать крупнее."
                } else {
                    typed = candidate
                    handStatus = if (candidates.size > 1) "Есть варианты ниже — выбери правильный и нажми «Решить»." else "Распознано. Проверь текст и нажми «Решить»."
                }
            }
            .addOnFailureListener { error ->
                handStatus = "Ошибка распознавания: ${error.localizedMessage ?: "попробуй ещё раз"}"
            }
    }

    DisposableEffect(Unit) {
        onDispose { recognizer?.close() }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Поле для записи", color = Ink)
        Canvas(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Panel)
                .clipToBounds()
                .onSizeChanged { canvasWidth = it.width.toFloat(); canvasHeight = it.height.toFloat() }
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
                if (points.size > 1) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, Ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 7f))
                }
            }
        }
        Text(handStatus, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { prepareHandAi() }) { Text("Подготовить Hand AI") }
            Button(onClick = { recognizeHandwriting() }) { Text("Распознать запись") }
        }
        if (recognitionAlternatives.size > 1) {
            Text("Другие варианты:", color = Ink)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                recognitionAlternatives.drop(1).forEach { option ->
                    TextButton(onClick = { typed = option }) { Text(option, color = Color.White) }
                }
            }
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Распознанный текст (можно исправить)") },
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                strokes.clear()
                current = emptyList()
                typed = ""
                recognitionAlternatives = emptyList()
                result = "Поле очищено."
                handStatus = "Можно писать новый пример."
            }) { Text("Очистить") }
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
