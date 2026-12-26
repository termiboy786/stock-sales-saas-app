package com.example.smbenterprises.ui.salesperson

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.BusinessLedgerEntry
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SpBusinessLedgerViewModel : ViewModel() {

    private val db = FirebaseHelper.db
    private val spLedgerRef = db.collection("sp_ledger")
    private val ordersRef = FirebaseHelper.ordersRef

    private val _allEntries = MutableLiveData<List<BusinessLedgerEntry>>()

    private val _entries = MutableLiveData<List<BusinessLedgerEntry>>()
    val entries: LiveData<List<BusinessLedgerEntry>> = _entries

    private val _businesses = MutableLiveData<List<String>>()
    val businesses: LiveData<List<String>> = _businesses

    private val _orders = MutableLiveData<List<Order>>()

    private val _balance = MutableLiveData<Triple<Double, Double, Double>>()
    val balance: LiveData<Triple<Double, Double, Double>> = _balance

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private var currentBusiness: String? = null
    private var salespersonId: String = ""

    fun init(spId: String) {
        salespersonId = spId
        loadBusinesses(spId)
        loadAllEntries(spId)
    }

    private fun loadBusinesses(spId: String) {
        viewModelScope.launch {
            try {
                val docs = ordersRef
                    .whereEqualTo("salespersonId", spId)
                    .get().await()
                val orderList = docs.documents
                    .mapNotNull { it.toObject(Order::class.java)?.copy(id = it.id) }
                    .sortedByDescending { it.createdAt }
                _orders.value = orderList
                val uniqueBusinesses = orderList.map { it.businessName }.distinct().sorted()
                _businesses.value = uniqueBusinesses
            } catch (e: Exception) {
                _message.value = "Failed to load businesses"
            }
        }
    }

    fun loadAllEntries(spId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // No orderBy to avoid composite index requirement — sort in Kotlin
                val docs = spLedgerRef
                    .whereEqualTo("salespersonId", spId)
                    .get().await()
                val list = docs.documents
                    .mapNotNull { it.toObject(BusinessLedgerEntry::class.java)?.copy(id = it.id) }
                    .sortedByDescending { it.createdAt }
                _allEntries.value = list
                applyBusinessFilter()
            } catch (e: Exception) {
                _message.value = "Failed to load ledger: ${e.message}"
            }
            _isLoading.value = false
        }
    }

    fun selectBusiness(businessName: String?) {
        currentBusiness = businessName
        applyBusinessFilter()
    }

    private fun applyBusinessFilter() {
        val all = _allEntries.value ?: emptyList()
        val filtered = if (currentBusiness == null) all
        else all.filter { it.businessName == currentBusiness }
        _entries.value = filtered
        computeBalance(filtered)
    }

    private fun computeBalance(entries: List<BusinessLedgerEntry>) {
        var totalOwes = 0.0
        var totalSettled = 0.0
        entries.forEach {
            if (it.type == "owes") totalOwes += it.amount
            else totalSettled += it.amount
        }
        _balance.value = Triple(totalOwes, totalSettled, totalOwes - totalSettled)
    }

    fun addEntry(businessName: String, type: String, amount: Double, notes: String, linkedOrderId: String = "") {
        viewModelScope.launch {
            try {
                val entry = hashMapOf(
                    "salespersonId" to salespersonId,
                    "businessName" to businessName,
                    "type" to type,
                    "amount" to amount,
                    "notes" to notes,
                    "linkedOrderId" to linkedOrderId,
                    "createdAt" to Timestamp.now()
                )
                spLedgerRef.add(entry).await()
                _message.value = "Entry added"
                loadAllEntries(salespersonId)
            } catch (e: Exception) {
                _message.value = "Failed to add entry: ${e.message}"
            }
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            try {
                spLedgerRef.document(entryId).delete().await()
                _message.value = "Entry deleted"
                loadAllEntries(salespersonId)
            } catch (e: Exception) {
                _message.value = "Failed to delete entry"
            }
        }
    }

    fun getOrdersForBusiness(businessName: String): List<Order> {
        return _orders.value?.filter { it.businessName == businessName } ?: emptyList()
    }
}
