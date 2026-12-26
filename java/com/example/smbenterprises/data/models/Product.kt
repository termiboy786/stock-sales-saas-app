package com.example.smbenterprises.data.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName

data class Product(
    val id: String = "",
    val name: String = "",
    val piecesPerBox: Int = 0,
    val gstPercent: Double = 0.0,
    val hasVariants: Boolean = true,
    val costPerBoxWithoutGst: Double = 0.0,
    val costPerBoxWithGst: Double = 0.0,
    val stockBoxes: Int = 0,
    val totalValueWithoutGst: Double = 0.0,
    val totalValueWithGst: Double = 0.0,
    val createdAt: Timestamp? = null,
    val createdBy: String = ""
) {
    val totalStock: Int get() = stockBoxes // for no-variant products
}

data class Variant(
    val id: String = "",
    val productId: String = "",
    val color: String = "",
    val size: String = "",
    val gstPercent: Double = 0.0,
    val costPerBoxWithoutGst: Double = 0.0,
    val costPerBoxWithGst: Double = 0.0,
    val totalValueWithoutGst: Double = 0.0,
    val totalValueWithGst: Double = 0.0,
    @get:PropertyName("stockBoxes") @set:PropertyName("stockBoxes")
    var stockBoxes: Int = 0,
    val createdAt: Timestamp? = null
) {
    fun stockPcs(piecesPerBox: Int) = stockBoxes * piecesPerBox
    fun inventoryValue() = totalValueWithoutGst
}

data class StockLogEntry(
    val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val variantId: String = "",
    val variantLabel: String = "",
    val oldStockBoxes: Int = 0,
    val newStockBoxes: Int = 0,
    val differenceBoxes: Int = 0,
    val action: String = "",
    val referenceOrderId: String = "",
    val adminName: String = "",
    val timestamp: Timestamp? = null
)