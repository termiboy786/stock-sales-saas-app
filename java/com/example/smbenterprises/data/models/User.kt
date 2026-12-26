package com.example.smbenterprises.data.models

import com.google.firebase.Timestamp

data class User(
    val id: String = "",
    val name: String = "",
    val username: String = "",
    val phone: String = "",
    val role: String = "salesperson",
    val status: String = "pending",
    val createdAt: Timestamp? = null,
    val approvedBy: String = "",
    val lastLogin: Timestamp? = null,
    val totalOrders: Int = 0,
    val totalSales: Double = 0.0
)
