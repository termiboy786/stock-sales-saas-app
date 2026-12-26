package com.example.smbenterprises.ui.salesperson

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.LedgerEntry
import com.example.smbenterprises.databinding.FragmentSpProfileBinding
import com.example.smbenterprises.utils.SessionManager
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

class SpProfileFragment : Fragment() {

    private var _binding: FragmentSpProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SpProfileViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSpProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvName.text = SessionManager.userName
        binding.tvUsername.text = SessionManager.username
        binding.tvPhone.text = SessionManager.userPhone
        binding.tvStatus.text = "Active"

        setupPerformanceFilter()
        observeViewModel()

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadAll(SessionManager.userId, "week")
        }

        viewModel.loadAll(SessionManager.userId, "week")
    }

    private fun setupPerformanceFilter() {
        binding.layoutPerfFilter.setOnClickListener {
            val popup = PopupMenu(requireContext(), binding.layoutPerfFilter)
            popup.menu.add(0, 0, 0, "This Week")
            popup.menu.add(0, 1, 1, "This Month")
            popup.menu.add(0, 2, 2, "Custom")
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    0 -> { binding.tvPerfFilterLabel.text = "This Week"; viewModel.loadPerformance(SessionManager.userId, "week") }
                    1 -> { binding.tvPerfFilterLabel.text = "This Month"; viewModel.loadPerformance(SessionManager.userId, "month") }
                    2 -> showCustomDatePicker()
                }
                true
            }
            popup.show()
        }
    }

    private fun showCustomDatePicker() {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
        DatePickerDialog(requireContext(), { _, sy, sm, sd ->
            val startCal = Calendar.getInstance().apply { set(sy, sm, sd, 0, 0, 0) }
            DatePickerDialog(requireContext(), { _, ey, em, ed ->
                val endCal = Calendar.getInstance().apply { set(ey, em, ed, 23, 59, 59) }
                binding.tvPerfFilterLabel.text = "${sdf.format(startCal.time)} - ${sdf.format(endCal.time)}"
                viewModel.loadPerformance(SessionManager.userId, "custom", Timestamp(startCal.time), Timestamp(endCal.time))
            }, sy, sm, sd).apply { setTitle("End Date"); show() }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
            setTitle("Start Date"); show()
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.swipeRefresh.isRefreshing = false
        }

        viewModel.performance.observe(viewLifecycleOwner) { perf ->
            binding.tvTotalOrders.text = perf.totalOrders.toString()
            binding.tvTotalSales.text = "₹${String.format("%.2f", perf.totalRevenue)}"
            binding.tvTotalUnits.text = perf.totalUnitsSold.toString()
        }

        viewModel.ledgerSummary.observe(viewLifecycleOwner) { summary ->
            binding.tvTotalDebit.text = "₹${String.format("%.2f", summary.totalDebit)}"
            binding.tvTotalCredit.text = "₹${String.format("%.2f", summary.totalCredit)}"
            val balance = summary.totalDebit - summary.totalCredit
            if (balance > 0) {
                binding.tvPendingBalance.text = "₹${String.format("%.2f", balance)} Pending"
                binding.tvPendingBalance.setTextColor(requireContext().getColor(R.color.error))
            } else {
                binding.tvPendingBalance.text = "No Pending Balance"
                binding.tvPendingBalance.setTextColor(requireContext().getColor(R.color.success))
            }
        }

        viewModel.ledgerEntries.observe(viewLifecycleOwner) { entries ->
            renderLedgerEntries(entries)
        }
    }

    private fun renderLedgerEntries(entries: List<LedgerEntry>) {
        val container = binding.llLedgerHistory
        container.removeAllViews()

        if (entries.isEmpty()) {
            binding.tvNoLedger.visibility = View.VISIBLE
            return
        }

        binding.tvNoLedger.visibility = View.GONE
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val inflater = LayoutInflater.from(requireContext())

        entries.forEachIndexed { index, entry ->
            // Add divider between items
            if (index > 0) {
                val divider = View(requireContext())
                divider.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1
                )
                divider.setBackgroundColor(requireContext().getColor(R.color.divider))
                container.addView(divider)
            }

            val itemView = inflater.inflate(R.layout.item_sp_ledger, container, false)
            itemView.findViewById<TextView>(R.id.tvDate).text =
                entry.createdAt?.toDate()?.let { sdf.format(it) } ?: "-"
            itemView.findViewById<TextView>(R.id.tvNotes).text =
                entry.notes.ifEmpty { "-" }

            val tvType = itemView.findViewById<TextView>(R.id.tvType)
            val tvAmount = itemView.findViewById<TextView>(R.id.tvAmount)
            tvType.text = if (entry.type == "debit") "Owes" else "Settled"
            tvAmount.text = "₹${String.format("%.2f", entry.amount)}"

            val color = if (entry.type == "debit")
                requireContext().getColor(R.color.error)
            else
                requireContext().getColor(R.color.success)

            tvType.setTextColor(color)
            tvAmount.setTextColor(color)
            container.addView(itemView)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
