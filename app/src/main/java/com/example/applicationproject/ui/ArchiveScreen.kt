package com.example.applicationproject.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.applicationproject.ArchivedReceipt
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    navController: NavController,
    viewModel: ArchiveViewModel = viewModel()
) {
    val context = LocalContext.current
    val archivedReceipts by viewModel.archive.collectAsState()
    val selectedReceipts = viewModel.selectedReceipts.value
    val isSelectionMode = viewModel.isSelectionModeActive.value
    val providers by viewModel.providers.collectAsState()
    val selectedProvider by viewModel.selectedProvider.collectAsState()

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = {
            it?.let { uri ->
                val receiptsToExport = archivedReceipts.filter { receipt -> selectedReceipts.contains(receipt.id) }
                val csvData = viewModel.generateCsv(receiptsToExport)
                viewModel.saveCsvToFile(uri, context, csvData)
                viewModel.exitSelectionMode()
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isSelectionMode) "Select Receipts" else "Receipt Archive", color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF130e36)),
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(onClick = { viewModel.exitSelectionMode() }) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel Selection", tint = Color.White)
                        }
                    } else {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E88E5))
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        IconButton(
                            onClick = {
                                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                                createDocumentLauncher.launch("receipts_$timestamp.csv")
                            },
                            enabled = selectedReceipts.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Export Selection",
                                tint = if (selectedReceipts.isNotEmpty()) Color(0xFF1E88E5) else Color.Gray
                            )
                        }
                    } else {
                        var showMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showMenu, 
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(Color(0xFF2A2456))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export to CSV", color = Color.White) }, 
                                onClick = {
                                    viewModel.enterSelectionMode()
                                    showMenu = false
                                }
                            )
                        }
                    }
                }
            )
        },
        containerColor = Color(0xFF130e36)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .padding(horizontal = 16.dp)
        ) {
            if (providers.size > 1) {
                ProviderFilter(
                    providers = providers,
                    selectedProvider = selectedProvider ?: "All",
                    onProviderSelected = { provider -> viewModel.setProviderFilter(provider) }
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            if (archivedReceipts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No archived receipts found", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(archivedReceipts, key = { it.id }) { receipt ->
                        ArchivedReceiptCard(receipt = receipt, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun ArchivedReceiptCard(
    receipt: ArchivedReceipt,
    viewModel: ArchiveViewModel
) {
    var expanded by remember { mutableStateOf(false) }
    val isSelected = viewModel.selectedReceipts.value.contains(receipt.id)
    val isSelectionMode = viewModel.isSelectionModeActive.value

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (isSelectionMode) {
                    viewModel.toggleSelection(receipt.id)
                } else {
                    expanded = !expanded
                }
            },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF2A2456) else Color.White.copy(alpha = 0.05f)
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelectionMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = null, // Click is handled by the card
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFF1E88E5),
                                uncheckedColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Column {
                        Text(
                            text = receipt.provider,
                            color = Color.Cyan,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = receipt.timestamp,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "${receipt.items.size} items",
                            color = Color.LightGray,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "£${String.format(Locale.UK, "%.2f", receipt.totalPrice)}",
                        color = Color.Green,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (!isSelectionMode) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand",
                            tint = Color.Gray,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded && !isSelectionMode) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(8.dp))
                    receipt.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (item.quantity > 1) {
                                    Text(
                                        text = "${item.quantity} x £${item.unitPrice}",
                                        color = Color.Cyan.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = "£${item.price}",
                                color = if (item.quantity > 1) Color.White else Color.LightGray,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (item.quantity > 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
