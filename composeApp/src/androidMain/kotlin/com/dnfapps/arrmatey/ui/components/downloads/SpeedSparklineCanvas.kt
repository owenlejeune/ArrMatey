package com.dnfapps.arrmatey.ui.components.downloads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill

@Composable
fun SpeedSparklineCanvas(
    speedHistory: List<Pair<Long, Long>>,
    modifier: Modifier = Modifier,
) {
    if (speedHistory.size < 2) return

    val modelProducer = remember { CartesianChartModelProducer() }
    val dlColor = MaterialTheme.colorScheme.primary
    val ulColor = MaterialTheme.colorScheme.tertiary

    LaunchedEffect(speedHistory) {
        val dlValues = speedHistory.map { it.first.toDouble() }
        val ulValues = speedHistory.map { it.second.toDouble() }

        modelProducer.runTransaction {
            lineModel {
                series(dlValues)
                series(ulValues)
            }
        }
    }

    val dlLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(dlColor)),
    )
    val ulLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(ulColor)),
    )

    val lineProvider = remember(dlLine, ulLine) {
        LineCartesianLayer.LineProvider.series(dlLine, ulLine)
    }

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(lineProvider = lineProvider),
        ),
        modelProducer = modelProducer,
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
    )
}
