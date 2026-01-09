package com.example.applicationproject.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.applicationproject.PriceHistoryPoint
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun GraphScreen(
    navController: NavController,
    viewModel: GraphViewModel = viewModel()
) {
    var searchQuery by remember { mutableStateOf("") }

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

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                viewModel.onSearchQueryChanged(it)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search a product...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color.White.copy(alpha = 0.1f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.1f)
            ),
            singleLine = true
        )

        // Search Results
        if (viewModel.searchResults.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(max = 250.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2456))
            ) {
                LazyColumn {
                    items(viewModel.searchResults) { product ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    viewModel.onProductSelected(product)
                                    searchQuery = "" 
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(product.name, color = Color.White, fontWeight = FontWeight.Bold)
                                Row {
                                    Text(text = "Code: ${product.code}", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                    product.provider?.let {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "at $it", color = Color.Cyan, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    }
                }
            }
        }

        // Watchlist Quick Select
        if (viewModel.selectedProduct == null && searchQuery.isEmpty() && viewModel.watchListItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Your Watchlist",
                style = MaterialTheme.typography.titleMedium,
                color = Color.Cyan,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(viewModel.watchListItems) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { viewModel.onProductSelected(item) },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFE91E63), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(item.name, color = Color.White, fontWeight = FontWeight.Bold)
                                Row {
                                    Text(text = "Code: ${item.code}", color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                                    item.provider?.let {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "at $it", color = Color.Cyan, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        viewModel.selectedProduct?.let { product ->
            Spacer(modifier = Modifier.height(24.dp))
            Column {
                Text(
                    text = "History: ${product.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.Cyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Code: ${product.code} at ${product.provider ?: "Unknown"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (viewModel.priceHistory.isNotEmpty()) {
                PriceChart(priceHistory = viewModel.priceHistory)
            } else {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("No price history available.", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun PriceChart(priceHistory: List<PriceHistoryPoint>) {
    val sortedHistory = priceHistory.sortedBy { it.timestamp }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Price over Time", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(16.dp))
            
            Box(modifier = Modifier.fillMaxSize()) {
                PriceLineGraph(
                    data = sortedHistory,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun PriceLineGraph(data: List<PriceHistoryPoint>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return

    val minPrice = data.minOf { it.price }.toFloat() * 0.9f
    val maxPrice = data.maxOf { it.price }.toFloat() * 1.1f
    val minTime = data.minOf { it.timestamp }
    val maxTime = data.maxOf { it.timestamp }
    val timeRange = (maxTime - minTime).coerceAtLeast(1L).toFloat()
    val priceRange = (maxPrice - minPrice).coerceAtLeast(0.1f)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val spacing = 40.dp.toPx()
        
        val graphWidth = width - spacing
        val graphHeight = height - spacing

        // Draw Helper Lines (Y-Axis markers)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textAlign = android.graphics.Paint.Align.RIGHT
            textSize = 10.sp.toPx()
        }

        // Draw horizontal grid lines and prices
        for (i in 0..4) {
            val y = graphHeight - (graphHeight / 4 * i)
            val priceLabel = minPrice + (priceRange / 4 * i)
            drawLine(
                color = Color.White.copy(alpha = 0.1f),
                start = Offset(spacing, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.UK, "£%.2f", priceLabel),
                spacing - 10f,
                y + 10f,
                paint
            )
        }

        // Generate Path
        val path = Path()
        data.forEachIndexed { index, point ->
            val x = spacing + ((point.timestamp - minTime).toFloat() / timeRange * graphWidth)
            val y = graphHeight - ((point.price.toFloat() - minPrice) / priceRange * graphHeight)
            
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
            
            // Draw points
            drawCircle(
                color = Color.Cyan,
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )
        }

        // Draw the line
        drawPath(
            path = path,
            color = Color.Green,
            style = Stroke(width = 3.dp.toPx())
        )
        
        // Draw X-Axis labels (Dates)
        val dateFormat = SimpleDateFormat("dd/MM", Locale.UK)
        if (data.size >= 2) {
            // Label first point
            drawContext.canvas.nativeCanvas.drawText(
                dateFormat.format(java.util.Date(data.first().timestamp)),
                spacing,
                height,
                paint.apply { textAlign = android.graphics.Paint.Align.LEFT }
            )
            // Label last point
            drawContext.canvas.nativeCanvas.drawText(
                dateFormat.format(java.util.Date(data.last().timestamp)),
                width,
                height,
                paint.apply { textAlign = android.graphics.Paint.Align.RIGHT }
            )
        }
    }
}
