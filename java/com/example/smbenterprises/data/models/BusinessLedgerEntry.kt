package com.example.smbenterprises.data.models

import com.google.firebase.Timestamp

data class BusinessLedgerEntry(
    val id: String = "",
    val salespersonId: String = "",
    val businessName: String = "",
    val type: String = "owes",         // "owes" = business owes SP, "settled" = business paid
    val amount: Double = 0.0,
    val notes: String = "",
    val linkedOrderId: String = "",    // optional, linked order reference
    val createdAt: Timestamp? = null
)
