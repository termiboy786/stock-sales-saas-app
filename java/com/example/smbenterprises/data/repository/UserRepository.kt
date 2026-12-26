package com.example.smbenterprises.data.repository

import com.google.firebase.Timestamp
import com.example.smbenterprises.data.models.User
import com.example.smbenterprises.utils.FirebaseHelper
import kotlinx.coroutines.tasks.await

class UserRepository {

    private val usersRef = FirebaseHelper.usersRef
    private val auth = FirebaseHelper.auth

    suspend fun registerUser(name: String, username: String, phone: String, password: String): Result<String> {
        return try {
            val existing = usersRef.whereEqualTo("username", username).get().await()
            if (!existing.isEmpty) return Result.failure(Exception("Username already taken"))

            val authResult = auth.createUserWithEmailAndPassword("$username@smbapp.com", password).await()
            val uid = authResult.user?.uid ?: throw Exception("Auth failed")

            val user = User(
                id = uid,
                name = name,
                username = username,
                phone = phone,
                role = "salesperson",
                status = "pending",
                createdAt = Timestamp.now()
            )
            usersRef.document(uid).set(user).await()
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginUser(username: String, password: String): Result<User> {
        return try {
            val email = "$username@smbapp.com"
            auth.signInWithEmailAndPassword(email, password).await()
            val uid = auth.currentUser?.uid ?: throw Exception("Login failed")

            val userDoc = usersRef.document(uid).get().await()

            // User deleted from Firestore but still exists in Firebase Auth
            if (!userDoc.exists()) {
                auth.signOut()
                throw Exception("No account found with this username")
            }

            val user = userDoc.toObject(User::class.java)?.copy(id = uid)
                ?: throw Exception("No account found with this username")

            // Show specific messages based on status
            when (user.status) {
                "deactivated" -> {
                    auth.signOut()
                    throw Exception("Your account has been deactivated. Please contact admin.")
                }
                "pending" -> {
                    auth.signOut()
                    throw Exception("Your account is pending approval. Please wait for admin approval.")
                }
                "rejected" -> {
                    auth.signOut()
                    throw Exception("Your account registration was rejected. Please contact admin.")
                }
                "approved" -> {
                    usersRef.document(uid).update("lastLogin", Timestamp.now()).await()
                    Result.success(user)
                }
                else -> {
                    auth.signOut()
                    throw Exception("Account status unknown. Please contact admin.")
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCurrentUserData(uid: String): User? {
        return try {
            val doc = usersRef.document(uid).get().await()
            doc.toObject(User::class.java)?.copy(id = uid)
        } catch (e: Exception) { null }
    }
}
