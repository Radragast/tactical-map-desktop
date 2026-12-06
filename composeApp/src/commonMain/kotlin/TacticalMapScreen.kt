package com.example.tacticalmap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Font
import org.jetbrains.skia.Typeface

private const val GRID = 10
private const val CELL_M = 100f

private fun dirFromAzimuth(azDeg: Float): Offset {
    val r = Math.toRadians(azDeg.toDouble())
    return Offset(sin(r).toFloat(), -cos(r).toFloat())
}

private fun azimuthTo(from: Offset, to: Offset): Float {
    val d = to - from
    val a = Math.toDegrees(atan2(d.x, -d.y).toDouble()).toFloat()
    return if (a < 0) a + 360f else a
}

private fun gridRef(p: Offset): String {
    val x = p.x.coerceIn(0f, GRID - 0.001f)
    val y = p.y.coerceIn(0f, GRID - 0.001f)
    val letter = 'A' + x.toInt()
    val row = y.toInt() + 1
    val tx = ((x - x.toInt()) * 10).toInt()
    val ty = ((y - y.toInt()) * 10).toInt()
    return "$letter$row $tx:$ty"
}

private fun geom(w: Float, h: Float): FloatArray {
    val side = minOf(w, h)
    return floatArrayOf(side / GRID, (w - side) / 2f, (h - side) / 2f)
}

private fun rayLength(o: Offset, d: Offset): Float {
    var t = GRID * 2f
    if (d.x > 1e-6) t = min(t, (GRID - o.x) / d.x) else if (d.x < -1e-6) t = min(t, -o.x / d.x)
    if (d.y > 1e-6) t = min(t, (GRID - o.y) / d.y) else if (d.y < -1e-6) t = min(t, -o.y / d.y)
    return t
}

private enum class Tool { NONE, LINE, COMPASS }

@Composable
fun TacticalMapScreen(mission: Mission, onBack: () -> Unit) {
    var marker by remember { mutableStateOf(Offset(5f, 5f)) }
    var snap by remember { mutableStateOf(true) }
    var showHelp by remember { mutableStateOf(false) }
    
    var currentTool by remember { mutableStateOf(Tool.NONE) }
    var drawnLine by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var drawnCircle by remember { mutableStateOf<Float?>(null) }
    
    // Для рисования в реальном времени
    var isDrawing by remember { mutableStateOf(false) }
    var drawEnd by remember { mutableStateOf(Offset.Zero) }
    var currentAzimuth by remember { mutableStateOf(0f) }
    var currentRadius by remember { mutableStateOf(0f) }

    val observer = mission.observers.first()
    val obs = observer.position
    val gun = mission.gunPosition

    val labelPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.argb(150, 60, 60, 50)
            textSize = 26f
            isAntiAlias = true
        }
    }
    
    val labelPaint = remember {
    Paint().apply {
        color = 0x963C3C32.toInt() // ARGB: 150, 60, 60, 50
        isAntiAlias = true
    }
}
val labelFont = remember {
    Font(Typeface.makeFromName("monospace", org.jetbrains.skia.FontStyle.NORMAL), 26f)
}

val hudPaint = remember {
    Paint().apply {
        color = 0xFF2E7D32.toInt() // ARGB: 255, 46, 125, 50
        isAntiAlias = true
    }
}
val hudFont = remember {
    Font(Typeface.makeFromName("monospace", org.jetbrains.skia.FontStyle.BOLD), 32f)
}

    val azimuth = azimuthTo(gun, marker)
    val distance = (marker - gun).getDistance() * CELL_M
    val error = (marker - mission.trueTarget).getDistance() * CELL_M
    val solved = error < 25f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEDE6D3))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("← Назад", fontSize = 13.sp, color = Color(0xFF3A3A2A))
            }
            Text(
                text = "📩 НАБЛЮДАТЕЛЬ ${gridRef(obs)}",
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF3A3A2A),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { showHelp = true }) {
                Text("❓", fontSize = 18.sp)
            }
        }

        val azText = if (observer.azimuthError > 0) {
            "${observer.azimuth.toInt()}°±${observer.azimuthError.toInt()}°"
        } else {
            "${observer.azimuth.toInt()}°"
        }
        
        val distText = if (observer.distanceError > 0) {
            "${observer.distance.toInt()}±${observer.distanceError.toInt()} м"
        } else {
            "${observer.distance.toInt()} м"
        }

        Text(
            text = "Цель — азимут $azText, дальность $distText.\n" +
                    "Наша позиция: ${gridRef(gun)}.",
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF3A3A2A)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ToolButton(
                text = "📏 Линейка",
                selected = currentTool == Tool.LINE,
                onClick = { currentTool = Tool.LINE }
            )
            ToolButton(
                text = "🔵 Циркуль",
                selected = currentTool == Tool.COMPASS,
                onClick = { currentTool = Tool.COMPASS }
            )
            ToolButton(
                text = "🎯 Метка",
                selected = currentTool == Tool.NONE,
                onClick = { currentTool = Tool.NONE }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Switch(checked = snap, onCheckedChange = { snap = it })
            Text("  магнит 10 м", fontSize = 13.sp, color = Color(0xFF3A3A2A))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(currentTool, snap) {
                    detectTapGestures { p ->
                        when (currentTool) {
                            Tool.NONE -> place(p.x, p.y, size.width.toFloat(), size.height.toFloat())
                            else -> {}
                        }
                    }
                }
                .pointerInput(currentTool, snap) {
                    detectDragGestures(
                        onDragStart = { p ->
                            when (currentTool) {
                                Tool.NONE -> place(p.x, p.y, size.width.toFloat(), size.height.toFloat())
                                Tool.LINE, Tool.COMPASS -> {
                                    isDrawing = true
                                    drawEnd = p
                                }
                            }
                        },
                        onDrag = { change, _ ->
                            when (currentTool) {
                                Tool.NONE -> place(
                                    change.position.x, change.position.y,
                                    size.width.toFloat(), size.height.toFloat()
                                )
                                Tool.LINE, Tool.COMPASS -> {
                                    if (isDrawing) {
                                        drawEnd = change.position
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            when (currentTool) {
                                Tool.LINE -> {
                                    if (isDrawing) {
                                        val (cell, ox, oy) = geom(size.width.toFloat(), size.height.toFloat())
                                        val obsPx = Offset(ox + obs.x * cell, oy + obs.y * cell)
                                        // Магнит к углам (каждые 5°)
                                        val snappedAz = (currentAzimuth / 5f).roundToInt() * 5f
                                        val d = dirFromAzimuth(snappedAz)
                                        val endPt = obsPx + d * rayLength(obs, d) * cell
                                        drawnLine = Pair(obsPx, endPt)
                                    }
                                }
                                Tool.COMPASS -> {
                                    if (isDrawing) {
                                        val (cell, ox, oy) = geom(size.width.toFloat(), size.height.toFloat())
                                        val obsPx = Offset(ox + obs.x * cell, oy + obs.y * cell)
                                        // Магнит к расстояниям (каждые 50м)
                                        val snappedRadius = (currentRadius / 50f).roundToInt() * 50f
                                        drawnCircle = snappedRadius / CELL_M
                                    }
                                }
                                Tool.NONE -> {}
                            }
                            isDrawing = false
                        }
                    )
                }
        ) {
            val (cell, ox, oy) = geom(size.width, size.height)
            fun px(g: Offset) = Offset(ox + g.x * cell, oy + g.y * cell)
            val obsPx = px(obs)

            drawRect(
                color = Color(0xFFF7F2E2),
                topLeft = Offset(ox, oy),
                size = androidx.compose.ui.geometry.Size(cell * GRID, cell * GRID)
            )

            for (i in 0..GRID) {
                val major = i % 5 == 0
                val c = if (major) Color(0xFF8A8A70) else Color(0xFFBDBBA0)
                val wdt = if (major) 2.5f else 1f
                drawLine(c, Offset(ox + i * cell, oy), Offset(ox + i * cell, oy + GRID * cell), wdt)
                drawLine(c, Offset(ox, oy + i * cell), Offset(ox + GRID * cell, oy + i * cell), wdt)
            }

            val nc = drawContext.canvas.nativeCanvas
            for (i in 0 until GRID) {
                nc.drawString(('A' + i).toString(), ox + i * cell + 6f, oy + 26f, labelFont, labelPaint)
                nc.drawString((i + 1).toString(), ox + 6f, oy + i * cell + 46f, labelFont, labelPaint)
                nc.drawString("N ↑", ox + GRID * cell - 70f, oy + 30f, labelFont, labelPaint)
            }

            // Для уровня 2: рисуем сектор и кольцо как подсказку
            if (mission.level == 2 && observer.azimuthError > 0) {
                val az1 = observer.azimuth - observer.azimuthError
                val az2 = observer.azimuth + observer.azimuthError
                val d1 = dirFromAzimuth(az1)
                val d2 = dirFromAzimuth(az2)
                
                drawLine(
                    color = Color(0xFF2E7D32).copy(alpha = 0.5f),
                    start = obsPx,
                    end = obsPx + d1 * rayLength(obs, d1) * cell,
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawLine(
                    color = Color(0xFF2E7D32).copy(alpha = 0.5f),
                    start = obsPx,
                    end = obsPx + d2 * rayLength(obs, d2) * cell,
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
            
            if (mission.level == 2 && observer.distanceError > 0) {
                val r1 = (observer.distance - observer.distanceError) / CELL_M
                val r2 = (observer.distance + observer.distanceError) / CELL_M
                drawCircle(
                    color = Color(0xFF2E7D32).copy(alpha = 0.3f),
                    radius = r1 * cell,
                    center = obsPx,
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
                )
                drawCircle(
                    color = Color(0xFF2E7D32).copy(alpha = 0.3f),
                    radius = r2 * cell,
                    center = obsPx,
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
                )
            }

            drawCircle(Color(0xFF2E7D32), 14f, obsPx)
            drawCircle(Color(0xFF2E7D32), 24f, obsPx, style = Stroke(2f))

            drawCircle(Color(0xFF1565C0), 14f, px(gun))
            drawCircle(Color(0xFF1565C0), 24f, px(gun), style = Stroke(2f))

            // Линейка: рисуем в реальном времени от наблюдателя
            if (currentTool == Tool.LINE && isDrawing) {
                val az = azimuthTo(obsPx, drawEnd)
                currentAzimuth = az
                // Магнит к углам
                val snappedAz = (az / 5f).roundToInt() * 5f
                val d = dirFromAzimuth(snappedAz)
                val endPt = obsPx + d * rayLength(obs, d) * cell
                
                drawLine(
                    color = Color(0xFF2E7D32),
                    start = obsPx,
                    end = endPt,
                    strokeWidth = 3f
                )
                
                // HUD с азимутом
                nc.drawString("АЗИМУТ: ${snappedAz.toInt()}°", obsPx.x + 20f, obsPx.y - 30f, hudFont, hudPaint)
            }
            
            // Циркуль: рисуем в реальном времени от наблюдателя
            if (currentTool == Tool.COMPASS && isDrawing) {
                val radiusPx = (drawEnd - obsPx).getDistance()
                val radiusM = radiusPx / cell * CELL_M
                currentRadius = radiusM
                // Магнит к расстояниям
                val snappedRadius = (radiusM / 50f).roundToInt() * 50f
                
                drawCircle(
                    color = Color(0xFF2E7D32),
                    radius = (snappedRadius / CELL_M) * cell,
                    center = obsPx,
                    style = Stroke(width = 3f)
                )
                
                // HUD с радиусом
                nc.drawString("РАДИУС: ${snappedRadius.toInt()} м", obsPx.x + 20f, obsPx.y - 30f, hudFont, hudPaint)
            }

            // Сохранённая линия
            drawnLine?.let { (start, end) ->
                drawLine(
                    color = Color(0xFF2E7D32),
                    start = start,
                    end = end,
                    strokeWidth = 3f
                )
            }

            // Сохранённая окружность
            drawnCircle?.let { radius ->
                drawCircle(
                    color = Color(0xFF2E7D32),
                    radius = radius * cell,
                    center = obsPx,
                    style = Stroke(width = 3f)
                )
            }

            drawLine(
                color = Color(0xFFC2185B),
                start = px(gun),
                end = px(marker),
                strokeWidth = 3f
            )

            val m = px(marker)
            val mc = if (solved) Color(0xFF2E7D32) else Color(0xFFC62828)
            drawCircle(mc, 20f, m, style = Stroke(3f))
            drawLine(mc, Offset(m.x - 30f, m.y), Offset(m.x + 30f, m.y), 2f)
            drawLine(mc, Offset(m.x, m.y - 30f), Offset(m.x, m.y + 30f), 2f)
        }

        Text(
            text = "📍 ${gridRef(marker)}   АЗИМУТ ${"%.1f".format(azimuth)}°   " +
                    "ДАЛЬНОСТЬ ${distance.toInt()} м",
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
            color = Color.Black,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.75f))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
        Text(
            text = if (solved) "✔ ЦЕЛЬ ОПРЕДЕЛЕНА — данные готовы к стрельбе"
                   else "отклонение от истины: ${error.toInt()} м (нужно < 25 м)",
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            color = if (solved) Color(0xFF2E7D32) else Color(0xFF7A6A4A),
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    if (showHelp) {
        HelpDialog(level = mission.level, onClose = { showHelp = false })
    }
}

@Composable
private fun ToolButton(text: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color(0xFF2E7D32) else Color(0xFFBDBBA0),
            contentColor = if (selected) Color.White else Color.Black
        ),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(text, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun HelpDialog(level: Int, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                "Уровень $level — Как играть",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
            ) {
                if (level == 1) {
                    HelpBlock("🎯 УРОВЕНЬ 1: НОВОБРАНЕЦ",
                        "Один наблюдатель, точные данные.\n\n" +
                        "1️⃣ Найди наблюдателя (зелёный кружок).\n" +
                        "2️⃣ Выбери «📏 Линейка» и потяни от наблюдателя в направлении азимута. " +
                        "Линия автоматически начнётся от наблюдателя, а угол будет показан на экране. " +
                        "Магнит притягивает к углам каждые 5°.\n" +
                        "3️⃣ Выбери «🔵 Циркуль» и потяни от наблюдателя на нужное расстояние. " +
                        "Радиус показывается в метрах. Магнит притягивает к расстояниям каждые 50 м.\n" +
                        "4️⃣ Выбери «🎯 Метка» и поставь её в пересечении.\n" +
                        "5️⃣ Измерь азимут и дальность от своей позиции (синий кружок).")
                } else if (level == 2) {
                    HelpBlock("🎯 УРОВЕНЬ 2: РЯДОВОЙ",
                        "Один наблюдатель, но данные с погрешностью.\n\n" +
                        "Азимут указан с ошибкой ±10°, дальность ±50 м.\n\n" +
                        "На карте показаны пунктирные линии — это границы неопределённости:\n" +
                        "• Два луча — сектор азимута\n" +
                        "• Две окружности — кольцо дальности\n\n" +
                        "Цель находится где-то в пересечении этих областей.\n" +
                        "Поставь метку в центр этой области.")
                }
                
                Spacer(Modifier.height(8.dp))
                
                HelpBlock("💡 ПОДСКАЗКА",
                    "Включи «магнит 10 м» — метка будет прилипать к делениям сетки.\n\n" +
                    "Метка станет ЗЕЛЁНОЙ, когда ты попадёшь в цель с точностью до 25 м.")
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text("Понятно", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun HelpBlock(title: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color(0xFF2E7D32)
        )
        Text(
            text = body,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = Color(0xFF2A2A20)
        )
    }
}
