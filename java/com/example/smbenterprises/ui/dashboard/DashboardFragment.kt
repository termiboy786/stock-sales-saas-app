package com.example.smbenterprises.ui.dashboard

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smbenterprises.databinding.FragmentDashboardBinding
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DashboardViewModel by viewModels()
    private lateinit var recentOrdersAdapter: RecentOrdersAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupFilterDropdown()
        observeViewModel()
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
    }

    private fun setupRecyclerView() {
        recentOrdersAdapter = RecentOrdersAdapter(emptyList())
        binding.rvRecentOrders.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recentOrdersAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupFilterDropdown() {
        binding.layoutFilterDropdown.setOnClickListener {
            val popup = PopupMenu(requireContext(), binding.layoutFilterDropdown)
            popup.menu.add(0, 0, 0, "Today")
            popup.menu.add(0, 1, 1, "This Week")
            popup.menu.add(0, 2, 2, "This Month")
            popup.menu.add(0, 3, 3, "Custom")
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    0 -> { binding.tvFilterLabel.text = "Today"; viewModel.loadAll("today") }
                    1 -> { binding.tvFilterLabel.text = "This Week"; viewModel.loadAll("week") }
                    2 -> { binding.tvFilterLabel.text = "This Month"; viewModel.loadAll("month") }
                    3 -> showCustomDatePicker()
                }
                true
            }
            popup.show()
        }
    }

    private fun showCustomDatePicker() {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
        DatePickerDialog(requireContext(), { _, startYear, startMonth, startDay ->
            val startCal = Calendar.getInstance()
            startCal.set(startYear, startMonth, startDay, 0, 0, 0)
            DatePickerDialog(requireContext(), { _, endYear, endMonth, endDay ->
                val endCal = Calendar.getInstance()
                endCal.set(endYear, endMonth, endDay, 23, 59, 59)
                binding.tvFilterLabel.text = "${sdf.format(startCal.time)} - ${sdf.format(endCal.time)}"
                viewModel.loadAll("custom", Timestamp(startCal.time), Timestamp(endCal.time))
            }, startYear, startMonth, startDay).apply { setTitle("Select End Date"); show() }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
            setTitle("Select Start Date"); show()
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { binding.swipeRefresh.isRefreshing = it }

        viewModel.todaySnapshot.observe(viewLifecycleOwner) { data ->
            // With GST
            binding.tvOrdersToday.text = data.ordersToday.toString()
            binding.tvRevenueToday.text = "₹${String.format("%.2f", data.revenueToday)}"
            binding.tvGstToday.text = "₹${String.format("%.2f", data.gstToday)}"
            binding.tvTotalRevenueToday.text = "₹${String.format("%.2f", data.totalRevenueToday)}"
            binding.tvUnitsToday.text = data.unitsSoldToday.toString()
            binding.tvCancelledToday.text = data.cancelledToday.toString()
            // Without GST
            binding.tvOrdersTodayNoGst.text = data.ordersTodayNoGst.toString()
            binding.tvRevenueTodayNoGst.text = "₹${String.format("%.2f", data.revenueTodayNoGst)}"
            binding.tvUnitsTodayNoGst.text = data.unitsSoldTodayNoGst.toString()
            binding.tvCancelledTodayNoGst.text = data.cancelledTodayNoGst.toString()
        }

        viewModel.performance.observe(viewLifecycleOwner) { data ->
            // With GST
            binding.tvPerfOrders.text = data.totalOrders.toString()
            binding.tvPerfRevenue.text = "₹${String.format("%.2f", data.totalRevenue)}"
            binding.tvPerfGst.text = "₹${String.format("%.2f", data.totalGst)}"
            binding.tvPerfGrandTotal.text = "₹${String.format("%.2f", data.grandTotal)}"
            binding.tvPerfAvg.text = "₹${String.format("%.2f", data.avgOrderValue)}"
            binding.tvPerfUnits.text = data.totalUnitsSold.toString()
            // Without GST
            binding.tvPerfOrdersNoGst.text = data.totalOrdersNoGst.toString()
            binding.tvPerfRevenueNoGst.text = "₹${String.format("%.2f", data.totalRevenueNoGst)}"
            binding.tvPerfAvgNoGst.text = "₹${String.format("%.2f", data.avgOrderValueNoGst)}"
            binding.tvPerfUnitsNoGst.text = data.totalUnitsSoldNoGst.toString()
        }

        viewModel.salesInsights.observe(viewLifecycleOwner) { data ->
            binding.tvTopProduct.text = data.topProduct
            binding.tvTopColor.text = data.topColor
            binding.tvTopSalesperson.text = data.topSalesperson
            binding.tvHighestOrder.text = "₹${String.format("%.2f", data.highestOrderValue)}"
            recentOrdersAdapter.updateData(data.recentOrders)
            binding.tvNoOrders.visibility = if (data.recentOrders.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
