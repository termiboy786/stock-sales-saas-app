package com.example.smbenterprises.ui.salesperson

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.LedgerEntry
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.data.models.PerformanceData
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.*

data class LedgerSummary(val totalDebit: Double = 0.0, val totalCredit: Double = 0.0)

class SpProfileViewModel : ViewModel() {

    private val ordersRef = FirebaseHelper.ordersRef
    private val ledgerRef = FirebaseHelper.db.collection("ledger")

    private val _performance = MutableLiveData<PerformanceData>()
    val performance: LiveData<PerformanceData> = _performance

    private val _ledgerSummary = MutableLiveData<LedgerSummary>()
    val ledgerSummary: LiveData<LedgerSummary> = _ledgerSummary

    private val _ledgerEntries = MutableLiveData<List<LedgerEntry>>()
    val ledgerEntries: LiveData<List<LedgerEntry>> = _ledgerEntries

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    // Run performance + ledger in parallel for faster load
    fun loadAll(salespersonId: String, filter: String, customStart: Timestamp? = null, customEnd: Timestamp? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val perfDeferred = async { fetchPerformance(salespersonId, filter, customStart, customEnd) }
                val ledgerDeferred = async { fetchLedger(salespersonId) }

                val perf = perfDeferred.await()
                val (entries, summary) = ledgerDeferred.await()

                _performance.value = perf
                _ledgerEntries.value = entries
                _ledgerSummary.value = summary
            } catch (e: Exception) {
                _performance.value = PerformanceData()
                _ledgerEntries.value = emptyList()
                _ledgerSummary.value = LedgerSummary()
            }
            _isLoading.value = false
        }
    }

    fun loadPerformance(salespersonId: String, filter: String, customStart: Timestamp? = null, customEnd: Timestamp? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _performance.value = fetchPerformance(salespersonId, filter, customStart, customEnd)
            } catch (e: Exception) {
                _performance.value = PerformanceData()
            }
            _isLoading.value = false
        }
    }

    private suspend fun fetchPerformance(
        salespersonId: String, filter: String,
        customStart: Timestamp? = null, customEnd: Timestamp? = null
    ): PerformanceData {
        val start = when (filter) {
            "week" -> weekStart()
            "month" -> monthStart()
            "custom" -> customStart ?: weekStart()
            else -> weekStart()
        }
        var query = ordersRef
            .whereEqualTo("salespersonId", salespersonId)
            .whereEqualTo("status", "delivered")
            .whereGreaterThanOrEqualTo("createdAt", start)
        if (filter == "custom" && customEnd != null) {
            query = ordersRef
                .whereEqualTo("salespersonId", salespersonId)
                .whereEqualTo("status", "delivered")
                .whereGreaterThanOrEqualTo("createdAt", start)
                .whereLessThanOrEqualTo("createdAt", customEnd)
        }
        val docs = query.get().await()
        val orders = docs.documents.mapNotNull { it.toObject(Order::class.java)?.copy(id = it.id) }
        return PerformanceData(
            totalOrders = orders.size,
            totalRevenue = orders.sumOf { it.totalAmount },
            totalUnitsSold = orders.sumOf { o -> o.items.sumOf { it.boxes } }
        )
    }

    private suspend fun fetchLedger(salespersonId: String): Pair<List<LedgerEntry>, LedgerSummary> {
        val docs = ledgerRef
            .whereEqualTo("salespersonId", salespersonId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get().await()
        val entries = docs.documents.mapNotNull { it.toObject(LedgerEntry::class.java)?.copy(id = it.id) }
        val debit = entries.filter { it.type == "debit" }.sumOf { it.amount }
        val credit = entries.filter { it.type == "credit" }.sumOf { it.amount }
        return Pair(entries, LedgerSummary(debit, credit))
    }

    private fun weekStart(): Timestamp {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
        return Timestamp(cal.time)
    }

    private fun monthStart(): Timestamp {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
        return Timestamp(cal.time)
    }
}
