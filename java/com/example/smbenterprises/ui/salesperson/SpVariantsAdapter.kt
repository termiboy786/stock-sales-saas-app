package com.example.smbenterprises.ui.salesperson

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.data.models.Variant
import com.example.smbenterprises.databinding.ItemSpVariantRowBinding

class SpVariantsAdapter(
    private var variants: List<Variant>,
    private val gstPercent: Double,
    private val piecesPerBox: Int
) : RecyclerView.Adapter<SpVariantsAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemSpVariantRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemSpVariantRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val v = variants[position]
        with(holder.binding) {
            tvColor.text = v.color
            tvSize.text = v.size.ifEmpty { "-" }
            tvCostBox.text = "₹${String.format("%.2f", v.costPerBoxWithoutGst)}"
            tvGst.text = "${gstPercent}%"
            tvCostBoxWithGst.text = "₹${String.format("%.2f", v.costPerBoxWithGst)}"
            tvStockBoxes.text = "${v.stockBoxes} boxes"
            tvStockPcs.text = "(${v.stockPcs(piecesPerBox)} pcs)"
        }
    }

    override fun getItemCount() = variants.size
    fun updateData(list: List<Variant>) { variants = list; notifyDataSetChanged() }
}
