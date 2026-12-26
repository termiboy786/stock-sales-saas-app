package com.example.smbenterprises.ui.products

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.databinding.ActivityAddVariantBinding

class AddVariantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddVariantBinding
    private val viewModel: ProductsViewModel by viewModels()

    private var productId = ""
    private var productName = ""
    private var gstPercent = 0.0
    private var piecesPerBox = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddVariantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        productId = intent.getStringExtra("productId") ?: return
        productName = intent.getStringExtra("productName") ?: ""
        gstPercent = intent.getDoubleExtra("gstPercent", 0.0)
        piecesPerBox = intent.getIntExtra("piecesPerBox", 1)

        binding.tvTitle.text = "Add Variant — $productName"
        binding.tvPiecesInfo.text = "1 box = $piecesPerBox pcs"
        binding.btnBack.setOnClickListener { finish() }

        val watcher = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { updatePreview() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }
        binding.etCostPerBox.addTextChangedListener(watcher)
        binding.etInitialStockBoxes.addTextChangedListener(watcher)

        binding.btnSave.setOnClickListener { saveVariant() }

        viewModel.message.observe(this) { msg ->
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
            if (msg == "Variant added") finish()
        }
    }

    private fun updatePreview() {
        val cost = binding.etCostPerBox.text.toString().toDoubleOrNull() ?: 0.0
        val boxes = binding.etInitialStockBoxes.text.toString().toIntOrNull() ?: 0
        val withGst = cost * (1 + gstPercent / 100)
        binding.tvCostWithGst.text = "Cost/Box with GST: ₹${String.format("%.2f", withGst)}"
        binding.tvStockPreview.text = "$boxes boxes = ${boxes * piecesPerBox} pcs"
    }

    private fun saveVariant() {
        val color = binding.etColor.text.toString().trim()
        val size = binding.etSize.text.toString().trim()
        val costPerBox = binding.etCostPerBox.text.toString().toDoubleOrNull() ?: 0.0
        val stockBoxes = binding.etInitialStockBoxes.text.toString().toIntOrNull() ?: 0

        if (color.isEmpty()) { Snackbar.make(binding.root, "Color is required", Snackbar.LENGTH_SHORT).show(); return }
        if (costPerBox <= 0) { Snackbar.make(binding.root, "Enter a valid cost", Snackbar.LENGTH_SHORT).show(); return }

        viewModel.addVariant(productId, productName, color, size, costPerBox, stockBoxes, gstPercent)
    }
}
