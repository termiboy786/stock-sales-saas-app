package com.example.smbenterprises.data.models

data class TodaySnapshot(
    val ordersToday: Int = 0,
    val revenueToday: Double = 0.0,
    val gstToday: Double = 0.0,
    val totalRevenueToday: Double = 0.0,
    val unitsSoldToday: Int = 0,
    val cancelledToday: Int = 0,
    // Without GST
    val ordersTodayNoGst: Int = 0,
    val revenueTodayNoGst: Double = 0.0,
    val unitsSoldTodayNoGst: Int = 0,
    val cancelledTodayNoGst: Int = 0
)

data class PerformanceData(
    val totalOrders: Int = 0,
    val totalRevenue: Double = 0.0,
    val totalGst: Double = 0.0,
    val grandTotal: Double = 0.0,
    val avgOrderValue: Double = 0.0,
    val totalUnitsSold: Int = 0,
    // Without GST
    val totalOrdersNoGst: Int = 0,
    val totalRevenueNoGst: Double = 0.0,
    val avgOrderValueNoGst: Double = 0.0,
    val totalUnitsSoldNoGst: Int = 0
)

data class SalesInsights(
    val topProduct: String = "-",
    val topColor: String = "-",
    val topSalesperson: String = "-",
    val highestOrderValue: Double = 0.0,
    val recentOrders: List<Order> = emptyList()
)
