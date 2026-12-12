package br.treino.app.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp

/** Um ponto do gráfico: valor, rótulo do ponto (só o valor) e a data no eixo dos dias. */
data class ChartPoint(val value: Double, val label: String, val date: String)

/** Gráfico de linha simples; rola na horizontal quando há muitos pontos e começa no mais recente. */
@Composable
fun LineChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val line = MaterialTheme.colorScheme.primary
    val text = MaterialTheme.colorScheme.onSurface
    val sub = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val scroll = rememberScrollState()
    LaunchedEffect(points.size, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }

    val topStyle = TextStyle(color = text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    val dateStyle = TextStyle(color = sub, fontSize = 12.sp)
    val perPoint = 72.dp

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = max(maxWidth, perPoint * points.size)
        Box(Modifier.horizontalScroll(scroll)) {
            Canvas(Modifier.width(width).height(240.dp)) {
                if (points.isEmpty()) return@Canvas
                val slot = perPoint.toPx()
                val top = 28.dp.toPx()
                val bottom = size.height - 28.dp.toPx()
                val minV = points.minOf { it.value }
                val maxV = points.maxOf { it.value }
                val pad = if (maxV == minV) maxOf(1.0, maxV * 0.1) else (maxV - minV) * 0.15
                val lo = minV - pad
                val hi = maxV + pad
                fun y(v: Double) = (bottom - (v - lo) / (hi - lo) * (bottom - top)).toFloat()
                val step = if (points.size > 1) (size.width - slot) / (points.size - 1) else 0f
                fun x(i: Int) = if (points.size > 1) slot / 2 + i * step else size.width / 2

                for (k in 0..2) {
                    val gy = top + (bottom - top) * k / 2
                    drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                }
                val path = Path()
                points.forEachIndexed { i, p ->
                    if (i == 0) path.moveTo(x(i), y(p.value)) else path.lineTo(x(i), y(p.value))
                }
                drawPath(path, line, style = Stroke(width = 3.dp.toPx()))
                points.forEachIndexed { i, p ->
                    val cx = x(i)
                    val cy = y(p.value)
                    drawCircle(line, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    val t = measurer.measure(p.label, topStyle)
                    drawText(t, topLeft = Offset(cx - t.size.width / 2f, cy - t.size.height - 6.dp.toPx()))
                    val d = measurer.measure(p.date, dateStyle)
                    drawText(d, topLeft = Offset(cx - d.size.width / 2f, bottom + 6.dp.toPx()))
                }
            }
        }
    }
}
