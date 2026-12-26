package com.example.smbenterprises.ui.orders

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.R
import com.example.smbenterprises.databinding.FragmentOrdersBinding

class OrdersFragment : Fragment() {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersViewModel by viewModels()
    private lateinit var adapter: OrdersAdapter

    companion object {
        private const val ARG_IS_GST = "is_gst"
        fun newInstance(isGst: Boolean): OrdersFragment {
            return OrdersFragment().apply {
                arguments = Bundle().apply { putBoolean(ARG_IS_GST, isGst) }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // If opened from landing screen, show back bar and apply GST filter
        val isGstArg = arguments?.getBoolean(ARG_IS_GST)
        if (isGstArg != null) {
            binding.layoutBackBar.visibility = View.VISIBLE
            binding.tvGstLabel.text = if (isGstArg) "With GST Orders" else "Without GST Orders"
            binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
            viewModel.setGstFilter(isGstArg)
        }

        setupRecyclerView()
        setupSearch()
        setupFilterButton()
        observeViewModel()
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadOrders() }
    }

    private fun setupRecyclerView() {
        adapter = OrdersAdapter { order ->
            val intent = Intent(requireContext(), OrderDetailActivity::class.java)
            intent.putExtra("orderId", order.id)
            startActivity(intent)
        }
        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener { viewModel.setSearch(it.toString()) }
    }

    private fun setupFilterButton() {
        binding.btnFilter.setOnClickListener { view ->
            val popup = PopupMenu(requireContext(), view)
            popup.menu.add(0, 0, 0, "All Orders")
            popup.menu.add(0, 1, 1, "🟢 New")
            popup.menu.add(0, 2, 2, "👁 Checked")
            popup.menu.add(0, 3, 3, "✅ Delivered")
            popup.menu.add(0, 4, 4, "❌ Cancelled")
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    0 -> { viewModel.setFilter("all"); binding.btnFilter.text = "All" }
                    1 -> { viewModel.setFilter("new"); binding.btnFilter.text = "New" }
                    2 -> { viewModel.setFilter("checked"); binding.btnFilter.text = "Checked" }
                    3 -> { viewModel.setFilter("delivered"); binding.btnFilter.text = "Delivered" }
                    4 -> { viewModel.setFilter("cancelled"); binding.btnFilter.text = "Cancelled" }
                }
                true
            }
            popup.show()
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { binding.swipeRefresh.isRefreshing = it }
        viewModel.filteredOrders.observe(viewLifecycleOwner) { orders ->
            adapter.updateData(orders)
            binding.tvEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.message.observe(viewLifecycleOwner) {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadOrders()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
