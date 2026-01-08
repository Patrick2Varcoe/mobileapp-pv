package com.example.applicationproject.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.applicationproject.PriceHistoryPoint
import java.util.Locale

@Composable
fun GraphScreen(
    navController: NavController,
    viewModel: GraphViewModel = viewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    val providers by viewModel.providers.collectAsState()
    val selectedProvider by viewModel.selectedProvider.collectAsState()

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
                                    searchQuery = "" // Clear search after selection
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(product.name, color = Color.White)
                        }
                    }
                }
            }
        }

        // Watchlist Quick Select (Visible when no product is selected and search is empty)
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
                            Text(item.name, color = Color.White)
                        }
                    }
                }
            }
        }

        viewModel.selectedProduct?.let { product ->
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History: ${product.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.Cyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { 
                    // Clear selection to go back to watchlist view
                    // viewModel doesn't have a clearSelectedProduct yet, but we can add one or just use a new function
                    // For now, let's assume we can just click search again or we could add a "Clear" button
                }) {
                     // Text("Clear", color = Color.Gray)
                }
            }

            ProviderFilter(
                providers = providers,
                selectedProvider = selectedProvider ?: "All",
                onProviderSelected = { provider: String -> viewModel.setProviderFilter(provider) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (viewModel.priceHistory.isNotEmpty()) {
                PriceChart(priceHistory = viewModel.priceHistory)
            } else {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("No price history for this product at the selected store.", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun PriceChart(priceHistory: List<PriceHistoryPoint>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            priceHistory.forEach { point ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val date = java.util.Date(point.timestamp)
                    val format = java.text.SimpleDateFormat("dd/MM/yyyy", Locale.UK)
                    Text(text = format.format(date), color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    Text(text = "£${String.format(Locale.UK, "%.2f", point.price)}", color = Color.Green, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
            }
        }
    }
}
