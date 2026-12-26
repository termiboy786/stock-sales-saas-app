package com.example.smbenterprises.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.User
import com.example.smbenterprises.data.repository.UserRepository
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class LoginSuccess(val user: User) : AuthState()
    data class RegisterSuccess(val message: String) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel : ViewModel() {

    private val userRepo = UserRepository()

    private val _authState = MutableLiveData<AuthState>(AuthState.Idle)
    val authState: LiveData<AuthState> = _authState

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Please fill all fields")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = userRepo.loginUser(username.trim(), password.trim())
            _authState.value = result.fold(
                onSuccess = { AuthState.LoginSuccess(it) },
                onFailure = { AuthState.Error(it.message ?: "Login failed") }
            )
        }
    }

    fun register(name: String, username: String, phone: String, password: String, confirmPassword: String) {
        when {
            name.isBlank() || username.isBlank() || phone.isBlank() || password.isBlank() ->
                _authState.value = AuthState.Error("Please fill all fields")
            phone.length != 10 ->
                _authState.value = AuthState.Error("Phone must be 10 digits")
            password != confirmPassword ->
                _authState.value = AuthState.Error("Passwords do not match")
            password.length < 6 ->
                _authState.value = AuthState.Error("Password must be at least 6 characters")
            else -> viewModelScope.launch {
                _authState.value = AuthState.Loading
                val result = userRepo.registerUser(name.trim(), username.trim(), phone.trim(), password)
                _authState.value = result.fold(
                    onSuccess = { AuthState.RegisterSuccess("Registration submitted! Wait for Admin approval.") },
                    onFailure = { AuthState.Error(it.message ?: "Registration failed") }
                )
            }
        }
    }

    fun resetState() {
        _authState.value = AuthState.Idle
    }
}
