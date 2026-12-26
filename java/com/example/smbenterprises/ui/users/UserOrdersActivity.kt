package com.example.smbenterprises.ui.users

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.ActivityUserOrdersBinding
import com.example.smbenterprises.utils.FirebaseHelper
import com.example.smbenterprises.ui.dashboard.RecentOrdersAdapter
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class UserOrdersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserOrdersBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userId = intent.getStringExtra("userId") ?: return
        val userName = intent.getStringExtra("userName") ?: "User"

        binding.tvTitle.text = "$userName's Orders"
        binding.btnBack.setOnClickListener { finish() }

        loadOrders(userId)
    }

    private fun loadOrders(userId: String) {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val docs = FirebaseHelper.ordersRef
                    .whereEqualTo("salespersonId", userId)
                    .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .get().await()
                val orders = docs.documents.mapNotNull {
                    it.toObject(Order::class.java)?.copy(id = it.id)
                }
                binding.progressBar.visibility = View.GONE
                binding.tvEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE

                val adapter = RecentOrdersAdapter(orders)
                binding.rvOrders.layoutManager = LinearLayoutManager(this@UserOrdersActivity)
                binding.rvOrders.adapter = adapter

                binding.tvOrderCount.text = "${orders.size} total orders"
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = "Failed to load orders"
            }
        }
    }
}
