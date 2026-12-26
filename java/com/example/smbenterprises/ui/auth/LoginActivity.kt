package com.example.smbenterprises.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.example.smbenterprises.R
import com.example.smbenterprises.databinding.ActivityLoginBinding
import com.example.smbenterprises.ui.AdminActivity
import com.example.smbenterprises.ui.salesperson.SalespersonActivity
import com.example.smbenterprises.utils.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val savedUser = SessionManager.restoreFromPrefs()
        if (savedUser != null) {
            SessionManager.currentUser = savedUser
            goToMain()
            return
        }

        observeState()

        binding.btnLogin.setOnClickListener {
            viewModel.login(
                binding.etUsername.text.toString(),
                binding.etPassword.text.toString()
            )
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun observeState() {
        viewModel.authState.observe(this) { state ->
            when (state) {
                is AuthState.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnLogin.isEnabled = false
                }
                is AuthState.LoginSuccess -> {
                    binding.progressBar.visibility = View.GONE
                    SessionManager.currentUser = state.user
                    goToMain()
                }
                is AuthState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG)
                        .setBackgroundTint(getColor(R.color.error))
                        .setTextColor(getColor(R.color.text_white))
                        .show()
                    viewModel.resetState()
                }
                else -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true
                }
            }
        }
    }

    private fun goToMain() {
        if (SessionManager.currentUser?.role == "admin") {
            startActivity(Intent(this, AdminActivity::class.java))
        } else {
            startActivity(Intent(this, SalespersonActivity::class.java))
        }
        finish()
    }
}