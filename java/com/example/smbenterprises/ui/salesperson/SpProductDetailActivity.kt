package com.example.smbenterprises.ui.salesperson

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smbenterprises.databinding.ActivityProductDetailBinding
import com.example.smbenterprises.ui.products.NoVariantAdapter
import com.example.smbenterprises.ui.products.ProductsViewModel
import com.example.smbenterprises.ui.products.VariantsAdapter

class SpProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private val viewModel: ProductsViewModel by viewModels()

    private var productId = ""
    private var productName = ""
    private var piecesPerBox = 0
    private var gstPercent = 0.0
    private var hasVariants = true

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
        binding.tvProductMeta.text = "$piecesPerBox pcs/box  •  GST $gstPercent%"
        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddVariant.visibility = View.GONE

        // Hide action column headers for salesperson (read-only view)
        binding.tvVariantActionsHeader.visibility = View.GONE
        binding.tvNoVariantActionsHeader.visibility = View.GONE

        if (hasVariants) {
            binding.tableVariants.visibility = View.VISIBLE
            binding.tableNoVariant.visibility = View.GONE

            val variantsAdapter = VariantsAdapter(
                variants = emptyList(),
                gstPercent = gstPercent,
                piecesPerBox = piecesPerBox,
                onEdit = {},
                onUpdateStock = {},
                onDelete = {},
                readOnly = true
            )
            binding.rvVariants.layoutManager = LinearLayoutManager(this)
            binding.rvVariants.adapter = variantsAdapter
            binding.rvVariants.isNestedScrollingEnabled = false

            viewModel.variants.observe(this) { variants ->
                variantsAdapter.updateData(variants)
                binding.tvNoVariants.visibility = if (variants.isEmpty()) View.VISIBLE else View.GONE
                val total = variants.sumOf { it.totalValueWithoutGst }
                binding.tvTotalInventory.text = "TOTAL INVENTORY VALUE ($productName) = ₹${String.format("%.2f", total)}"
            }
            viewModel.loadVariants(productId)

        } else {
            binding.tableVariants.visibility = View.GONE
            binding.tableNoVariant.visibility = View.VISIBLE

            val noVariantAdapter = NoVariantAdapter(
                onEdit = {},
                onUpdateStock = {},
                readOnly = true
            )
            binding.rvNoVariant.layoutManager = LinearLayoutManager(this)
            binding.rvNoVariant.adapter = noVariantAdapter
            binding.rvNoVariant.isNestedScrollingEnabled = false

            viewModel.products.observe(this) { products ->
                val product = products.find { it.id == productId } ?: return@observe
                noVariantAdapter.updateData(product)
                binding.tvTotalInventory.text = "TOTAL INVENTORY VALUE ($productName) = ₹${String.format("%.2f", product.totalValueWithoutGst)}"
            }
            viewModel.loadProducts()
        }
    }
}
