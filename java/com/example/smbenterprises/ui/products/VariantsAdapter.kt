package com.example.smbenterprises.ui.products

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.Variant
import com.example.smbenterprises.databinding.ItemVariantRowBinding

class VariantsAdapter(
    private var variants: List<Variant>,
    private val gstPercent: Double,
    private val piecesPerBox: Int,
    private val onEdit: (Variant) -> Unit,
    private val onUpdateStock: (Variant) -> Unit,
    private val onDelete: (Variant) -> Unit,
    private val readOnly: Boolean = false
) : RecyclerView.Adapter<VariantsAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemVariantRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemVariantRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val v = variants[position]
        with(holder.binding) {
            tvColor.text = v.color
            tvSize.text = v.size.ifEmpty { "-" }
            tvGst.text = "${gstPercent}%"
            tvCostBoxWithout.text = "₹${String.format("%.2f", v.costPerBoxWithoutGst)}"
            tvCostBoxWith.text = "₹${String.format("%.2f", v.costPerBoxWithGst)}"
            tvStockBoxes.text = "${v.stockBoxes} boxes"
            tvStockPcs.text = "(${v.stockPcs(piecesPerBox)} pcs)"
            tvTotalWithout.text = "₹${String.format("%.2f", v.totalValueWithoutGst)}"
            tvTotalWithGst.text = "₹${String.format("%.2f", v.totalValueWithGst)}"

            if (readOnly) {
                // Hide entire actions column including its container
                llActionsContainer.visibility = View.GONE
            } else {
                llActionsContainer.visibility = View.VISIBLE
                btnEdit.visibility = View.VISIBLE
                btnStock.visibility = View.VISIBLE
                btnDelete.visibility = View.VISIBLE
                btnEdit.setOnClickListener { onEdit(v) }
                btnStock.setOnClickListener { onUpdateStock(v) }
                btnDelete.setOnClickListener { onDelete(v) }
            }
        }
    }

    override fun getItemCount() = variants.size
    fun updateData(list: List<Variant>) { variants = list; notifyDataSetChanged() }
}
