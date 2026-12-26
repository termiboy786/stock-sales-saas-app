package com.example.smbenterprises.ui.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.PerformanceData
import com.example.smbenterprises.data.models.SalesInsights
import com.example.smbenterprises.data.models.TodaySnapshot
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

class DashboardViewModel : ViewModel() {

    private val repo = DashboardRepository()

    private val _todaySnapshot = MutableLiveData<TodaySnapshot>()
    val todaySnapshot: LiveData<TodaySnapshot> = _todaySnapshot

    private val _performance = MutableLiveData<PerformanceData>()
    val performance: LiveData<PerformanceData> = _performance

    private val _salesInsights = MutableLiveData<SalesInsights>()
    val salesInsights: LiveData<SalesInsights> = _salesInsights

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _selectedFilter = MutableLiveData<String>("today")
    val selectedFilter: LiveData<String> = _selectedFilter

    init {
        loadAll()
    }

    fun loadAll(filter: String = "today", customStart: Timestamp? = null, customEnd: Timestamp? = null) {
        _selectedFilter.value = filter
        viewModelScope.launch {
            _isLoading.value = true
            _todaySnapshot.value = repo.getTodaySnapshot()
            _performance.value = repo.getPerformance(filter, customStart, customEnd)
            _salesInsights.value = repo.getSalesInsights()
            _isLoading.value = false
        }
    }

    fun refresh() = loadAll(_selectedFilter.value ?: "today")
}