package com.example.ui.customer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MarketCategory
import com.example.model.ServiceItem
import com.example.ui.components.RatingBadge
import com.example.ui.theme.*
import com.example.viewmodel.MadhiraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesMarketplaceScreen(
    viewModel: MadhiraViewModel,
    initialCategory: MarketCategory,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedServiceForBooking by remember { mutableStateOf<ServiceItem?>(null) }
    var bookingNotes by remember { mutableStateOf("") }

    val items = remember(selectedCategory) {
        when (selectedCategory) {
            MarketCategory.SERVICES, MarketCategory.DELIVERY -> viewModel.repository.defaultServices
            MarketCategory.WORKERS -> viewModel.repository.defaultWorkers
            MarketCategory.MACHINERY -> viewModel.repository.defaultMachinery
            else -> viewModel.repository.defaultServices
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Madhira Services & Machinery",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Category Tabs
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val serviceCats = listOf(
                    MarketCategory.SERVICES,
                    MarketCategory.WORKERS,
                    MarketCategory.MACHINERY,
                    MarketCategory.DELIVERY
                )
                items(serviceCats) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayName) },
                        leadingIcon = {
                            Icon(
                                imageVector = when (cat) {
                                    MarketCategory.SERVICES -> Icons.Default.Build
                                    MarketCategory.WORKERS -> Icons.Default.Engineering
                                    MarketCategory.MACHINERY -> Icons.Default.Agriculture
                                    else -> Icons.Default.LocalShipping
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MadhiraOrangeLight,
                            selectedLabelColor = MadhiraOrangeDark
                        )
                    )
                }
            }

            // Description Header
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                color = Slate100,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = when (selectedCategory) {
                        MarketCategory.SERVICES -> "⚡ Verified local electricians, plumbers & emergency runners in Madhira"
                        MarketCategory.WORKERS -> "👷 Skilled masons, carpenters & agricultural labor teams available for hire"
                        MarketCategory.MACHINERY -> "🚜 Rent tractors with rotavators, combine harvesters & JCBs with diesel & operator"
                        else -> "📦 Instant 20-min parcel, medicine & document pickup/drop across Madhira"
                    },
                    modifier = Modifier.padding(10.dp),
                    fontSize = 12.sp,
                    color = Slate700
                )
            }

            // Service Cards List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_item_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                RatingBadge(rating = item.rating, reviewCount = item.reviewCount)
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "👤 ${item.providerName} • ${item.experienceYears} yrs experience",
                                fontSize = 12.sp,
                                color = Slate700,
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.description,
                                fontSize = 12.sp,
                                color = Slate600
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Skills / Specialities tags
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(item.skills) { skill ->
                                    Surface(
                                        color = MadhiraTealLight,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = skill,
                                            fontSize = 10.sp,
                                            color = Color(0xFF115E59),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Slate200)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = item.baseRate,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MadhiraOrangeDark
                                    )
                                    Text(
                                        text = "📍 ${item.location}",
                                        fontSize = 11.sp,
                                        color = Slate600
                                    )
                                }

                                Row {
                                    OutlinedButton(
                                        onClick = { viewModel.showToast("Calling ${item.providerName} (${item.phone})...") },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Call", fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { selectedServiceForBooking = item },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("Book Now", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Booking Confirmation Dialog
    if (selectedServiceForBooking != null) {
        val item = selectedServiceForBooking!!
        AlertDialog(
            onDismissRequest = { selectedServiceForBooking = null },
            title = { Text("Book ${item.title}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Provider: ${item.providerName}")
                    Text("Rate: ${item.baseRate}", fontWeight = FontWeight.Bold, color = MadhiraOrangeDark)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bookingNotes,
                        onValueChange = { bookingNotes = it },
                        label = { Text("Special requirements / address notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.showToast("🎉 Booking confirmed for ${item.title}! Provider will contact you.")
                        selectedServiceForBooking = null
                        bookingNotes = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary)
                ) {
                    Text("Confirm Booking")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedServiceForBooking = null }) { Text("Cancel") }
            }
        )
    }
}
