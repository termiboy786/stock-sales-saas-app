package com.example.smbenterprises.ui.salesperson

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.Product
import com.example.smbenterprises.utils.FirebaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SpProductsAdapter(private val onClick: (Product) -> Unit) :
    RecyclerView.Adapter<SpProductsAdapter.ViewHolder>() {

    private var products = listOf<Product>()

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvProductName)
        val tvMeta: TextView = view.findViewById(R.id.tvProductMeta)
        val tvStock: TextView = view.findViewById(R.id.tvTotalStock)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_sp_product, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val p = products[position]
        holder.tvName.text = p.name
        holder.tvMeta.text = "${p.piecesPerBox} pcs/box • GST ${p.gstPercent}%"
        holder.tvStock.text = "..."

        if (p.hasVariants) {
            // Load stock from variants
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val docs = FirebaseHelper.db.collection("variants")
                        .whereEqualTo("productId", p.id).get().await()
                    val totalStock = docs.documents.sumOf {
                        it.getLong("stockBoxes")?.toInt() ?: 0
                    }
                    holder.tvStock.text = "$totalStock boxes"
                } catch (e: Exception) {
                    holder.tvStock.text = "- boxes"
                }
            }
        } else {
            holder.tvStock.text = "${p.stockBoxes} boxes"
        }

        holder.itemView.setOnClickListener { onClick(p) }
    }

    override fun getItemCount() = products.size
    fun updateData(list: List<Product>) { products = list; notifyDataSetChanged() }
}
