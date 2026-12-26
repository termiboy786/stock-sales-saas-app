package com.example.smbenterprises.utils

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseHelper {
    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val usersRef get() = db.collection("users")
    val productsRef get() = db.collection("products")
    val variantsRef get() = db.collection("variants")
    val ordersRef get() = db.collection("orders")
    val stockLogsRef get() = db.collection("stock_logs")

    fun orderItemsRef(orderId: String) = ordersRef.document(orderId).collection("order_items")

    val currentUser get() = auth.currentUser
    val currentUserId get() = auth.currentUser?.uid ?: ""
}
