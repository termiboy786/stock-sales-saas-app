package com.example.smbenterprises.data.models

import com.google.firebase.Timestamp

data class LedgerEntry(
    val id: String = "",
    val salespersonId: String = "",
    val salespersonName: String = "",
    val type: String = "debit",   // "debit" or "credit"
    val amount: Double = 0.0,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val createdBy: String = "admin"
)
