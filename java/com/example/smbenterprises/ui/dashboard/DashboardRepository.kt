package com.example.smbenterprises.ui.dashboard

import com.example.smbenterprises.data.models.*
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await
import java.util.*

class DashboardRepository {

    private val ordersRef = FirebaseHelper.ordersRef

    private fun todayStart(): Timestamp {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return Timestamp(cal.time)
    }

    private fun weekStart(): Timestamp {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return Timestamp(cal.time)
    }

    private fun monthStart(): Timestamp {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return Timestamp(cal.time)
    }

    suspend fun getTodaySnapshot(): TodaySnapshot {
        return try {
            val start = todayStart()
            val docs = ordersRef.whereGreaterThanOrEqualTo("createdAt", start).get().await()
            val orders = docs.documents.mapNotNull { it.toObject(Order::class.java)?.copy(id = it.id) }

            val deliveredGst = orders.filter { it.status == "delivered" && it.isGst }
            val deliveredNoGst = orders.filter { it.status == "delivered" && !it.isGst }
            val cancelledGst = orders.filter { it.status == "cancelled" && it.isGst }
            val cancelledNoGst = orders.filter { it.status == "cancelled" && !it.isGst }

            TodaySnapshot(
                ordersToday = deliveredGst.size,
                revenueToday = deliveredGst.sumOf { it.totalAmount },
                gstToday = deliveredGst.sumOf { it.totalGst },
                totalRevenueToday = deliveredGst.sumOf { it.grandTotal },
                unitsSoldToday = deliveredGst.sumOf { order -> order.items.sumOf { it.boxes } },
                cancelledToday = cancelledGst.size,
                // No GST
                ordersTodayNoGst = deliveredNoGst.size,
                revenueTodayNoGst = deliveredNoGst.sumOf { it.totalAmount },
                unitsSoldTodayNoGst = deliveredNoGst.sumOf { order -> order.items.sumOf { it.boxes } },
                cancelledTodayNoGst = cancelledNoGst.size
            )
        } catch (e: Exception) { TodaySnapshot() }
    }

    suspend fun getPerformance(filter: String, customStart: Timestamp? = null, customEnd: Timestamp? = null): PerformanceData {
        return try {
            val start = when (filter) {
                "today" -> todayStart()
                "week" -> weekStart()
                "month" -> monthStart()
                "custom" -> customStart ?: todayStart()
                else -> todayStart()
            }
            var query = ordersRef
                .whereEqualTo("status", "delivered")
                .whereGreaterThanOrEqualTo("createdAt", start)
            if (filter == "custom" && customEnd != null) {
                query = ordersRef
                    .whereEqualTo("status", "delivered")
                    .whereGreaterThanOrEqualTo("createdAt", start)
                    .whereLessThanOrEqualTo("createdAt", customEnd)
            }
            val docs = query.get().await()
            val orders = docs.documents.mapNotNull { it.toObject(Order::class.java)?.copy(id = it.id) }

            val gstOrders = orders.filter { it.isGst }
            val noGstOrders = orders.filter { !it.isGst }

            val totalRevenue = gstOrders.sumOf { it.totalAmount }
            val totalOrders = gstOrders.size
            val noGstRevenue = noGstOrders.sumOf { it.totalAmount }
            val noGstCount = noGstOrders.size

            PerformanceData(
                totalOrders = totalOrders,
                totalRevenue = totalRevenue,
                totalGst = gstOrders.sumOf { it.totalGst },
                grandTotal = gstOrders.sumOf { it.grandTotal },
                avgOrderValue = if (totalOrders > 0) totalRevenue / totalOrders else 0.0,
                totalUnitsSold = gstOrders.sumOf { order -> order.items.sumOf { it.boxes } },
                // No GST
                totalOrdersNoGst = noGstCount,
                totalRevenueNoGst = noGstRevenue,
                avgOrderValueNoGst = if (noGstCount > 0) noGstRevenue / noGstCount else 0.0,
                totalUnitsSoldNoGst = noGstOrders.sumOf { order -> order.items.sumOf { it.boxes } }
            )
        } catch (e: Exception) { PerformanceData() }
    }

    suspend fun getSalesInsights(): SalesInsights {
        return try {
            val docs = ordersRef.whereEqualTo("status", "delivered")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get().await()
            val orders = docs.documents.mapNotNull { it.toObject(Order::class.java)?.copy(id = it.id) }
            val colorCount = mutableMapOf<String, Int>()
            orders.forEach { order -> order.items.forEach { item ->
                if (item.color.isNotBlank()) colorCount[item.color] = (colorCount[item.color] ?: 0) + item.boxes
            }}
            val salesMap = mutableMapOf<String, Double>()
            orders.forEach { order ->
                salesMap[order.salespersonName] = (salesMap[order.salespersonName] ?: 0.0) + order.grandTotal
            }
            SalesInsights(
                topProduct = "PVC Insulation Tape",
                topColor = colorCount.maxByOrNull { it.value }?.key ?: "-",
                topSalesperson = salesMap.maxByOrNull { it.value }?.key ?: "-",
                highestOrderValue = orders.maxByOrNull { it.grandTotal }?.grandTotal ?: 0.0,
                recentOrders = orders.take(5)
            )
        } catch (e: Exception) { SalesInsights() }
    }
}
