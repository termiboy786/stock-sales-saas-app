package com.example.smbenterprises.ui.products

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.Product
import com.example.smbenterprises.databinding.ItemNoVariantRowBinding

class NoVariantAdapter(
    private var product: Product? = null,
    private val onEdit: (Product) -> Unit,
    private val onUpdateStock: (Product) -> Unit,
    private val readOnly: Boolean = false
) : RecyclerView.Adapter<NoVariantAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemNoVariantRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemNoVariantRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val p = product ?: return
        with(holder.binding) {
            tvGst.text = "${p.gstPercent}%"
            tvCostBoxWithout.text = "₹${String.format("%.2f", p.costPerBoxWithoutGst)}"
            tvCostBoxWith.text = "₹${String.format("%.2f", p.costPerBoxWithGst)}"
            tvStockBoxes.text = "${p.stockBoxes} boxes"
            tvStockPcs.text = "(${p.stockBoxes * p.piecesPerBox} pcs)"
            tvTotalWithout.text = "₹${String.format("%.2f", p.totalValueWithoutGst)}"
            tvTotalWithGst.text = "₹${String.format("%.2f", p.totalValueWithGst)}"

            if (readOnly) {
                llActionsContainer.visibility = View.GONE
            } else {
                llActionsContainer.visibility = View.VISIBLE
                btnEdit.setOnClickListener { onEdit(p) }
                btnStock.setOnClickListener { onUpdateStock(p) }
            }
        }
    }

    override fun getItemCount() = if (product != null) 1 else 0
    fun updateData(p: Product) { product = p; notifyDataSetChanged() }
}
