package com.example.smbenterprises.ui.users

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.R
import com.example.smbenterprises.data.models.User
import com.example.smbenterprises.databinding.FragmentUsersBinding

class UsersFragment : Fragment() {

    private var _binding: FragmentUsersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: UsersViewModel by viewModels()
    private lateinit var adapter: UsersAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupSearch()
        setupSortButton()
        observeViewModel()
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadUsers() }
    }

    private fun setupRecyclerView() {
        adapter = UsersAdapter(
            users = emptyList(),
            onApprove = { user -> confirmAction("Approve ${user.name}?") { viewModel.approveUser(user.id) } },
            onReject = { user -> confirmAction("Reject ${user.name}?") { viewModel.rejectUser(user.id) } },
            onDeactivate = { user -> confirmAction("Deactivate ${user.name}?") { viewModel.deactivateUser(user.id) } },
            onActivate = { user -> confirmAction("Activate ${user.name}?") { viewModel.activateUser(user.id) } },
            onDelete = { user -> confirmAction("Permanently delete ${user.name}? This cannot be undone.") { viewModel.deleteUser(user.id) } },
            onViewOrders = { user -> openUserOrders(user) },
            onViewSales = { user -> openUserSales(user) }
        )
        binding.rvUsers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@UsersFragment.adapter
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener { viewModel.search(it.toString()) }
    }

    private fun setupSortButton() {
        binding.btnSortOrders.setOnClickListener {
            viewModel.toggleSortByOrders()
            binding.btnSortOrders.text = if (binding.btnSortOrders.text == "Sort: Orders ↑") "Sort: Orders ↓" else "Sort: Orders ↑"
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) {
            binding.swipeRefresh.isRefreshing = it
        }

        viewModel.filteredUsers.observe(viewLifecycleOwner) { users ->
            adapter.updateData(users)
            binding.tvEmpty.visibility = if (users.isEmpty()) View.VISIBLE else View.GONE

            // Pending count badge
            val pendingCount = users.count { it.status == "pending" }
            binding.tvPendingBadge.visibility = if (pendingCount > 0) View.VISIBLE else View.GONE
            binding.tvPendingBadge.text = "$pendingCount pending"
        }

        viewModel.message.observe(viewLifecycleOwner) { msg ->
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun confirmAction(message: String, action: () -> Unit) {
        AlertDialog.Builder(requireContext())
            .setMessage(message)
            .setPositiveButton("Yes") { _, _ -> action() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openUserOrders(user: User) {
        val intent = Intent(requireContext(), UserOrdersActivity::class.java)
        intent.putExtra("userId", user.id)
        intent.putExtra("userName", user.name)
        startActivity(intent)
    }

    private fun openUserSales(user: User) {
        val intent = Intent(requireContext(), UserSalesActivity::class.java)
        intent.putExtra("userId", user.id)
        intent.putExtra("userName", user.name)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
