package com.example.smbenterprises.ui.orders

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.utils.FirebaseHelper
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class OrdersLandingViewModel : ViewModel() {

    private val ordersRef = FirebaseHelper.ordersRef

    private val _withGstCount = MutableLiveData<Int>(0)
    val withGstCount: LiveData<Int> = _withGstCount

    private val _withoutGstCount = MutableLiveData<Int>(0)
    val withoutGstCount: LiveData<Int> = _withoutGstCount

    private val _withGstRevenue = MutableLiveData<Double>(0.0)
    val withGstRevenue: LiveData<Double> = _withGstRevenue

    private val _withoutGstRevenue = MutableLiveData<Double>(0.0)
    val withoutGstRevenue: LiveData<Double> = _withoutGstRevenue

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    init { loadCounts() }

    fun loadCounts() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docs = ordersRef.get().await()
                val orders = docs.documents.mapNotNull {
                    it.toObject(Order::class.java)?.copy(id = it.id)
                }

                val withGst = orders.filter { it.isGst }
                val withoutGst = orders.filter { !it.isGst }

                _withGstCount.value = withGst.size
                _withoutGstCount.value = withoutGst.size
                _withGstRevenue.value = withGst.sumOf { it.grandTotal }
                _withoutGstRevenue.value = withoutGst.sumOf { it.totalAmount }

            } catch (e: Exception) { }
            _isLoading.value = false
        }
    }
}
