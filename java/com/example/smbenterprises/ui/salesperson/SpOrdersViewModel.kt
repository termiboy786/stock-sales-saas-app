package com.example.smbenterprises.ui.salesperson

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SpOrdersViewModel : ViewModel() {

    private val ordersRef = FirebaseHelper.ordersRef

    private val _orders = MutableLiveData<List<Order>>()
    private val _filteredOrders = MutableLiveData<List<Order>>()
    val filteredOrders: LiveData<List<Order>> = _filteredOrders

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private var currentFilter = "all"
    private var currentSearch = ""

    fun loadOrders(salespersonId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Only filter by salespersonId + sort by createdAt (no composite index needed)
                val docs = ordersRef
                    .whereEqualTo("salespersonId", salespersonId)
                    .get().await()
                val list = docs.documents
                    .mapNotNull { it.toObject(Order::class.java)?.copy(id = it.id) }
                    .sortedByDescending { it.createdAt }
                _orders.value = list
                applyFilter()
            } catch (e: Exception) {
                _message.value = "Failed to load orders: ${e.message}"
            }
            _isLoading.value = false
        }
    }

    fun setFilter(filter: String) { currentFilter = filter; applyFilter() }
    fun setSearch(query: String) { currentSearch = query.lowercase(); applyFilter() }

    private fun applyFilter() {
        var list = _orders.value ?: emptyList()
        if (currentFilter != "all") list = list.filter { it.status == currentFilter }
        if (currentSearch.isNotEmpty()) list = list.filter {
            it.orderId.lowercase().contains(currentSearch) ||
            it.businessName.lowercase().contains(currentSearch)
        }
        _filteredOrders.value = list
    }
}
