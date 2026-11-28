package com.dhyanmandir.library.ui.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhyanmandir.library.data.local.entity.Student
import com.dhyanmandir.library.data.repository.LibraryRepository
import com.dhyanmandir.library.sync.SheetsSyncManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudentsUiState(
    val query: String = "",
    val students: List<Student> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudentsViewModel(private val repository: LibraryRepository, private val sheetsSyncManager: SheetsSyncManager) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<StudentsUiState> = combine(
        query,
        query.flatMapLatest { q ->
            if (q.isBlank()) repository.observeStudents() else repository.searchStudents(q)
        }
    ) { q, list -> StudentsUiState(query = q, students = list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudentsUiState())

    fun setQuery(q: String) { query.value = q }

    private fun triggerSync() {
        viewModelScope.launch {
            try {
                sheetsSyncManager.autoBackupIfConfigured()
            } catch (e: Exception) { }
        }
    }

    /** Persist an edit; payment history is preserved (keyed on student id). */
    fun updateStudent(result: StudentEditResult, onDone: (String) -> Unit) {
        viewModelScope.launch {
            repository.updateStudent(result.student)
            // Also update the latest payment's date/time range if provided
            if (result.fromDate != null || result.toDate != null || result.fromTime != null || result.toTime != null) {
                val studentId = result.student.id
                val latest = repository.latestPaymentForStudent(studentId)
                latest?.let { payment ->
                    val updated = payment.copy(
                        fromDate = result.fromDate ?: payment.fromDate,
                        toDate = result.toDate ?: payment.toDate,
                        fromTime = result.fromTime ?: payment.fromTime,
                        toTime = result.toTime ?: payment.toTime
                    )
                    repository.updatePayment(updated)
                }
            }
            onDone("Student updated")
            triggerSync()
        }
    }

    /** Delete a student permanently. */
    fun deleteStudent(student: Student, onDone: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteStudent(student)
                onDone("Student deleted")
                triggerSync()
            } catch (e: Exception) {
                onDone("Failed to delete student: ${e.message}")
            }
        }
    }
}
