package com.example.smbenterprises.ui.orders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.OrderItem
import com.example.smbenterprises.databinding.ItemOrderProductBinding

class OrderItemsAdapter : RecyclerView.Adapter<OrderItemsAdapter.ViewHolder>() {

    private var items = listOf<OrderItem>()

    inner class ViewHolder(val binding: ItemOrderProductBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemOrderProductBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvProductName.text = item.productName
            tvVariantLabel.text = if (item.size.isNotEmpty()) "${item.color} / ${item.size}" else item.color
            tvQuantity.text = "${item.boxes} boxes"
            tvCostPerBox.text = "₹${String.format("%.2f", item.costPerBox)} / box"
            tvGstPercent.text = "${item.gstPercent}%"
            tvSubtotal.text = "₹${String.format("%.2f", item.subtotalWithoutGst)}"
            tvGstAmount.text = "₹${String.format("%.2f", item.gstAmount)}"
            tvItemTotal.text = "₹${String.format("%.2f", item.totalWithGst)}"
        }
    }

    override fun getItemCount() = items.size
    fun updateData(list: List<OrderItem>) { items = list; notifyDataSetChanged() }
}
