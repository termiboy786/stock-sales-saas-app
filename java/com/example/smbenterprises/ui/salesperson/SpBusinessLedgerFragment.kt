package com.example.smbenterprises.ui.salesperson

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.TextView
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.Order
import com.example.smbenterprises.databinding.FragmentSpBusinessLedgerBinding
import com.example.smbenterprises.utils.SessionManager

class SpBusinessLedgerFragment : Fragment() {

    private var _binding: FragmentSpBusinessLedgerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SpBusinessLedgerViewModel by viewModels()
    private lateinit var adapter: BusinessLedgerAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSpBusinessLedgerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeViewModel()

        binding.spinnerFilter.setOnClickListener { showBusinessPicker() }
        binding.btnAddEntry.setOnClickListener { showAddEntryDialog() }
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadAllEntries(SessionManager.userId)
        }

        viewModel.init(SessionManager.userId)
    }

    private fun setupRecyclerView() {
        adapter = BusinessLedgerAdapter(emptyList()) { entry ->
            AlertDialog.Builder(requireContext())
                .setMessage("Delete this entry for ${entry.businessName}?")
                .setPositiveButton("Delete") { _, _ -> viewModel.deleteEntry(entry.id) }
                .setNegativeButton("Cancel", null)
                .show()
        }
        binding.rvEntries.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEntries.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) {
            binding.swipeRefresh.isRefreshing = it
        }

        viewModel.entries.observe(viewLifecycleOwner) { entries ->
            adapter.updateData(entries)
            binding.tvNoEntries.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.balance.observe(viewLifecycleOwner) { (owes, settled, net) ->
            binding.tvTotalOwes.text    = "₹${String.format("%.2f", owes)}"
            binding.tvTotalSettled.text = "₹${String.format("%.2f", settled)}"
            binding.tvNetBalance.text   = "₹${String.format("%.2f", Math.abs(net))}"

            when {
                net > 0 -> {
                    // status shown via net balance color only
                    
                    binding.tvNetBalance.setTextColor(requireContext().getColor(R.color.error))
                }
                net < 0 -> {
                    // status shown via net balance color only
                    
                    binding.tvNetBalance.setTextColor(requireContext().getColor(R.color.success))
                }
                else -> {
                    // status shown via net balance color only
                    
                    binding.tvNetBalance.setTextColor(requireContext().getColor(R.color.text_secondary))
                }
            }
        }

        viewModel.message.observe(viewLifecycleOwner) {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun showBusinessPicker() {
        val businesses = viewModel.businesses.value ?: emptyList()
        if (businesses.isEmpty()) {
            Snackbar.make(binding.root, "No businesses found from your orders", Snackbar.LENGTH_SHORT).show()
            return
        }
        val options = listOf("All Businesses") + businesses
        AlertDialog.Builder(requireContext())
            .setTitle("Filter by Business")
            .setItems(options.toTypedArray()) { _, which ->
                if (which == 0) {
                    viewModel.selectBusiness(null)
                    binding.tvBusinessFilter.text = "All Businesses"
                } else {
                    val selected = businesses[which - 1]
                    viewModel.selectBusiness(selected)
                    binding.tvBusinessFilter.text = selected
                }
            }
            .show()
    }

    private fun showAddEntryDialog() {
        val businesses = viewModel.businesses.value ?: emptyList()
        if (businesses.isEmpty()) {
            Snackbar.make(binding.root, "No businesses found. Create an order first.", Snackbar.LENGTH_SHORT).show()
            return
        }

        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_business_ledger_entry, null)
        val spinnerBusiness = dialogView.findViewById<Spinner>(R.id.spinnerBusiness)
        val rbOwes          = dialogView.findViewById<RadioButton>(R.id.rbOwes)
        val rbSettled       = dialogView.findViewById<RadioButton>(R.id.rbSettled)
        val etAmount        = dialogView.findViewById<EditText>(R.id.etAmount)
        val etNotes         = dialogView.findViewById<EditText>(R.id.etNotes)
        val spinnerOrder    = dialogView.findViewById<Spinner>(R.id.spinnerOrder)
        val tvOrderLabel    = dialogView.findViewById<TextView>(R.id.tvOrderLabel)

        val bizAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, businesses)
        bizAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBusiness.adapter = bizAdapter

        // Pre-select current filter
        val current = binding.tvBusinessFilter.text.toString()
        val preIdx = businesses.indexOf(current)
        if (preIdx >= 0) spinnerBusiness.setSelection(preIdx)

        var selectedOrders = listOf<Order>()
        spinnerBusiness.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, v: View?, pos: Int, id: Long) {
                val biz = businesses[pos]
                selectedOrders = viewModel.getOrdersForBusiness(biz)
                if (selectedOrders.isNotEmpty()) {
                    tvOrderLabel.visibility = View.VISIBLE
                    spinnerOrder.visibility = View.VISIBLE
                    val orderLabels = listOf("None (no linked order)") +
                        selectedOrders.map { "Order #${it.orderId} — ₹${String.format("%.2f", it.grandTotal)}" }
                    val oAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, orderLabels)
                    oAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinnerOrder.adapter = oAdapter
                } else {
                    tvOrderLabel.visibility = View.GONE
                    spinnerOrder.visibility = View.GONE
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Add Ledger Entry")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val businessName = businesses[spinnerBusiness.selectedItemPosition]
                val type = if (rbOwes.isChecked) "owes" else "settled"
                val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
                val notes = etNotes.text.toString().trim()
                val orderPos = spinnerOrder.selectedItemPosition
                val linkedOrderId = if (selectedOrders.isNotEmpty() && orderPos > 0)
                    selectedOrders[orderPos - 1].id else ""

                if (amount <= 0) {
                    Snackbar.make(binding.root, "Enter a valid amount", Snackbar.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewModel.addEntry(businessName, type, amount, notes, linkedOrderId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
