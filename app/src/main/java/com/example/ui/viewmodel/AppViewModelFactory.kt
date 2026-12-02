package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AttendanceRepository

class AppViewModelFactory(
    private val repository: AttendanceRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(CurriculumViewModel::class.java) ->
                CurriculumViewModel(repository) as T
            modelClass.isAssignableFrom(ScannerViewModel::class.java) ->
                ScannerViewModel(repository) as T
            modelClass.isAssignableFrom(StudentsViewModel::class.java) ->
                StudentsViewModel(repository) as T
            modelClass.isAssignableFrom(ReportsViewModel::class.java) ->
                ReportsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
