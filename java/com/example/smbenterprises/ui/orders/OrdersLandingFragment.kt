package com.example.smbenterprises.ui.orders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.smbenterprises.databinding.FragmentOrdersLandingBinding

class OrdersLandingFragment : Fragment() {

    private var _binding: FragmentOrdersLandingBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersLandingViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOrdersLandingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeViewModel()

        binding.cardWithGst.setOnClickListener {
            openOrdersList(isGst = true)
        }
        binding.cardWithoutGst.setOnClickListener {
            openOrdersList(isGst = false)
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadCounts()
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) {
            binding.swipeRefresh.isRefreshing = it
        }
        viewModel.withGstCount.observe(viewLifecycleOwner) { count ->
            binding.tvWithGstCount.text = "$count Orders"
        }
        viewModel.withoutGstCount.observe(viewLifecycleOwner) { count ->
            binding.tvWithoutGstCount.text = "$count Orders"
        }
        viewModel.withGstRevenue.observe(viewLifecycleOwner) { revenue ->
            binding.tvWithGstRevenue.text = "Revenue (+GST) : ₹${String.format("%.2f", revenue)}"
        }
        viewModel.withoutGstRevenue.observe(viewLifecycleOwner) { revenue ->
            binding.tvWithoutGstRevenue.text = "Revenue : ₹${String.format("%.2f", revenue)}"
        }
    }

    private fun openOrdersList(isGst: Boolean) {
        val fragment = OrdersFragment.newInstance(isGst)
        parentFragmentManager.beginTransaction()
            .replace(id, fragment)
            .addToBackStack(null)
            .commit()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadCounts()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
