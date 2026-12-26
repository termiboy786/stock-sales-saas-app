package com.example.smbenterprises.ui.products

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.Product
import com.example.smbenterprises.databinding.ItemProductBinding

class ProductsAdapter(
    private var products: List<Product>,
    private var inventoryValues: Map<String, Double>,
    private val onClick: (Product) -> Unit,
    private val onEdit: (Product) -> Unit,
    private val onDelete: (Product) -> Unit
) : RecyclerView.Adapter<ProductsAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = products[position]
        with(holder.binding) {
            tvProductName.text = product.name
            tvPiecesPerBox.text = "${product.piecesPerBox} pcs/box  •  GST ${product.gstPercent}%"
            val invValue = inventoryValues[product.id] ?: 0.0
            tvInventoryValue.text = "₹${String.format("%.2f", invValue)} inventory"
            root.setOnClickListener { onClick(product) }
            btnEdit.setOnClickListener { onEdit(product) }
            btnDelete.setOnClickListener { onDelete(product) }
        }
    }

    override fun getItemCount() = products.size

    fun updateData(newProducts: List<Product>, newValues: Map<String, Double>) {
        products = newProducts
        inventoryValues = newValues
        notifyDataSetChanged()
    }
}
