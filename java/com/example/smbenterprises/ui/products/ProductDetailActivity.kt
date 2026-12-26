package com.example.smbenterprises.ui.products

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.data.models.Product
import com.example.smbenterprises.data.models.Variant
import com.example.smbenterprises.databinding.ActivityProductDetailBinding
import com.example.smbenterprises.databinding.DialogAddVariantBinding
import com.example.smbenterprises.databinding.DialogUpdateStockBinding

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private val viewModel: ProductsViewModel by viewModels()
    private lateinit var variantsAdapter: VariantsAdapter
    private lateinit var noVariantAdapter: NoVariantAdapter

    private var productId = ""
    private var productName = ""
    private var piecesPerBox = 0
    private var gstPercent = 0.0
    private var hasVariants = true
    private var currentProduct: Product? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        productId = intent.getStringExtra("productId") ?: return
        productName = intent.getStringExtra("productName") ?: ""
        piecesPerBox = intent.getIntExtra("piecesPerBox", 0)
        gstPercent = intent.getDoubleExtra("gstPercent", 0.0)
        hasVariants = intent.getBooleanExtra("hasVariants", true)

        binding.tvTitle.text = productName
        binding.tvProductMeta.text = "${piecesPerBox} pcs/box  •  GST ${gstPercent}%"
        binding.btnBack.setOnClickListener { finish() }

        if (hasVariants) {
            binding.btnAddVariant.visibility = View.VISIBLE
            binding.btnAddVariant.setOnClickListener { showAddVariantScreen() }
            setupVariantTable()
            viewModel.loadVariants(productId)
        } else {
            binding.btnAddVariant.visibility = View.GONE
            setupNoVariantTable()
            viewModel.loadProducts()
        }

        observeViewModel()
    }

    private fun setupVariantTable() {
        binding.tableVariants.visibility = View.VISIBLE
        binding.tableNoVariant.visibility = View.GONE

        variantsAdapter = VariantsAdapter(
            variants = emptyList(),
            gstPercent = gstPercent,
            piecesPerBox = piecesPerBox,
            onEdit = { showEditVariantDialog(it) },
            onUpdateStock = { showUpdateStockDialog(it) },
            onDelete = { variant ->
                AlertDialog.Builder(this)
                    .setMessage("Delete ${variant.color} / ${variant.size}?")
                    .setPositiveButton("Delete") { _, _ -> viewModel.deleteVariant(productId, variant.id) }
                    .setNegativeButton("Cancel", null).show()
            }
        )
        binding.rvVariants.layoutManager = LinearLayoutManager(this)
        binding.rvVariants.adapter = variantsAdapter
        binding.rvVariants.isNestedScrollingEnabled = false
    }

    private fun setupNoVariantTable() {
        binding.tableVariants.visibility = View.GONE
        binding.tableNoVariant.visibility = View.VISIBLE
        noVariantAdapter = NoVariantAdapter(
            onEdit = { showEditNoVariantCostDialog(it) },
            onUpdateStock = { showUpdateNoVariantStockDialog(it) }
        )
        binding.rvNoVariant.layoutManager = LinearLayoutManager(this)
        binding.rvNoVariant.adapter = noVariantAdapter
        binding.rvNoVariant.isNestedScrollingEnabled = false
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) {
            binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE
        }
        viewModel.variants.observe(this) { variants ->
            if (hasVariants) {
                variantsAdapter.updateData(variants)
                binding.tvNoVariants.visibility = if (variants.isEmpty()) View.VISIBLE else View.GONE
                val total = variants.sumOf { it.totalValueWithoutGst }
                binding.tvTotalInventory.text = "TOTAL INVENTORY VALUE ($productName) = ₹${String.format("%.2f", total)}"
            }
        }
        viewModel.products.observe(this) { products ->
            if (!hasVariants) {
                val product = products.find { it.id == productId }
                product?.let {
                    currentProduct = it
                    noVariantAdapter.updateData(it)
                    binding.tvTotalInventory.text = "TOTAL INVENTORY VALUE ($productName) = ₹${String.format("%.2f", it.totalValueWithoutGst)}"
                }
            }
        }
        viewModel.message.observe(this) {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasVariants) viewModel.loadVariants(productId)
        else viewModel.loadProducts()
    }

    private fun showAddVariantScreen() {
        startActivity(Intent(this, AddVariantActivity::class.java).apply {
            putExtra("productId", productId)
            putExtra("productName", productName)
            putExtra("gstPercent", gstPercent)
            putExtra("piecesPerBox", piecesPerBox)
        })
    }

    private fun showEditVariantDialog(variant: Variant) {
        val d = DialogAddVariantBinding.inflate(layoutInflater)
        d.etColor.setText(variant.color)
        d.etSize.setText(variant.size)
        d.etCostPerPc.setText(String.format("%.2f", variant.costPerBoxWithoutGst))
        AlertDialog.Builder(this).setTitle("Edit Variant").setView(d.root)
            .setPositiveButton("Save") { _, _ ->
                val color = d.etColor.text.toString().trim()
                val size = d.etSize.text.toString().trim()
                val cost = d.etCostPerPc.text.toString().toDoubleOrNull() ?: 0.0
                if (color.isNotEmpty()) viewModel.updateVariant(productId, variant, color, size, cost, gstPercent)
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showUpdateStockDialog(variant: Variant) {
        val d = DialogUpdateStockBinding.inflate(layoutInflater)
        d.tvCurrentStock.text = "Current: ${variant.stockBoxes} boxes (${variant.stockPcs(piecesPerBox)} pcs)"
        AlertDialog.Builder(this).setTitle("Update Stock — ${variant.color} / ${variant.size}").setView(d.root)
            .setPositiveButton("Update") { _, _ ->
                val qty = d.etQuantity.text.toString().toIntOrNull() ?: 0
                val isAdd = d.rgStockAction.checkedRadioButtonId == d.rbAdd.id
                val change = if (isAdd) qty else -qty
                if (qty > 0) viewModel.updateStock(productId, productName, variant, change, gstPercent)
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showEditNoVariantCostDialog(product: Product) {
        val d = DialogAddVariantBinding.inflate(layoutInflater)
        d.etCostPerPc.setText(String.format("%.2f", product.costPerBoxWithoutGst))
        d.etColor.visibility = View.GONE
        d.etSize.visibility = View.GONE
        AlertDialog.Builder(this).setTitle("Edit Cost per Box").setView(d.root)
            .setPositiveButton("Save") { _, _ ->
                val cost = d.etCostPerPc.text.toString().toDoubleOrNull() ?: 0.0
                if (cost > 0) viewModel.updateNoVariantCost(product, cost)
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showUpdateNoVariantStockDialog(product: Product) {
        val d = DialogUpdateStockBinding.inflate(layoutInflater)
        d.tvCurrentStock.text = "Current: ${product.stockBoxes} boxes (${product.stockBoxes * piecesPerBox} pcs)"
        AlertDialog.Builder(this).setTitle("Update Stock — $productName").setView(d.root)
            .setPositiveButton("Update") { _, _ ->
                val qty = d.etQuantity.text.toString().toIntOrNull() ?: 0
                val isAdd = d.rgStockAction.checkedRadioButtonId == d.rbAdd.id
                val change = if (isAdd) qty else -qty
                if (qty > 0) viewModel.updateNoVariantStock(product, change)
            }.setNegativeButton("Cancel", null).show()
    }
}
