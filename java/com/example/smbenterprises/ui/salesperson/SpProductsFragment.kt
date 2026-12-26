package com.example.smbenterprises.ui.salesperson

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smbenterprises.databinding.FragmentSpProductsBinding
import com.example.smbenterprises.ui.products.ProductsViewModel

class SpProductsFragment : Fragment() {

    private var _binding: FragmentSpProductsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProductsViewModel by viewModels()
    private lateinit var adapter: SpProductsAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSpProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SpProductsAdapter { product ->
            startActivity(Intent(requireContext(), SpProductDetailActivity::class.java).apply {
                putExtra("productId", product.id)
                putExtra("productName", product.name)
                putExtra("piecesPerBox", product.piecesPerBox)
                putExtra("gstPercent", product.gstPercent)
                putExtra("hasVariants", product.hasVariants)
            })
        }
        binding.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProducts.adapter = adapter

        binding.etSearch.addTextChangedListener { text ->
            val filtered = viewModel.products.value?.filter {
                it.name.contains(text.toString(), ignoreCase = true)
            } ?: emptyList()
            adapter.updateData(filtered)
        }

        binding.swipeRefresh.setOnRefreshListener { viewModel.loadProducts() }
        viewModel.isLoading.observe(viewLifecycleOwner) { binding.swipeRefresh.isRefreshing = it }
        viewModel.products.observe(viewLifecycleOwner) { adapter.updateData(it) }

        viewModel.loadProducts()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadProducts()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
