package com.example.smbenterprises.ui.salesperson

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.ActivityOrderDetailBinding
import com.example.smbenterprises.ui.orders.OrderItemsAdapter
import com.example.smbenterprises.utils.FirebaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class SpOrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Hide admin-only action buttons
        binding.layoutActions.visibility = View.GONE

        val orderId = intent.getStringExtra("orderId") ?: return
        loadOrder(orderId)
    }

    private fun loadOrder(orderId: String) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val doc = FirebaseHelper.ordersRef.document(orderId).get().await()
                val order = doc.toObject(Order::class.java)?.copy(id = doc.id) ?: return@launch
                bindOrder(order)
            } catch (e: Exception) { }
        }
    }

    private fun bindOrder(order: Order) {
        val sdfDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val sdfTime = SimpleDateFormat("hh:mm a", Locale.getDefault())

        binding.tvOrderId.text = order.orderId
        binding.tvOrderDate.text = order.createdAt?.toDate()?.let { sdfDate.format(it) } ?: "-"
        binding.tvOrderTime.text = order.createdAt?.toDate()?.let { sdfTime.format(it) } ?: ""
        binding.tvStatus.text = if (order.isGst) "With GST" else "Without GST"
        binding.tvSalespersonName.text = order.salespersonName
        binding.tvBusinessName.text = order.businessName
        binding.tvContactPerson.text = order.contactPerson
        binding.tvContactNumber.text = order.contactNumber

        val adapter = OrderItemsAdapter()
        adapter.updateData(order.items)
        binding.rvOrderItems.layoutManager = LinearLayoutManager(this)
        binding.rvOrderItems.adapter = adapter

        binding.tvTotalWithout.text = "₹${String.format("%.2f", order.totalAmount)}"
        binding.tvTotalGst.text = "₹${String.format("%.2f", order.totalGst)}"
        binding.tvGrandTotal.text = "₹${String.format("%.2f", if (order.isGst) order.grandTotal else order.totalAmount)}"
    }
}