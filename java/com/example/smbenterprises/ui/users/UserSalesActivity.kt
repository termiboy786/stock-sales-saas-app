package com.example.smbenterprises.ui.users

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.ActivityUserSalesBinding
import com.example.smbenterprises.utils.FirebaseHelper
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class UserSalesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserSalesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserSalesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userId = intent.getStringExtra("userId") ?: return
        val userName = intent.getStringExtra("userName") ?: "User"

        binding.tvTitle.text = "$userName's Performance"
        binding.btnBack.setOnClickListener { finish() }

        loadSales(userId)
    }

    private fun loadSales(userId: String) {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val docs = FirebaseHelper.ordersRef
                    .whereEqualTo("salespersonId", userId)
                    .whereEqualTo("status", "delivered")
                    .get().await()
                val orders = docs.documents.mapNotNull {
                    it.toObject(Order::class.java)?.copy(id = it.id)
                }
                binding.progressBar.visibility = View.GONE

                val totalOrders = orders.size
                val totalRevenue = orders.sumOf { it.totalAmount }
                val totalGst = orders.sumOf { it.totalGst }
                val grandTotal = orders.sumOf { it.grandTotal }
                val totalUnits = orders.sumOf { o -> o.items.sumOf { it.boxes } }
                val avgOrder = if (totalOrders > 0) totalRevenue / totalOrders else 0.0

                binding.tvTotalOrders.text = totalOrders.toString()
                binding.tvTotalRevenue.text = "₹${String.format("%.2f", totalRevenue)}"
                binding.tvTotalGst.text = "₹${String.format("%.2f", totalGst)}"
                binding.tvGrandTotal.text = "₹${String.format("%.2f", grandTotal)}"
                binding.tvTotalUnits.text = totalUnits.toString()
                binding.tvAvgOrder.text = "₹${String.format("%.2f", avgOrder)}"

            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
            }
        }
    }
}