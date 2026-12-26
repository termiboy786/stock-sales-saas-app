package com.example.smbenterprises.ui.salesperson

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.BusinessLedgerEntry
import java.text.SimpleDateFormat
import java.util.*

class BusinessLedgerAdapter(
    private var entries: List<BusinessLedgerEntry>,
    private val onDelete: (BusinessLedgerEntry) -> Unit
) : RecyclerView.Adapter<BusinessLedgerAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView     = view.findViewById(R.id.tvDate)
        val tvBusiness: TextView = view.findViewById(R.id.tvBusiness)
        val tvType: TextView     = view.findViewById(R.id.tvType)
        val tvAmount: TextView   = view.findViewById(R.id.tvAmount)
        val tvNotes: TextView    = view.findViewById(R.id.tvNotes)
        val tvOrderRef: TextView = view.findViewById(R.id.tvOrderRef)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_business_ledger, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val e = entries[position]
        val ctx = holder.itemView.context
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        holder.tvDate.text     = e.createdAt?.toDate()?.let { sdf.format(it) } ?: "-"
        holder.tvBusiness.text = e.businessName

        if (e.notes.isNotEmpty()) {
            holder.tvNotes.visibility = View.VISIBLE
            holder.tvNotes.text = e.notes
        } else {
            holder.tvNotes.visibility = View.GONE
        }

        if (e.linkedOrderId.isNotEmpty()) {
            holder.tvOrderRef.visibility = View.VISIBLE
            holder.tvOrderRef.text = "Order Ref: #${e.linkedOrderId.takeLast(6).uppercase()}"
        } else {
            holder.tvOrderRef.visibility = View.GONE
        }

        val isOwes = e.type == "owes"
        holder.tvType.text = if (isOwes) "Owes" else "Settled"
        holder.tvAmount.text = "₹${String.format("%.2f", e.amount)}"

        val color = if (isOwes) ctx.getColor(R.color.error) else ctx.getColor(R.color.success)
        holder.tvType.setTextColor(color)
        holder.tvAmount.setTextColor(color)

        holder.btnDelete.setOnClickListener { onDelete(e) }
    }

    override fun getItemCount() = entries.size

    fun updateData(list: List<BusinessLedgerEntry>) {
        entries = list
        notifyDataSetChanged()
    }
}
