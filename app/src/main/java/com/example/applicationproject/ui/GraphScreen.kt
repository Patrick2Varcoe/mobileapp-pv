package com.example.applicationproject.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.applicationproject.PriceHistoryPoint
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun GraphScreen(
    navController: NavController,
    watchListViewModel: WatchListViewModel = viewModel(),
    graphViewModel: GraphViewModel = viewModel()
) {
    var selectedItem by remember { mutableStateOf<ReceiptItem?>(null) }
    val watchList = watchListViewModel.watchListItems

    LaunchedEffect(selectedItem) {
        selectedItem?.let {
            graphViewModel.fetchHistory(it.code)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF130e36))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { navController.popBackStack() }) {
                Text("< Back", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Price History",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Select product:",
            color = Color.LightGray,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (watchList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Watchlist is empty", color = Color.Gray)
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(watchList) { item ->
                    val isSelected = selectedItem?.code == item.code
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 140.dp)
                            .clickable { selectedItem = item },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) Color(0xFF1E88E5) else Color.White.copy(alpha = 0.1f),
                        contentColor = Color.White
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = item.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                            Text(text = "£${item.price}", style = MaterialTheme.typography.labelSmall, color = if (isSelected) Color.White else Color.Green)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                selectedItem == null -> {
                    Text("Select an item to view graph", color = Color.Gray)
                }
                graphViewModel.isLoading -> {
                    CircularProgressIndicator(color = Color.Cyan)
                }
                graphViewModel.errorMessage != null -> {
                    Text(text = graphViewModel.errorMessage!!, color = Color.Red, textAlign = TextAlign.Center)
                }
                graphViewModel.historyPoints.isEmpty() -> {
                    Text("No historical data found for this product", color = Color.Gray, textAlign = TextAlign.Center)
                }
                else -> {
                    PriceGraph(points = graphViewModel.historyPoints, modifier = Modifier.fillMaxSize())
                }
            }
        }
        
        if (selectedItem != null && graphViewModel.historyPoints.isNotEmpty()) {
            Text(
                text = "Pinch to zoom, Drag to scroll",
                color = Color.Gray.copy(alpha = 0.7f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun PriceGraph(points: List<PriceHistoryPoint>, modifier: Modifier = Modifier) {
    if (points.isEmpty()) return

    val minPrice = points.minOf { it.price }.toFloat()
    val maxPrice = points.maxOf { it.price }.toFloat()
    
    val yBuffer = if (maxPrice == minPrice) 1f else (maxPrice - minPrice) * 0.2f
    val yMin = minPrice - yBuffer
    val yMax = maxPrice + yBuffer
    val priceRange = (yMax - yMin).coerceAtLeast(0.01f)
    
    val minTime = points.minOf { it.timestamp }
    val maxTime = points.maxOf { it.timestamp }
    val timeRange = (maxTime - minTime).coerceAtLeast(1L)

    val dateFormat = SimpleDateFormat("dd/MM", Locale.UK)
    val textMeasurer = rememberTextMeasurer()

    // Transformation state
    var zoomScale by remember { mutableStateOf(1f) }
    var scrollOffset by remember { mutableStateOf(0f) }

    Row(modifier = modifier) {
        // Y-axis (Prices)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(end = 8.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "£${String.format(Locale.UK, "%.2f", yMax)}", color = Color.Gray, fontSize = 10.sp)
            Text(text = "£${String.format(Locale.UK, "%.2f", (yMax + yMin) / 2)}", color = Color.Gray, fontSize = 10.sp)
            Text(text = "£${String.format(Locale.UK, "%.2f", yMin)}", color = Color.Gray, fontSize = 10.sp)
        }

        Column(modifier = Modifier.weight(1f)) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 16.dp)
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            zoomScale = (zoomScale * zoom).coerceIn(1f, 10f)
                            
                            // Adjust scroll offset based on pan and zoom
                            val maxScroll = (size.width * zoomScale) - size.width
                            scrollOffset = (scrollOffset - pan.x).coerceIn(0f, maxScroll.coerceAtLeast(0f))
                        }
                    }
            ) {
                val width = size.width
                val height = size.height

                fun getCoordinates(point: PriceHistoryPoint): Offset {
                    val baseX = if (timeRange == 0L) width / 2f else ((point.timestamp - minTime).toFloat() / timeRange) * width
                    val x = (baseX * zoomScale) - scrollOffset
                    val y = height - ((point.price.toFloat() - yMin) / priceRange) * height
                    return Offset(x, y)
                }

                if (points.size > 1) {
                    val path = Path()
                    var firstPointInView = true
                    points.forEachIndexed { index, point ->
                        val coords = getCoordinates(point)
                        if (index == 0) {
                            path.moveTo(coords.x, coords.y)
                        } else {
                            path.lineTo(coords.x, coords.y)
                        }
                    }
                    drawPath(path = path, color = Color.Cyan, style = Stroke(width = 2.dp.toPx()))
                }

                points.forEach { point ->
                    val center = getCoordinates(point)
                    
                    // Only draw if within horizontal bounds (optional optimization)
                    if (center.x in -50f..(width + 50f)) {
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = center)
                        
                        val label = "£${String.format(Locale.UK, "%.2f", point.price)}"
                        val textLayoutResult = textMeasurer.measure(
                            text = AnnotatedString(label),
                            style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        drawText(
                            textLayoutResult = textLayoutResult,
                            topLeft = Offset(center.x - textLayoutResult.size.width / 2, center.y - textLayoutResult.size.height - 4.dp.toPx())
                        )
                    }
                }
            }
            
            // X-axis (Dates) - Fixed labels for now, or dynamic based on scroll?
            // Let's draw dynamic date labels based on what's visible
            Box(modifier = Modifier.fillMaxWidth().height(20.dp).padding(horizontal = 8.dp)) {
                Text(
                    text = dateFormat.format(Date(minTime)), 
                    color = Color.Gray, 
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Text(
                    text = dateFormat.format(Date(maxTime)), 
                    color = Color.Gray, 
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}
