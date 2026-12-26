package com.example.smbenterprises.ui.ledger

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.LedgerEntry
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LedgerViewModel : ViewModel() {

    private val db = FirebaseHelper.db
    private val ledgerRef = db.collection("ledger")

    private val _entries = MutableLiveData<List<LedgerEntry>>()
    val entries: LiveData<List<LedgerEntry>> = _entries

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _balances = MutableLiveData<Map<String, Double>>()
    val balances: LiveData<Map<String, Double>> = _balances

    fun loadEntries(salespersonId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val query = if (salespersonId != null) {
                    ledgerRef.whereEqualTo("salespersonId", salespersonId)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                } else {
                    ledgerRef.orderBy("createdAt", Query.Direction.DESCENDING)
                }
                val docs = query.get().await()
                val list = docs.documents.mapNotNull {
                    it.toObject(LedgerEntry::class.java)?.copy(id = it.id)
                }
                _entries.value = list
                computeBalances(list)
            } catch (e: Exception) {
                _message.value = "Failed to load ledger: ${e.message}"
            }
            _isLoading.value = false
        }
    }

    private fun computeBalances(entries: List<LedgerEntry>) {
        val map = mutableMapOf<String, Double>()
        entries.forEach { entry ->
            val current = map[entry.salespersonId] ?: 0.0
            map[entry.salespersonId] = if (entry.type == "debit") {
                current + entry.amount
            } else {
                current - entry.amount
            }
        }
        _balances.value = map
    }

    fun addEntry(
        salespersonId: String,
        salespersonName: String,
        type: String,
        amount: Double,
        notes: String,
        filterById: String? = null
    ) {
        viewModelScope.launch {
            try {
                val entry = LedgerEntry(
                    salespersonId = salespersonId,
                    salespersonName = salespersonName,
                    type = type,
                    amount = amount,
                    notes = notes,
                    createdAt = Timestamp.now()
                )
                ledgerRef.add(entry).await()
                _message.value = "Entry added successfully"
                // Reload keeping the current filter
                loadEntries(filterById)
            } catch (e: Exception) {
                _message.value = "Failed to add entry: ${e.message}"
            }
        }
    }

    fun deleteEntry(entryId: String, filterById: String? = null) {
        viewModelScope.launch {
            try {
                ledgerRef.document(entryId).delete().await()
                _message.value = "Entry deleted"
                // Reload keeping the current filter
                loadEntries(filterById)
            } catch (e: Exception) {
                _message.value = "Failed to delete: ${e.message}"
            }
        }
    }
}
