package com.example.smbenterprises.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.smbenterprises.R
import com.example.smbenterprises.databinding.ActivityAdminBinding
import com.example.smbenterprises.ui.auth.LoginActivity
import com.example.smbenterprises.ui.dashboard.DashboardFragment
import com.example.smbenterprises.utils.SessionManager
import com.google.android.material.tabs.TabLayout
import com.example.smbenterprises.ui.users.UsersFragment
import com.example.smbenterprises.ui.products.ProductsFragment
import com.example.smbenterprises.ui.orders.OrdersFragment
import com.example.smbenterprises.ui.ledger.LedgerFragment
import com.example.smbenterprises.ui.orders.OrdersLandingFragment

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTabs()
        loadFragment(DashboardFragment())

        binding.tvAdminName.text = SessionManager.userName

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation()
        }
    }

    private fun setupTabs() {
        val tabs = listOf("Overview", "Users", "Products", "Orders", "Ledger", "Stock Log")
        tabs.forEach { binding.tabLayout.addTab(binding.tabLayout.newTab().setText(it)) }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val fragment: Fragment = when (tab.position) {
                    0 -> DashboardFragment()
                    1 -> UsersFragment()
                    2 -> ProductsFragment()
                    3 -> OrdersLandingFragment()
                    4 -> LedgerFragment()
                    // Others will be added later
                    else -> DashboardFragment()
                }
                loadFragment(fragment)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Logout") { _, _ ->
                SessionManager.logout(this)
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
