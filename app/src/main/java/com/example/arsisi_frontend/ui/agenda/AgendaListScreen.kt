// file: ui/agenda/AgendaListScreen.kt
package com.example.arsisi_frontend.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.arsisi_frontend.data.repository.Agenda
import com.example.arsisi_frontend.navigation.Screen
// PENTING: Import warna dari file theme kita
import com.example.arsisi_frontend.ui.theme.*

import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaListScreen(
    navController: NavController,
    viewModel: AgendaViewModel
) {
    val agendas by viewModel.agendas.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    // Hitung Statistik
    val totalAgenda = agendas.size
    val priorityHighCount = agendas.count { it.priority == "Tinggi" }
    val productivityPercent = if (totalAgenda > 0) {
        (priorityHighCount.toFloat() / totalAgenda.toFloat() * 100).toInt()
    } else { 0 }

    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Daftar", "Kalender", "Statistik")

    // State Filter
    val showFilterSheet by viewModel.showFilterSheet.collectAsState()
    val selectedKategori by viewModel.selectedKategori.collectAsState()
    val selectedUrutkan by viewModel.selectedUrutkan.collectAsState()

    if (showFilterSheet) {
        FilterSortBottomSheet(
            viewModel = viewModel,
            selectedKategori = selectedKategori,
            kategoriOptions = viewModel.kategoriOptions,
            selectedUrutkan = selectedUrutkan,
            urutkanOptions = viewModel.urutkanOptions,
            onDismiss = { viewModel.onDismissFilterSheet() }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AgendaForm.route) },
                containerColor = ArsiOrangeLight,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah")
            }
        },
        containerColor = ArsiBeige
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            HeaderSection(totalAgenda, productivityPercent)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = { viewModel.onSearchQueryChanged(it) },
                    onFilterClicked = { viewModel.onFilterIconClicked() }
                )

                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = ArsiBeige,
                    contentColor = ArsiBrown,
                    divider = {},
                    indicator = { }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    title,
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            selectedContentColor = Color.White,
                            unselectedContentColor = ArsiTextSecondary, // Pakai warna pekat
                            modifier = if (selectedTabIndex == index) {
                                Modifier
                                    .padding(4.dp)
                                    .background(ArsiOrangeLight, shape = RoundedCornerShape(50))
                                    .clip(RoundedCornerShape(50))
                            } else { Modifier.padding(4.dp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (selectedTabIndex) {
                    0 -> AgendaDaftarTab(agendas)
                    1 -> AgendaKalenderTab()
                    2 -> AgendaStatistikTab()
                }
            }
        }
    }
}

@Composable
fun HeaderSection(agendaAktif: Int, produktivitas: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ArsiOrange, shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Agenda & Reminder", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
        Text("Kelola jadwal & deadline anda", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            SummaryCard("$agendaAktif", "Agenda Aktif", Modifier.weight(1f))
            Spacer(modifier = Modifier.width(16.dp))
            SummaryCard("$produktivitas%", "Prioritas Tinggi", Modifier.weight(1f))
        }
    }
}

@Composable
fun SummaryCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArsiOrangeCard),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, onFilterClicked: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Cari agenda....", color = ArsiTextSecondary) }, // Warna placeholder PEKAT
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari", tint = ArsiTextSecondary) },
            modifier = Modifier.weight(1f).height(50.dp),
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                unfocusedIndicatorColor = Color.Transparent, focusedIndicatorColor = ArsiOrange,
                focusedTextColor = ArsiBlack, unfocusedTextColor = ArsiBlack, cursorColor = ArsiBlack
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onFilterClicked,
            modifier = Modifier.size(50.dp).background(Color.White, RoundedCornerShape(12.dp)).border(1.dp, ArsiGray, RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = ArsiTextSecondary) // Ikon pekat
        }
    }
}

@Composable
fun AgendaDaftarTab(agendas: List<Agenda>) {
    LazyColumn(contentPadding = PaddingValues(bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(agendas) { agenda -> AgendaItemCard(agenda) }
    }
}

@Composable
fun AgendaItemCard(agenda: Agenda) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                // Badge Prioritas
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when(agenda.priority) {
                        "Tinggi" -> ArsiRed.copy(alpha = 0.1f)
                        "Sedang" -> ArsiOrange.copy(alpha = 0.1f)
                        else -> ArsiBlue.copy(alpha = 0.1f)
                    }
                ) {
                    Text(
                        "Prioritas ${agenda.priority}",
                        color = when(agenda.priority) {
                            "Tinggi" -> ArsiRed
                            "Sedang" -> ArsiOrange
                            else -> ArsiBlue
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Judul Agenda (Warna Hitam Pekat)
                Text(agenda.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = ArsiBlack)

                Spacer(modifier = Modifier.height(6.dp))

                // Tanggal & Jam (Warna Abu Pekat - ArsiTextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = ArsiTextSecondary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${agenda.date} • ${agenda.time}", style = MaterialTheme.typography.bodySmall, color = ArsiTextSecondary)
                }
            }
            // Tombol Aksi
            Row {
                IconButton(onClick = { /* Edit */ }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, null, tint = ArsiBlue, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = { /* Delete */ }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, null, tint = ArsiRed, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// Placeholder Tabs
@Composable
fun AgendaKalenderTab() { Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) { Text("Fitur Kalender Segera Hadir", color = ArsiTextSecondary) } }
@Composable
fun AgendaStatistikTab() { Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) { Text("Fitur Statistik Segera Hadir", color = ArsiTextSecondary) } }

// --- FILTER & SORT BOTTOM SHEET ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSortBottomSheet(
    viewModel: AgendaViewModel,
    selectedKategori: String,
    kategoriOptions: List<String>,
    selectedUrutkan: String,
    urutkanOptions: List<String>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filter & Sort", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ArsiBlack)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = ArsiBlack)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            FilterDropdown("Kategori", selectedKategori, kategoriOptions) { viewModel.onKategoriSelected(it) }
            Spacer(modifier = Modifier.height(16.dp))
            FilterDropdown("Urutkan", selectedUrutkan, urutkanOptions) { viewModel.onUrutkanSelected(it) }
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { viewModel.onTerapkanFilterClicked() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArsiOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Terapkan Filter", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDropdown(label: String, selectedOption: String, options: List<String>, onOptionSelected: (String) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ArsiBlack, modifier = Modifier.padding(bottom = 8.dp))
        ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = !isExpanded }) {
            OutlinedTextField(
                value = selectedOption, onValueChange = {}, readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                colors = TextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                    unfocusedIndicatorColor = ArsiGray, focusedIndicatorColor = ArsiOrange, // ArsiGray tetap untuk border
                    focusedTextColor = ArsiBlack, unfocusedTextColor = ArsiBlack // Teks pilihan hitam pekat
                )
            )
            ExposedDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }, modifier = Modifier.background(Color.White)) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option, color = ArsiBlack) }, onClick = { onOptionSelected(option); isExpanded = false })
                }
            }
        }
    }
}