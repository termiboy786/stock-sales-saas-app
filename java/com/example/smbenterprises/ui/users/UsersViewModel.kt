package com.example.smbenterprises.ui.users

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.User
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.smbenterprises.utils.SessionManager

class UsersViewModel : ViewModel() {

    private val usersRef = FirebaseHelper.usersRef
    private val ordersRef = FirebaseHelper.ordersRef

    private val _users = MutableLiveData<List<User>>()
    val users: LiveData<List<User>> = _users

    private val _filteredUsers = MutableLiveData<List<User>>()
    val filteredUsers: LiveData<List<User>> = _filteredUsers

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private var sortByOrders = false
    private var searchQuery = ""

    init { loadUsers() }

    fun loadUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docs = usersRef
                    .whereEqualTo("role", "salesperson")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .get().await()
                val list = docs.documents.mapNotNull {
                    it.toObject(User::class.java)?.copy(id = it.id)
                }
                _users.value = list
                applyFilter()
            } catch (e: Exception) {
                _message.value = "Failed to load users"
            }
            _isLoading.value = false
        }
    }

    fun search(query: String) {
        searchQuery = query
        applyFilter()
    }

    fun toggleSortByOrders() {
        sortByOrders = !sortByOrders
        applyFilter()
    }

    private fun statusOrder(status: String): Int = when (status) {
        "pending" -> 0
        "approved" -> 1
        "deactivated" -> 2
        "rejected" -> 3
        else -> 4
    }

    private fun applyFilter() {
        var list = _users.value ?: return
        if (searchQuery.isNotBlank()) {
            list = list.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                        it.username.contains(searchQuery, ignoreCase = true)
            }
        }
        list = if (sortByOrders) {
            list.sortedByDescending { it.totalOrders }
        } else {
            list.sortedWith(compareBy({ statusOrder(it.status) }, { it.createdAt }))
        }
        _filteredUsers.value = list
    }

    fun approveUser(userId: String) {
        viewModelScope.launch {
            try {
                usersRef.document(userId).update(
                    mapOf("status" to "approved", "approvedBy" to SessionManager.userName)
                ).await()
                _message.value = "User approved"
                loadUsers()
            } catch (e: Exception) {
                _message.value = "Failed to approve user"
            }
        }
    }

    fun rejectUser(userId: String) {
        viewModelScope.launch {
            try {
                usersRef.document(userId).update("status", "rejected").await()
                _message.value = "User rejected"
                loadUsers()
            } catch (e: Exception) {
                _message.value = "Failed to reject user"
            }
        }
    }

    fun deactivateUser(userId: String) {
        viewModelScope.launch {
            try {
                usersRef.document(userId).update("status", "deactivated").await()
                _message.value = "User deactivated"
                loadUsers()
            } catch (e: Exception) {
                _message.value = "Failed to deactivate user"
            }
        }
    }

    fun activateUser(userId: String) {
        viewModelScope.launch {
            try {
                usersRef.document(userId).update("status", "approved").await()
                _message.value = "User activated"
                loadUsers()
            } catch (e: Exception) {
                _message.value = "Failed to activate user"
            }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Check order history
                val orders = ordersRef.whereEqualTo("salespersonId", userId).get().await()
                if (!orders.isEmpty) {
                    _message.value = "Cannot delete: user has order history"
                    _isLoading.value = false
                    return@launch
                }

                // Delete user document
                usersRef.document(userId).delete().await()

                // Delete all ledger entries for this user
                val ledgerDocs = FirebaseHelper.db.collection("ledger")
                    .whereEqualTo("salespersonId", userId)
                    .get().await()
                for (doc in ledgerDocs.documents) {
                    doc.reference.delete().await()
                }

                _message.value = "User and ledger entries deleted"
                loadUsers()
            } catch (e: Exception) {
                _message.value = "Error: ${e.message}"
            }
            _isLoading.value = false
        }
    }

    fun canDelete(user: User) = user.totalOrders == 0
}