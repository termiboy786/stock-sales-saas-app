package com.example.smbenterprises.ui.salesperson

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.OrderItem

class CartAdapter(
    private val items: MutableList<OrderItem>,
    private val onRemove: (OrderItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvProduct: TextView = view.findViewById(R.id.tvProduct)
        val tvVariant: TextView = view.findViewById(R.id.tvVariant)
        val tvQty: TextView = view.findViewById(R.id.tvQty)
        val tvPriceBreakdown: TextView = view.findViewById(R.id.tvPriceBreakdown)
        val tvLineTotal: TextView = view.findViewById(R.id.tvLineTotal)
        val btnRemove: TextView = view.findViewById(R.id.btnRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.tvProduct.text = item.productName

        // Only show color/size for variant products, no GST text here
        if (item.variantId.isEmpty()) {
            holder.tvVariant.visibility = View.GONE
        } else {
            holder.tvVariant.visibility = View.VISIBLE
            holder.tvVariant.text = "${item.color} / ${item.size.ifEmpty { "-" }}"
        }

        holder.tvQty.text = "${item.boxes} boxes  •  ₹${String.format("%.2f", item.costPerBox)}/box"

        // Price breakdown: only show when GST > 0
        if (item.gstPercent > 0) {
            holder.tvPriceBreakdown.visibility = View.VISIBLE
            holder.tvPriceBreakdown.text = "₹${String.format("%.2f", item.subtotalWithoutGst)} + ${item.gstPercent.toInt()}% GST"
        } else {
            holder.tvPriceBreakdown.visibility = View.GONE
        }

        holder.tvLineTotal.text = "₹${String.format("%.2f", item.totalWithGst)}"
        holder.btnRemove.setOnClickListener { onRemove(item) }
    }

    override fun getItemCount() = items.size

    fun updateData(list: MutableList<OrderItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }
}
