package com.example.smbenterprises.ui.salesperson

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.LedgerEntry
import java.text.SimpleDateFormat
import java.util.*

class SpLedgerAdapter(private var entries: List<LedgerEntry>) :
    RecyclerView.Adapter<SpLedgerAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvType: TextView = view.findViewById(R.id.tvType)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvNotes: TextView = view.findViewById(R.id.tvNotes)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_sp_ledger, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val e = entries[position]
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        holder.tvDate.text = e.createdAt?.toDate()?.let { sdf.format(it) } ?: "-"
        holder.tvType.text = if (e.type == "debit") "Owes" else "Settled"
        holder.tvAmount.text = "₹${String.format("%.2f", e.amount)}"
        holder.tvNotes.text = e.notes.ifEmpty { "-" }
        val ctx = holder.itemView.context
        if (e.type == "debit") {
            holder.tvType.setTextColor(ctx.getColor(R.color.error))
            holder.tvAmount.setTextColor(ctx.getColor(R.color.error))
        } else {
            holder.tvType.setTextColor(ctx.getColor(R.color.success))
            holder.tvAmount.setTextColor(ctx.getColor(R.color.success))
        }
    }

    override fun getItemCount() = entries.size
    fun updateData(list: List<LedgerEntry>) { entries = list; notifyDataSetChanged() }
}
