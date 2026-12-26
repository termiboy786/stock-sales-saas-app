package com.example.smbenterprises.ui.salesperson

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayout
import com.example.smbenterprises.R
import com.example.smbenterprises.databinding.ActivitySalespersonBinding
import com.example.smbenterprises.ui.auth.LoginActivity
import com.example.smbenterprises.utils.FirebaseHelper
import com.example.smbenterprises.utils.SessionManager
import com.google.firebase.firestore.ListenerRegistration

class SalespersonActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySalespersonBinding
    private var userStatusListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySalespersonBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvUserName.text = SessionManager.userName
        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    stopUserStatusListener()
                    SessionManager.clear(this)
                    startActivity(Intent(this, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        setupTabs()
        startUserStatusListener()
    }

    private fun startUserStatusListener() {
        val userId = SessionManager.userId
        if (userId.isBlank()) { forceLogout(); return }

        userStatusListener = FirebaseHelper.usersRef.document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                if (snapshot == null || !snapshot.exists()) {
                    forceLogout()
                    return@addSnapshotListener
                }

                val status = snapshot.getString("status") ?: ""
                if (status == "deactivated" || status == "rejected" || status == "pending") {
                    forceLogout()
                }
            }
    }

    private fun stopUserStatusListener() {
        userStatusListener?.remove()
        userStatusListener = null
    }

    private fun forceLogout() {
        stopUserStatusListener()
        SessionManager.clear(this)
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopUserStatusListener()
    }

    private fun setupTabs() {
        // 4 tabs now: Profile, Products, Orders, Ledger
        listOf("Profile", "Products", "Orders", "Ledger").forEach {
            binding.tabLayout.addTab(binding.tabLayout.newTab().setText(it))
        }
        loadFragment(SpProfileFragment())

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val fragment: Fragment = when (tab.position) {
                    0 -> SpProfileFragment()
                    1 -> SpProductsFragment()
                    2 -> SpOrdersFragment()
                    3 -> SpBusinessLedgerFragment()   // ← new Ledger tab
                    else -> SpProfileFragment()
                }
                loadFragment(fragment)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.spFragmentContainer, fragment)
            .commit()
    }
}
