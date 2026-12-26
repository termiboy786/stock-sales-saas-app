package com.example.smbenterprises.ui.salesperson

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.databinding.ActivityCreateOrderBinding
import com.example.smbenterprises.utils.SessionManager

class CreateOrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateOrderBinding
    private val viewModel: CreateOrderViewModel by viewModels()
    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateOrderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupCart()
        setupProductSpinner()
        observeViewModel()

        binding.btnAddToCart.setOnClickListener { addToCart() }
        binding.btnCartReview.setOnClickListener { openCart() }
        binding.switchGst.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setGst(isChecked)
            binding.tvGstLabel.text = if (isChecked) "With GST" else "Without GST"
        }
    }

    private fun setupCart() {
        cartAdapter = CartAdapter(
            items = mutableListOf(),
            onRemove = { item -> viewModel.removeFromCart(item) }
        )
        binding.rvCart.layoutManager = LinearLayoutManager(this)
        binding.rvCart.adapter = cartAdapter
    }

    private fun setupProductSpinner() {
        viewModel.loadProducts()
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) {
            binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE
        }

        viewModel.products.observe(this) { products ->
            val names = listOf("Select Product...") + products.map { it.name }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerProduct.adapter = adapter
            binding.spinnerProduct.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                    if (position > 0) {
                        val product = products[position - 1]
                        // Clear previous state first
                        binding.tvNoVariantInfo.visibility = View.GONE
                        binding.tvVariantInfo.visibility = View.GONE
                        binding.layoutVariantSection.visibility = View.GONE
                        binding.layoutQuantitySection.visibility = View.GONE

                        viewModel.selectProduct(product)
                        if (!product.hasVariants) {
                            binding.tvNoVariantInfo.text = "₹${String.format("%.2f", product.costPerBoxWithoutGst)}/box | GST: ${product.gstPercent}% | Stock: ${product.stockBoxes} boxes"
                            binding.tvNoVariantInfo.visibility = View.VISIBLE
                            binding.layoutQuantitySection.visibility = View.VISIBLE
                        }
                    } else {
                        viewModel.clearVariants()
                        binding.tvNoVariantInfo.visibility = View.GONE
                        binding.tvVariantInfo.visibility = View.GONE
                        binding.layoutVariantSection.visibility = View.GONE
                        binding.layoutQuantitySection.visibility = View.GONE
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        }

        viewModel.variants.observe(this) { variants ->
            if (variants.isEmpty()) {
                binding.layoutVariantSection.visibility = View.GONE
                return@observe
            }
            binding.layoutVariantSection.visibility = View.VISIBLE
            binding.layoutQuantitySection.visibility = View.GONE
            val labels = listOf("Select Variant...") + variants.map {
                "${it.color} / ${it.size.ifEmpty { "-" }} | Stock: ${it.stockBoxes} boxes"
            }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerVariant.adapter = adapter
            binding.spinnerVariant.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                    if (position > 0) {
                        val v = variants[position - 1]
                        viewModel.selectVariant(v)
                        binding.tvVariantInfo.text = "₹${String.format("%.2f", v.costPerBoxWithoutGst)}/box | GST: ${v.gstPercent}% | Stock: ${v.stockBoxes} boxes"
                        binding.tvVariantInfo.visibility = View.VISIBLE
                        binding.layoutQuantitySection.visibility = View.VISIBLE
                    } else {
                        binding.tvVariantInfo.visibility = View.GONE
                        binding.layoutQuantitySection.visibility = View.GONE
                        viewModel.clearSelectedVariant()
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        }

        viewModel.cartItems.observe(this) { items ->
            cartAdapter.updateData(items)
            val count = items.sumOf { it.boxes }
            binding.tvCartBadge.text = items.size.toString()
            binding.tvCartBadge.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
            binding.layoutCartSection.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE

            // Update totals
            val totalBeforeGst = items.sumOf { it.subtotalWithoutGst }
            val totalGst = items.sumOf { it.gstAmount }
            val grandTotal = items.sumOf { it.totalWithGst }
            val gstPercent = items.firstOrNull()?.gstPercent ?: 0.0
            binding.tvTotalBeforeGst.text = "₹${String.format("%.2f", totalBeforeGst)}"
            binding.tvGstSummaryLabel.text = "GST"
            binding.tvTotalGst.text = "₹${String.format("%.2f", totalGst)}"
            binding.tvGrandTotal.text = "₹${String.format("%.2f", if (viewModel.isGst.value == true) grandTotal else totalBeforeGst)}"
        }

        viewModel.message.observe(this) {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show()
        }

        viewModel.orderPlaced.observe(this) { placed ->
            if (placed) {
                Snackbar.make(binding.root, "Order placed successfully!", Snackbar.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun addToCart() {
        val qtyStr = binding.etQuantity.text.toString().trim()
        if (qtyStr.isEmpty()) {
            Snackbar.make(binding.root, "Enter quantity", Snackbar.LENGTH_SHORT).show()
            return
        }
        val qty = qtyStr.toIntOrNull() ?: 0
        if (qty <= 0) {
            Snackbar.make(binding.root, "Quantity must be > 0", Snackbar.LENGTH_SHORT).show()
            return
        }
        val error = viewModel.addToCart(qty)
        if (error != null) {
            Snackbar.make(binding.root, error, Snackbar.LENGTH_SHORT).show()
        } else {
            binding.etQuantity.setText("")
            binding.spinnerVariant.setSelection(0)
            Snackbar.make(binding.root, "Added to cart!", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun openCart() {
        // Validate business details
        val business = binding.etBusinessName.text.toString().trim()
        val contact = binding.etContactPerson.text.toString().trim()
        val phone = binding.etContactPhone.text.toString().trim()

        if (business.isEmpty() || contact.isEmpty() || phone.isEmpty()) {
            Snackbar.make(binding.root, "Fill all business details", Snackbar.LENGTH_SHORT).show()
            return
        }
        if (phone.length != 10) {
            Snackbar.make(binding.root, "Enter valid 10-digit phone", Snackbar.LENGTH_SHORT).show()
            return
        }
        if (viewModel.cartItems.value.isNullOrEmpty()) {
            Snackbar.make(binding.root, "Cart is empty", Snackbar.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Confirm Order")
            .setMessage("Place this order for $business?")
            .setPositiveButton("Place Order") { _, _ ->
                viewModel.placeOrder(business, contact, phone, SessionManager.userId, SessionManager.userName)
            }
            .setNegativeButton("Review Cart", null)
            .show()
    }
}
