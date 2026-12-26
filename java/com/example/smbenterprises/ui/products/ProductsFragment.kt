package com.example.smbenterprises.ui.products

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.databinding.FragmentProductsBinding
import com.example.smbenterprises.databinding.DialogAddProductBinding

class ProductsFragment : Fragment() {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProductsViewModel by viewModels()
    private lateinit var adapter: ProductsAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadProducts() }
        binding.btnAddProduct.setOnClickListener { showAddProductDialog() }
    }

    private fun setupRecyclerView() {
        adapter = ProductsAdapter(
            products = emptyList(),
            inventoryValues = emptyMap(),
            onClick = { product ->
                val intent = Intent(requireContext(), ProductDetailActivity::class.java)
                intent.putExtra("productId", product.id)
                intent.putExtra("productName", product.name)
                intent.putExtra("piecesPerBox", product.piecesPerBox)
                intent.putExtra("gstPercent", product.gstPercent)
                intent.putExtra("hasVariants", product.hasVariants)
                startActivity(intent)
            },
            onEdit = { product ->
                showEditProductDialog(product.id, product.name, product.piecesPerBox, product.gstPercent)
            },
            onDelete = { product ->
                AlertDialog.Builder(requireContext())
                    .setMessage("Delete ${product.name}?")
                    .setPositiveButton("Delete") { _, _ -> viewModel.deleteProduct(product.id) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProducts.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { binding.swipeRefresh.isRefreshing = it }
        viewModel.products.observe(viewLifecycleOwner) { products ->
            val values = viewModel.inventoryValues.value ?: emptyMap()
            adapter.updateData(products, values)
            binding.tvEmpty.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.inventoryValues.observe(viewLifecycleOwner) { values ->
            adapter.updateData(viewModel.products.value ?: emptyList(), values)
        }
        viewModel.message.observe(viewLifecycleOwner) {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun showAddProductDialog() {
        val dialogBinding = DialogAddProductBinding.inflate(layoutInflater)
        // Default slider = has variants
        dialogBinding.switchHasVariants.isChecked = true
        dialogBinding.layoutNoVariantFields.visibility = View.GONE

        dialogBinding.switchHasVariants.setOnCheckedChangeListener { _, isChecked ->
            dialogBinding.layoutNoVariantFields.visibility = if (isChecked) View.GONE else View.VISIBLE
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Add Product")
            .setView(dialogBinding.root)
            .setPositiveButton("Add") { _, _ ->
                val name = dialogBinding.etProductName.text.toString().trim()
                val ppb = dialogBinding.etPiecesPerBox.text.toString().toIntOrNull() ?: 0
                val gst = dialogBinding.etGstPercent.text.toString().toDoubleOrNull() ?: 0.0
                val hasVariants = dialogBinding.switchHasVariants.isChecked
                val costPerBox = dialogBinding.etCostPerBox.text.toString().toDoubleOrNull() ?: 0.0
                val stock = dialogBinding.etInitialStock.text.toString().toIntOrNull() ?: 0
                if (name.isNotEmpty() && ppb > 0) {
                    viewModel.addProduct(name, ppb, gst, hasVariants, costPerBox, stock)
                } else {
                    Snackbar.make(binding.root, "Fill all required fields", Snackbar.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditProductDialog(productId: String, name: String, ppb: Int, gst: Double) {
        val dialogBinding = DialogAddProductBinding.inflate(layoutInflater)
        dialogBinding.etProductName.setText(name)
        dialogBinding.etPiecesPerBox.setText(ppb.toString())
        dialogBinding.etGstPercent.setText(gst.toString())
        dialogBinding.switchHasVariants.visibility = View.GONE
        dialogBinding.layoutNoVariantFields.visibility = View.GONE
        AlertDialog.Builder(requireContext())
            .setTitle("Edit Product")
            .setView(dialogBinding.root)
            .setPositiveButton("Save") { _, _ ->
                val newName = dialogBinding.etProductName.text.toString().trim()
                val newPpb = dialogBinding.etPiecesPerBox.text.toString().toIntOrNull() ?: 0
                val newGst = dialogBinding.etGstPercent.text.toString().toDoubleOrNull() ?: 0.0
                if (newName.isNotEmpty() && newPpb > 0)
                    viewModel.updateProduct(productId, newName, newPpb, newGst)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
