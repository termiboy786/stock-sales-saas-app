package com.example.smbenterprises.ui.salesperson

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.Order
import java.text.SimpleDateFormat
import java.util.*

class SpOrdersAdapter(private val onClick: (Order) -> Unit) :
    RecyclerView.Adapter<SpOrdersAdapter.ViewHolder>() {

    private var orders = listOf<Order>()

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvOrderId: TextView = view.findViewById(R.id.tvOrderId)
        val tvBusiness: TextView = view.findViewById(R.id.tvBusinessName)
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvGstBadge: TextView = view.findViewById(R.id.tvGstBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_sp_order, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val o = orders[position]
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        holder.tvOrderId.text = o.orderId
        holder.tvBusiness.text = o.businessName
        holder.tvDate.text = o.createdAt?.toDate()?.let { sdf.format(it) } ?: "-"
        holder.tvAmount.text = "₹${String.format("%.2f", if (o.isGst) o.grandTotal else o.totalAmount)}"
        holder.tvStatus.text = o.status.replaceFirstChar { it.uppercase() }
        holder.tvGstBadge.text = if (o.isGst) "GST" else "No GST"
        val ctx = holder.itemView.context
        holder.tvGstBadge.setTextColor(if (o.isGst) ctx.getColor(R.color.primary) else ctx.getColor(R.color.text_secondary))
        holder.itemView.setOnClickListener { onClick(o) }
    }

    override fun getItemCount() = orders.size
    fun updateData(list: List<Order>) { orders = list; notifyDataSetChanged() }
}
