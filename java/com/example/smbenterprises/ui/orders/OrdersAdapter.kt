package com.example.smbenterprises.ui.orders

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.ItemOrderBinding
import java.text.SimpleDateFormat
import java.util.Locale

class OrdersAdapter(
    private val onClick: (Order) -> Unit
) : RecyclerView.Adapter<OrdersAdapter.ViewHolder>() {

    private var orders = listOf<Order>()

    inner class ViewHolder(val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        with(holder.binding) {
            tvSalespersonName.text = order.salespersonName
            tvBusinessName.text = order.businessName

            val contact = buildString {
                append("Contact: ")
                append(if (order.contactPerson.isNotBlank()) order.contactPerson else "—")
                append(" | ")
                append(if (order.contactNumber.isNotBlank()) order.contactNumber else "—")
            }
            tvContactInfo.text = contact

            val dateStr = order.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy | hh:mm a", Locale.getDefault()).format(it)
            } ?: ""
            tvOrderMeta.text = "${order.orderId} | $dateStr"

            when (order.status) {
                "new" -> {
                    ivStatusDot.visibility = View.VISIBLE
                    ivStatusEye.visibility = View.GONE
                    ivStatusTick.visibility = View.GONE
                    ivStatusCross.visibility = View.GONE
                    root.alpha = 1f
                    tvSalespersonName.setTextColor(Color.parseColor("#1A1A2E"))
                }
                "checked" -> {
                    ivStatusDot.visibility = View.GONE
                    ivStatusEye.visibility = View.VISIBLE   // show eye icon
                    ivStatusTick.visibility = View.GONE
                    ivStatusCross.visibility = View.GONE
                    root.alpha = 1f
                    tvSalespersonName.setTextColor(Color.parseColor("#1A1A2E"))
                }
                "delivered" -> {
                    ivStatusDot.visibility = View.GONE
                    ivStatusEye.visibility = View.GONE
                    ivStatusTick.visibility = View.VISIBLE  // white box, green tick
                    ivStatusCross.visibility = View.GONE
                    root.alpha = 0.7f
                    tvSalespersonName.setTextColor(Color.parseColor("#2E7D32"))
                }
                "cancelled" -> {
                    ivStatusDot.visibility = View.GONE
                    ivStatusEye.visibility = View.GONE
                    ivStatusTick.visibility = View.GONE
                    ivStatusCross.visibility = View.VISIBLE
                    root.alpha = 0.5f
                    tvSalespersonName.setTextColor(Color.parseColor("#C62828"))
                }
            }
            root.setOnClickListener { onClick(order) }
        }
    }

    override fun getItemCount() = orders.size
    fun updateData(list: List<Order>) { orders = list; notifyDataSetChanged() }
}