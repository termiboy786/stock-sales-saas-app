package com.example.smbenterprises.ui.users

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.User
import com.example.smbenterprises.databinding.ItemUserBinding
import java.text.SimpleDateFormat
import java.util.Locale

class UsersAdapter(
    private var users: List<User>,
    private val onApprove: (User) -> Unit,
    private val onReject: (User) -> Unit,
    private val onDeactivate: (User) -> Unit,
    private val onActivate: (User) -> Unit,
    private val onDelete: (User) -> Unit,
    private val onViewOrders: (User) -> Unit,
    private val onViewSales: (User) -> Unit
) : RecyclerView.Adapter<UsersAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemUserBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]
        val ctx = holder.itemView.context
        with(holder.binding) {

            tvName.text = user.name
            tvUsername.text = "@${user.username}"
            tvPhone.text = user.phone
            tvTotalOrders.text = "${user.totalOrders} orders"
            tvTotalSales.text = "₹${String.format("%.2f", user.totalSales)}"

            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            tvLastLogin.text = user.lastLogin?.toDate()?.let { sdf.format(it) } ?: "Never"

            // Status badge
            tvStatus.text = user.status.replaceFirstChar { it.uppercase() }
            val (bgColor, textColor) = getStatusColors(ctx, user.status)
            tvStatus.setBackgroundColor(bgColor)
            tvStatus.setTextColor(textColor)

            // Hide all buttons first
            btnApprove.visibility = View.GONE
            btnReject.visibility = View.GONE
            btnDeactivate.visibility = View.GONE
            btnActivate.visibility = View.GONE
            btnDelete.visibility = View.GONE
            btnViewOrders.visibility = View.GONE
            btnViewSales.visibility = View.GONE

            when (user.status) {
                "pending" -> {
                    btnApprove.visibility = View.VISIBLE
                    btnReject.visibility = View.VISIBLE
                }
                "approved" -> {
                    btnDeactivate.visibility = View.VISIBLE
                    btnViewOrders.visibility = View.VISIBLE
                    btnViewSales.visibility = View.VISIBLE
                }
                "deactivated" -> {
                    btnActivate.visibility = View.VISIBLE
                    btnViewOrders.visibility = View.VISIBLE
                    if (user.totalOrders == 0) btnDelete.visibility = View.VISIBLE
                }
                "rejected" -> {
                    if (user.totalOrders == 0) btnDelete.visibility = View.VISIBLE
                }
            }

            btnApprove.setOnClickListener { onApprove(user) }
            btnReject.setOnClickListener { onReject(user) }
            btnDeactivate.setOnClickListener { onDeactivate(user) }
            btnActivate.setOnClickListener { onActivate(user) }
            btnDelete.setOnClickListener { onDelete(user) }
            btnViewOrders.setOnClickListener { onViewOrders(user) }
            btnViewSales.setOnClickListener { onViewSales(user) }
        }
    }

    private fun getStatusColors(ctx: Context, status: String): Pair<Int, Int> {
        return when (status) {
            "pending" -> Pair(
                ContextCompat.getColor(ctx, R.color.status_pending_bg),
                ContextCompat.getColor(ctx, R.color.status_pending_text)
            )
            "approved" -> Pair(
                ContextCompat.getColor(ctx, R.color.status_approved_bg),
                ContextCompat.getColor(ctx, R.color.status_approved_text)
            )
            "rejected" -> Pair(
                ContextCompat.getColor(ctx, R.color.status_rejected_bg),
                ContextCompat.getColor(ctx, R.color.status_rejected_text)
            )
            "deactivated" -> Pair(
                ContextCompat.getColor(ctx, R.color.status_deactivated_bg),
                ContextCompat.getColor(ctx, R.color.status_deactivated_text)
            )
            else -> Pair(
                ContextCompat.getColor(ctx, R.color.status_deactivated_bg),
                ContextCompat.getColor(ctx, R.color.status_deactivated_text)
            )
        }
    }

    override fun getItemCount() = users.size

    fun updateData(newUsers: List<User>) {
        users = newUsers
        notifyDataSetChanged()
    }
}
