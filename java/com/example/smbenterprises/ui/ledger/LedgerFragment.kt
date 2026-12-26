package com.example.smbenterprises.ui.ledger

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.User
import com.example.smbenterprises.databinding.DialogAddLedgerEntryBinding
import com.example.smbenterprises.databinding.FragmentLedgerBinding
import com.example.smbenterprises.utils.FirebaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LedgerFragment : Fragment() {

    private var _binding: FragmentLedgerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: LedgerViewModel by viewModels()
    private lateinit var ledgerAdapter: LedgerAdapter

    private var salespersons = listOf<User>()
    private var selectedSalespersonId: String? = null
    private var selectedSalespersonName: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLedgerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        loadSalespersons()
        observeViewModel()

        binding.btnAddEntry.setOnClickListener { showAddEntryDialog() }
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadEntries(selectedSalespersonId)
        }
    }

    private fun setupRecyclerView() {
        ledgerAdapter = LedgerAdapter(emptyList()) { entry ->
            AlertDialog.Builder(requireContext())
                .setMessage("Delete this ledger entry?")
                .setPositiveButton("Delete") { _, _ -> viewModel.deleteEntry(entry.id, selectedSalespersonId) }
                .setNegativeButton("Cancel", null).show()
        }
        binding.rvLedger.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLedger.adapter = ledgerAdapter
    }

    private fun loadSalespersons() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val docs = FirebaseHelper.db.collection("users")
                    .whereEqualTo("role", "salesperson")
                    .whereEqualTo("status", "approved")
                    .get().await()
                salespersons = docs.documents.mapNotNull {
                    it.toObject(User::class.java)?.copy(id = it.id)
                }.sortedBy { it.createdAt }
                setupFilterSpinner()
            } catch (e: Exception) { }
            viewModel.loadEntries(null)
        }
    }

    private fun setupFilterSpinner() {
        binding.spinnerFilter.setOnClickListener {
            val names = listOf("All Salespersons") + salespersons.map { it.name }
            AlertDialog.Builder(requireContext())
                .setTitle("Filter by Salesperson")
                .setItems(names.toTypedArray()) { _, which ->
                    if (which == 0) {
                        selectedSalespersonId = null
                        selectedSalespersonName = null
                        binding.tvFilterLabel.text = "All Salespersons"
                    } else {
                        val sp = salespersons[which - 1]
                        selectedSalespersonId = sp.id
                        selectedSalespersonName = sp.name
                        binding.tvFilterLabel.text = sp.name
                    }
                    viewModel.loadEntries(selectedSalespersonId)
                }.show()
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) {
            binding.swipeRefresh.isRefreshing = it
        }
        viewModel.entries.observe(viewLifecycleOwner) { entries ->
            ledgerAdapter.updateData(entries)
            binding.tvNoEntries.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.balances.observe(viewLifecycleOwner) { balances ->
            if (selectedSalespersonId != null) {
                val balance = balances[selectedSalespersonId] ?: 0.0
                showBalanceCard(selectedSalespersonName ?: "", balance)
            } else {
                val total = balances.values.sum()
                showBalanceCard("Overall", total)
            }
        }
        viewModel.message.observe(viewLifecycleOwner) {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun showBalanceCard(name: String, balance: Double) {
        binding.tvBalanceLabel.text = "$name Balance"
        binding.tvBalanceAmount.text = "₹${String.format("%.2f", Math.abs(balance))}"
        if (balance > 0) {
            binding.tvBalanceStatus.text = "Outstanding (Owes)"
            binding.tvBalanceStatus.setTextColor(requireContext().getColor(R.color.error))
            binding.tvBalanceAmount.setTextColor(requireContext().getColor(R.color.error))
        } else if (balance < 0) {
            binding.tvBalanceStatus.text = "Overpaid"
            binding.tvBalanceStatus.setTextColor(requireContext().getColor(R.color.success))
            binding.tvBalanceAmount.setTextColor(requireContext().getColor(R.color.success))
        } else {
            binding.tvBalanceStatus.text = "Settled"
            binding.tvBalanceStatus.setTextColor(requireContext().getColor(R.color.text_secondary))
            binding.tvBalanceAmount.setTextColor(requireContext().getColor(R.color.text_secondary))
        }
    }

    private fun showAddEntryDialog() {
        if (salespersons.isEmpty()) {
            Snackbar.make(binding.root, "No approved salespersons found", Snackbar.LENGTH_SHORT).show()
            return
        }
        val dialogBinding = DialogAddLedgerEntryBinding.inflate(layoutInflater)

        val spNames = salespersons.map { it.name }
        val spAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, spNames)
        spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dialogBinding.spinnerSalesperson.adapter = spAdapter

        selectedSalespersonId?.let { id ->
            val idx = salespersons.indexOfFirst { it.id == id }
            if (idx >= 0) dialogBinding.spinnerSalesperson.setSelection(idx)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Add Ledger Entry")
            .setView(dialogBinding.root)
            .setPositiveButton("Add") { _, _ ->
                val idx = dialogBinding.spinnerSalesperson.selectedItemPosition
                val sp = salespersons[idx]
                val type = if (dialogBinding.rbDebit.isChecked) "debit" else "credit"
                val amount = dialogBinding.etAmount.text.toString().toDoubleOrNull() ?: 0.0
                val notes = dialogBinding.etNotes.text.toString().trim()
                if (amount > 0) {
                    selectedSalespersonId = sp.id
                    selectedSalespersonName = sp.name
                    binding.tvFilterLabel.text = sp.name
                    viewModel.addEntry(sp.id, sp.name, type, amount, notes, sp.id)
                } else {
                    Snackbar.make(binding.root, "Enter a valid amount", Snackbar.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
