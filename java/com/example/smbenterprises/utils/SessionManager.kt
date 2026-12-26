package com.example.smbenterprises.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.smbenterprises.data.models.User
import com.google.firebase.auth.FirebaseAuth

object SessionManager {
    private const val PREF_NAME = "smb_session"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USERNAME = "username"
    private const val KEY_ROLE = "role"
    private const val KEY_PHONE = "phone"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    var currentUser: User? = null
        set(value) {
            field = value
            if (value != null) saveToPrefs(value)
            else clearPrefs()
        }

    val isAdmin: Boolean get() = currentUser?.role == "admin"
    val isSalesperson: Boolean get() = currentUser?.role == "salesperson"
    val userId: String get() = currentUser?.id ?: ""
    val userName: String get() = currentUser?.name ?: ""
    val username: String get() = currentUser?.username ?: ""
    val userPhone: String get() = currentUser?.phone ?: ""

    fun saveToPrefs(user: User) {
        prefs.edit()
            .putString(KEY_USER_ID, user.id)
            .putString(KEY_USER_NAME, user.name)
            .putString(KEY_USERNAME, user.username)
            .putString(KEY_ROLE, user.role)
            .putString(KEY_PHONE, user.phone)
            .apply()
    }

    fun getSavedUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun restoreFromPrefs(): User? {
        val id = prefs.getString(KEY_USER_ID, null) ?: return null
        return User(
            id = id,
            name = prefs.getString(KEY_USER_NAME, "") ?: "",
            username = prefs.getString(KEY_USERNAME, "") ?: "",
            role = prefs.getString(KEY_ROLE, "") ?: "",
            phone = prefs.getString(KEY_PHONE, "") ?: "",
            status = "approved"
        )
    }

    fun logout(context: Context) {
        FirebaseAuth.getInstance().signOut()
        currentUser = null
        clearPrefs()
    }

    // Alias for logout - used in salesperson section
    fun clear(context: Context? = null) {
        FirebaseAuth.getInstance().signOut()
        currentUser = null
        clearPrefs()
    }

    private fun clearPrefs() {
        if (::prefs.isInitialized) prefs.edit().clear().apply()
    }
}
