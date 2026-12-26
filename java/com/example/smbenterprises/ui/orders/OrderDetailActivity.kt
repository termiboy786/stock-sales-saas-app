package com.example.smbenterprises.ui.orders

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.ActivityOrderDetailBinding
import java.text.SimpleDateFormat
import java.util.Locale

class OrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding
    private val viewModel: OrdersViewModel by viewModels()
    private lateinit var itemsAdapter: OrderItemsAdapter
    private var orderId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        orderId = intent.getStringExtra("orderId") ?: return
        binding.btnBack.setOnClickListener { finish() }

        itemsAdapter = OrderItemsAdapter()
        binding.rvOrderItems.layoutManager = LinearLayoutManager(this)
        binding.rvOrderItems.adapter = itemsAdapter
        binding.rvOrderItems.isNestedScrollingEnabled = false

        viewModel.orders.observe(this) { orders ->
            val order = orders.find { it.id == orderId } ?: return@observe
            bindOrder(order)
            if (order.status == "new") viewModel.markAsChecked(orderId)
        }

        viewModel.message.observe(this) { msg ->
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
            if (msg.contains("delivered") || msg.contains("cancelled")) finish()
        }

        viewModel.loadOrders()
    }

    private fun bindOrder(order: Order) {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val stf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val date = order.createdAt?.toDate()

        binding.tvOrderId.text = order.orderId
        binding.tvOrderDate.text = date?.let { sdf.format(it) } ?: ""
        binding.tvOrderTime.text = date?.let { stf.format(it) } ?: ""
        binding.tvSalespersonName.text = order.salespersonName
        binding.tvBusinessName.text = order.businessName
        binding.tvContactPerson.text = order.contactPerson.ifBlank { "—" }
        binding.tvContactNumber.text = order.contactNumber.ifBlank { "—" }

        binding.tvStatus.text = when (order.status) {
            "new" -> "🟢 New"
            "checked" -> "👁 Checked"
            "delivered" -> "✅ Delivered"
            "cancelled" -> "❌ Cancelled"
            else -> order.status
        }

        itemsAdapter.updateData(order.items)
        binding.tvTotalWithout.text = "₹${String.format("%.2f", order.totalAmount)}"
        binding.tvTotalGst.text = "₹${String.format("%.2f", order.totalGst)}"
        binding.tvGrandTotal.text = "₹${String.format("%.2f", order.grandTotal)}"

        val canAct = order.status == "new" || order.status == "checked"
        binding.layoutActions.visibility = if (canAct) View.VISIBLE else View.GONE

        binding.btnMarkDelivered.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("Mark order ${order.orderId} as Delivered?")
                .setPositiveButton("Yes") { _, _ -> viewModel.markAsDelivered(orderId) }
                .setNegativeButton("Cancel", null).show()
        }

        binding.btnCancelOrder.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("Cancel order ${order.orderId}? Stock will be returned.")
                .setPositiveButton("Yes, Cancel") { _, _ -> viewModel.cancelOrder(order) }
                .setNegativeButton("No", null).show()
        }
    }
}
