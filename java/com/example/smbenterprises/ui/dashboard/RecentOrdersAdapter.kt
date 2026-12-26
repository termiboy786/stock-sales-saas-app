package com.example.smbenterprises.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.ItemRecentOrderBinding
import java.text.SimpleDateFormat
import java.util.Locale

class RecentOrdersAdapter(private var orders: List<Order>) :
    RecyclerView.Adapter<RecentOrdersAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemRecentOrderBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecentOrderBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        with(holder.binding) {
            tvOrderId.text = order.orderId.ifBlank { "#${order.id.take(8).uppercase()}" }
            tvSalesperson.text = order.salespersonName
            val itemSummary = order.items.joinToString(", ") { item ->
                val variantPart = if (item.color.isNotBlank()) " (${item.color})" else ""
                "${item.productName}$variantPart x${item.boxes}boxes"
            }
            tvOrderItems.text = itemSummary
            tvAmount.text = "₹${String.format("%.2f", order.grandTotal)}"
            val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
            tvDate.text = order.createdAt?.toDate()?.let { sdf.format(it) } ?: "-"
        }
    }

    override fun getItemCount() = orders.size

    fun updateData(newOrders: List<Order>) {
        orders = newOrders
        notifyDataSetChanged()
    }
}