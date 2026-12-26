package com.example.smbenterprises.ui.salesperson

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
import com.example.smbenterprises.R
import com.example.smbenterprises.databinding.FragmentSpOrdersBinding
import com.example.smbenterprises.utils.SessionManager

class SpOrdersFragment : Fragment() {

    private var _binding: FragmentSpOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SpOrdersViewModel by viewModels()
    private lateinit var adapter: SpOrdersAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSpOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupFilter()
        observeViewModel()

        binding.btnCreateOrder.setOnClickListener {
            startActivity(Intent(requireContext(), CreateOrderActivity::class.java))
        }
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadOrders(SessionManager.userId) }
        binding.etSearch.addTextChangedListener { viewModel.setSearch(it.toString()) }
    }

    private fun setupRecyclerView() {
        adapter = SpOrdersAdapter { order ->
            val intent = Intent(requireContext(), SpOrderDetailActivity::class.java)
            intent.putExtra("orderId", order.id)
            startActivity(intent)
        }
        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.adapter = adapter
    }

    private fun setupFilter() {
        binding.btnFilter.setOnClickListener { view ->
            val popup = PopupMenu(requireContext(), view)
            popup.menu.add(0, 0, 0, "All")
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
        viewModel.message.observe(viewLifecycleOwner) {
            com.google.android.material.snackbar.Snackbar.make(binding.root, it, com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show()
        }
        viewModel.filteredOrders.observe(viewLifecycleOwner) { orders ->
            adapter.updateData(orders)
            binding.tvEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadOrders(SessionManager.userId)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}