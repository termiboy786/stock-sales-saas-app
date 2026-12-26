package com.example.smbenterprises.data.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName

data class Order(
    val id: String = "",
    val orderId: String = "",
    val salespersonId: String = "",
    val salespersonName: String = "",
    val businessName: String = "",
    val contactPerson: String = "",
    val contactNumber: String = "",
    val status: String = "new",
    @get:PropertyName("isGst")
    @set:PropertyName("isGst")
    var isGst: Boolean = true,
    val items: List<OrderItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val totalGst: Double = 0.0,
    val grandTotal: Double = 0.0,
    val createdAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    val cancelledAt: Timestamp? = null,
    val cancelledBy: String = ""
)

data class OrderItem(
    val variantId: String = "",
    val productId: String = "",
    val productName: String = "",
    val color: String = "",
    val size: String = "",
    val boxes: Int = 0,
    val costPerBox: Double = 0.0,
    val gstPercent: Double = 0.0,
    val subtotalWithoutGst: Double = 0.0,
    val gstAmount: Double = 0.0,
    val totalWithGst: Double = 0.0
)
