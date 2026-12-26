package com.example.smbenterprises.ui.orders

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.utils.FirebaseHelper
import com.example.smbenterprises.utils.SessionManager
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrdersViewModel : ViewModel() {

    private val db = FirebaseHelper.db
    private val ordersRef = db.collection("orders")
    private val variantsRef = db.collection("variants")
    private val stockLogRef = db.collection("stockLog")
    private val countersRef = db.collection("counters")

    private val _orders = MutableLiveData<List<Order>>()
    val orders: LiveData<List<Order>> = _orders

    private val _filteredOrders = MutableLiveData<List<Order>>()
    val filteredOrders: LiveData<List<Order>> = _filteredOrders

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private var currentFilter = "all"
    private var currentSearch = ""
    private var gstFilter: Boolean? = null  // null = no filter, true = with GST, false = without GST

    init { loadOrders() }

    fun setGstFilter(isGst: Boolean) {
        gstFilter = isGst
        applyFilterAndSearch()
    }

    fun loadOrders() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docs = ordersRef.orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).get().await()
                val list = docs.documents.mapNotNull {
                    it.toObject(Order::class.java)?.copy(id = it.id)
                }
                _orders.value = list
                applyFilterAndSearch()
            } catch (e: Exception) {
                _message.value = "Failed to load orders"
            }
            _isLoading.value = false
        }
    }

    fun setFilter(filter: String) {
        currentFilter = filter
        applyFilterAndSearch()
    }

    fun setSearch(query: String) {
        currentSearch = query.lowercase()
        applyFilterAndSearch()
    }

    private fun applyFilterAndSearch() {
        var list = _orders.value ?: emptyList()

        // Apply GST filter first
        gstFilter?.let { isGst ->
            list = list.filter { it.isGst == isGst }
        }

        // Apply status filter
        if (currentFilter != "all") {
            list = list.filter { it.status == currentFilter }
        }

        // Apply search
        if (currentSearch.isNotEmpty()) {
            list = list.filter {
                it.salespersonName.lowercase().contains(currentSearch) ||
                it.orderId.lowercase().contains(currentSearch) ||
                it.businessName.lowercase().contains(currentSearch)
            }
        }
        _filteredOrders.value = list
    }

    fun markAsChecked(orderId: String) {
        viewModelScope.launch {
            try {
                ordersRef.document(orderId).update("status", "checked").await()
                loadOrders()
            } catch (_: Exception) {}
        }
    }

    fun markAsDelivered(orderId: String) {
        viewModelScope.launch {
            try {
                ordersRef.document(orderId).update(mapOf(
                    "status" to "delivered",
                    "deliveredAt" to Timestamp.now()
                )).await()
                _message.value = "Order marked as delivered"
                loadOrders()
            } catch (e: Exception) {
                _message.value = "Failed to update order"
            }
        }
    }

    fun cancelOrder(order: Order) {
        viewModelScope.launch {
            try {
                for (item in order.items) {
                    val variantDoc = variantsRef.document(item.variantId).get().await()
                    val currentStock = variantDoc.getLong("stockBoxes")?.toInt() ?: 0
                    val newStock = currentStock + item.boxes
                    val costPerBox = variantDoc.getDouble("costPerBoxWithoutGst") ?: 0.0
                    val costWithGst = variantDoc.getDouble("costPerBoxWithGst") ?: 0.0
                    variantsRef.document(item.variantId).update(mapOf(
                        "stockBoxes" to newStock,
                        "totalValueWithoutGst" to costPerBox * newStock,
                        "totalValueWithGst" to costWithGst * newStock
                    )).await()
                    stockLogRef.add(hashMapOf(
                        "productId" to item.productId,
                        "productName" to item.productName,
                        "variantId" to item.variantId,
                        "variantLabel" to "${item.color} / ${item.size}",
                        "oldStockBoxes" to currentStock,
                        "newStockBoxes" to newStock,
                        "differenceBoxes" to item.boxes,
                        "action" to "Order Cancelled",
                        "referenceOrderId" to order.orderId,
                        "adminName" to SessionManager.userName,
                        "timestamp" to Timestamp.now()
                    )).await()
                }
                ordersRef.document(order.id).update(mapOf(
                    "status" to "cancelled",
                    "cancelledAt" to Timestamp.now(),
                    "cancelledBy" to SessionManager.userName
                )).await()
                _message.value = "Order cancelled, stock returned"
                loadOrders()
            } catch (e: Exception) {
                _message.value = "Failed to cancel order"
            }
        }
    }

    suspend fun generateOrderId(): String {
        val yearStr = SimpleDateFormat("yy", Locale.getDefault()).format(Date())
        val counterDoc = countersRef.document("orders").get().await()
        val lastYear = counterDoc.getString("year") ?: yearStr
        val lastCount = counterDoc.getLong("count")?.toInt() ?: 0
        val newCount = if (lastYear == yearStr) lastCount + 1 else 1
        countersRef.document("orders").set(mapOf("year" to yearStr, "count" to newCount)).await()
        return "$yearStr-ORD${String.format("%04d", newCount)}"
    }
}
