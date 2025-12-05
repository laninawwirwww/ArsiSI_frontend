// file: ui/agenda/AgendaViewModel.kt
package com.example.arsisi_frontend.ui.agenda

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.arsisi_frontend.data.repository.Agenda
import com.example.arsisi_frontend.data.repository.AgendaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AgendaFormUiState(
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val category: String = "",
    val priority: String = "",
    val attachedFileUri: Uri? = null
)

class AgendaViewModel(private val repository: AgendaRepository) : ViewModel() {

    private var _masterAgendaList = listOf<Agenda>()

    private val _agendas = MutableStateFlow<List<Agenda>>(emptyList())
    val agendas: StateFlow<List<Agenda>> = _agendas.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showFilterSheet = MutableStateFlow(false)
    val showFilterSheet: StateFlow<Boolean> = _showFilterSheet.asStateFlow()

    // Opsi Filter & Sort
    val kategoriOptions = listOf("Semua Kategori", "Tugas", "Presentasi", "Meeting", "Ujian")
    val urutkanOptions = listOf("Paling dekat", "Paling Jauh", "Prioritas Tinggi", "Prioritas Rendah")

    private val _selectedKategori = MutableStateFlow(kategoriOptions[0])
    val selectedKategori: StateFlow<String> = _selectedKategori.asStateFlow()

    private val _selectedUrutkan = MutableStateFlow(urutkanOptions[0])
    val selectedUrutkan: StateFlow<String> = _selectedUrutkan.asStateFlow()

    // Form & Dialog States
    private val _formUiState = MutableStateFlow(AgendaFormUiState())
    val formUiState: StateFlow<AgendaFormUiState> = _formUiState.asStateFlow()

    private val _showConfirmDialog = MutableStateFlow(false)
    val showConfirmDialog: StateFlow<Boolean> = _showConfirmDialog.asStateFlow()

    private val _showSuccessDialog = MutableStateFlow(false)
    val showSuccessDialog: StateFlow<Boolean> = _showSuccessDialog.asStateFlow()

    val formKategoriOptions = listOf("Tugas", "Presentasi", "Meeting", "Ujian")
    val formPrioritasOptions = listOf("Tinggi", "Sedang", "Rendah")
    val reminderOptions = listOf("5 menit sebelum", "30 menit sebelum", "1 hari sebelum")
    private val _selectedReminder = MutableStateFlow<String?>(null)
    val selectedReminder: StateFlow<String?> = _selectedReminder.asStateFlow()

    init {
        loadAgendas()
    }

    private fun loadAgendas() {
        viewModelScope.launch {
            repository.getAgendas().collect { agendaList ->
                _masterAgendaList = agendaList
                applyFiltersAndSort() // Terapkan logika saat data dimuat
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        applyFiltersAndSort()
    }

    // --- PERBAIKAN LOGIKA UTAMA DI SINI ---
    private fun applyFiltersAndSort() {
        var filteredList = _masterAgendaList

        // 1. Logika Pencarian (Search)
        val query = _searchQuery.value.trim()
        if (query.isNotEmpty()) {
            filteredList = filteredList.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true)
            }
        }

        // 2. Logika Filter Kategori
        val kategori = _selectedKategori.value
        if (kategori != "Semua Kategori") {
            // Menggunakan equals ignoreCase dan trim agar "Tugas " tetap dianggap "Tugas"
            filteredList = filteredList.filter {
                it.category.trim().equals(kategori, ignoreCase = true)
            }
        }

        // 3. Logika Urutkan (Sorting)
        val priorityOrder = mapOf("Tinggi" to 1, "Sedang" to 2, "Rendah" to 3)

        filteredList = when (_selectedUrutkan.value) {
            "Prioritas Tinggi" -> {
                // Urutkan berdasarkan skor prioritas (1, 2, 3)
                filteredList.sortedBy { priorityOrder[it.priority.trim()] ?: 4 }
            }
            "Prioritas Rendah" -> {
                // Balik urutannya (3, 2, 1)
                filteredList.sortedByDescending { priorityOrder[it.priority.trim()] ?: 4 }
            }
            "Paling dekat" -> {
                // PERBAIKAN: Urutkan berdasarkan "Skor Tanggal" bukan Teks
                filteredList.sortedBy { getDateScore(it.date) }
            }
            "Paling Jauh" -> {
                filteredList.sortedByDescending { getDateScore(it.date) }
            }
            else -> filteredList
        }

        _agendas.value = filteredList
    }

    // --- FUNGSI BANTUAN BARU: MENGUBAH TANGGAL JADI ANGKA ---
    // Mengubah "15 Nov" menjadi angka yang bisa diurutkan
    private fun getDateScore(dateStr: String): Long {
        try {
            // Asumsi format data kamu adalah "d MMM" (Contoh: "15 Nov" atau "5 Okt")
            val parts = dateStr.trim().split(" ")
            if (parts.size >= 2) {
                val day = parts[0].toIntOrNull() ?: 31
                val monthStr = parts[1]
                val monthScore = getMonthNumber(monthStr)

                // Rumus Skor: (Bulan * 100) + Hari
                // Contoh: 5 Okt (Bulan 10) -> 1005
                // Contoh: 15 Nov (Bulan 11) -> 1115
                // Hasil: 1005 < 1115 (Okt lebih dulu dari Nov). BENAR!
                return (monthScore * 100L) + day
            }
            return Long.MAX_VALUE // Jika format salah, taruh paling bawah
        } catch (e: Exception) {
            return Long.MAX_VALUE
        }
    }

    // Kamus Bulan (Indonesian & English support)
    private fun getMonthNumber(month: String): Int {
        return when (month.lowercase().take(3)) { // Ambil 3 huruf pertama biar aman
            "jan" -> 1
            "feb" -> 2
            "mar" -> 3
            "apr" -> 4
            "mei", "may" -> 5
            "jun" -> 6
            "jul" -> 7
            "agu", "agt", "aug" -> 8
            "sep" -> 9
            "okt", "oct" -> 10
            "nov" -> 11
            "des", "dec" -> 12
            else -> 13 // Tidak dikenal
        }
    }

    // --- Event Handlers Form ---
    fun onTitleChange(v: String) { _formUiState.update { it.copy(title = v) } }
    fun onDescriptionChange(v: String) { _formUiState.update { it.copy(description = v) } }
    fun onDateChange(v: String) { _formUiState.update { it.copy(date = v) } }
    fun onTimeChange(v: String) { _formUiState.update { it.copy(time = v) } }
    fun onFormKategoriSelected(v: String) { _formUiState.update { it.copy(category = v) } }
    fun onFormPrioritasSelected(v: String) { _formUiState.update { it.copy(priority = v) } }
    fun onReminderSelected(v: String) { _selectedReminder.value = if(_selectedReminder.value == v) null else v }

    fun onSubmitClicked() { _showConfirmDialog.value = true }
    fun onConfirmSubmit() {
        _showConfirmDialog.value = false
        viewModelScope.launch {
            val s = _formUiState.value
            repository.addAgenda(s.title, s.description, s.date, s.time, s.category, s.priority)
            _showSuccessDialog.value = true
            delay(1500)
            _showSuccessDialog.value = false
            _formUiState.value = AgendaFormUiState()
        }
    }
    fun onDismissDialog() {
        _showConfirmDialog.value = false
        _showSuccessDialog.value = false
    }

    // --- Filter Sheet Handlers ---
    fun onFilterIconClicked() { _showFilterSheet.value = true }
    fun onDismissFilterSheet() { _showFilterSheet.value = false }
    fun onKategoriSelected(v: String) { _selectedKategori.value = v }
    fun onUrutkanSelected(v: String) { _selectedUrutkan.value = v }

    fun onTerapkanFilterClicked() {
        onDismissFilterSheet()
        applyFiltersAndSort() // Jalankan logika filter saat tombol ditekan
    }
}

class AgendaViewModelFactory(private val repository: AgendaRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AgendaViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AgendaViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}