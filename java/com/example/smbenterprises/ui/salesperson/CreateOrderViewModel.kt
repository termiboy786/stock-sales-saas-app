package com.example.smbenterprises.ui.salesperson

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.*
import com.example.smbenterprises.utils.FirebaseHelper
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class CreateOrderViewModel : ViewModel() {

    private val db = FirebaseHelper.db
    private val productsRef = db.collection("products")
    private val variantsRef = db.collection("variants")
    private val ordersRef = db.collection("orders")
    private val stockLogRef = db.collection("stockLog")
    private val countersRef = db.collection("counters")

    private val _products = MutableLiveData<List<Product>>()
    val products: LiveData<List<Product>> = _products

    private val _variants = MutableLiveData<List<Variant>>()
    val variants: LiveData<List<Variant>> = _variants

    private val _cartItems = MutableLiveData<MutableList<OrderItem>>(mutableListOf())
    val cartItems: LiveData<MutableList<OrderItem>> = _cartItems

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _orderPlaced = MutableLiveData<Boolean>(false)
    val orderPlaced: LiveData<Boolean> = _orderPlaced

    val isGst = MutableLiveData<Boolean>(true)

    private var selectedProduct: Product? = null
    private var selectedVariant: Variant? = null
    // Track variant IDs in cart for merging
    private val cartVariantMap = mutableMapOf<String, Int>()

    fun setGst(value: Boolean) { isGst.value = value }

    fun loadProducts() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docs = productsRef.get().await()
                _products.value = docs.documents.mapNotNull { it.toObject(Product::class.java)?.copy(id = it.id) }
            } catch (e: Exception) { _message.value = "Failed to load products" }
            _isLoading.value = false
        }
    }

    fun selectProduct(product: Product) {
        selectedProduct = product
        selectedVariant = null
        viewModelScope.launch {
            try {
                val docs = variantsRef.whereEqualTo("productId", product.id)
                    .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.ASCENDING).get().await()
                _variants.value = docs.documents.mapNotNull { it.toObject(Variant::class.java)?.copy(id = it.id) }
            } catch (e: Exception) { _variants.value = emptyList() }
        }
    }

    fun selectVariant(variant: Variant) { selectedVariant = variant }
    fun clearVariants() { _variants.value = emptyList(); selectedVariant = null; selectedProduct = null }
    fun clearSelectedVariant() { selectedVariant = null }

    fun addToCart(qty: Int): String? {
        val product = selectedProduct ?: return "Select a product"
        val gst = isGst.value ?: true

        // Handle non-variant products directly using product fields
        if (!product.hasVariants) {
            if (qty > product.stockBoxes) return "Only ${product.stockBoxes} boxes available"
            val costPerBox = product.costPerBoxWithoutGst
            val gstPercent = if (gst) product.gstPercent else 0.0
            val subtotal = costPerBox * qty
            val gstAmount = subtotal * gstPercent / 100
            val total = subtotal + gstAmount

            val currentCart = _cartItems.value ?: mutableListOf()
            val existingIndex = currentCart.indexOfFirst { it.productId == product.id && it.variantId.isEmpty() }
            if (existingIndex >= 0) {
                val existing = currentCart[existingIndex]
                val newQty = existing.boxes + qty
                if (newQty > product.stockBoxes) return "Total would exceed stock (${product.stockBoxes} boxes)"
                val newSubtotal = costPerBox * newQty
                val newGst = newSubtotal * gstPercent / 100
                currentCart[existingIndex] = existing.copy(
                    boxes = newQty,
                    subtotalWithoutGst = newSubtotal,
                    gstAmount = newGst,
                    totalWithGst = newSubtotal + newGst
                )
            } else {
                currentCart.add(OrderItem(
                    variantId = "",
                    productId = product.id,
                    productName = product.name,
                    color = "-",
                    size = "-",
                    boxes = qty,
                    costPerBox = costPerBox,
                    gstPercent = gstPercent,
                    subtotalWithoutGst = subtotal,
                    gstAmount = gstAmount,
                    totalWithGst = total
                ))
            }
            _cartItems.value = currentCart
            return null
        }

        // Variant product
        val variant = selectedVariant ?: return "Select a variant"
        if (qty > variant.stockBoxes) return "Only ${variant.stockBoxes} boxes available"

        val costPerBox = variant.costPerBoxWithoutGst
        val gstPercent = if (gst) variant.gstPercent else 0.0
        val subtotal = costPerBox * qty
        val gstAmount = subtotal * gstPercent / 100
        val total = subtotal + gstAmount

        val currentCart = _cartItems.value ?: mutableListOf()

        // Merge if same variant already in cart
        val existingIndex = currentCart.indexOfFirst { it.variantId == variant.id }
        if (existingIndex >= 0) {
            val existing = currentCart[existingIndex]
            val newQty = existing.boxes + qty
            if (newQty > variant.stockBoxes) return "Total would exceed stock (${variant.stockBoxes} boxes)"
            val newSubtotal = costPerBox * newQty
            val newGst = newSubtotal * gstPercent / 100
            currentCart[existingIndex] = existing.copy(
                boxes = newQty,
                subtotalWithoutGst = newSubtotal,
                gstAmount = newGst,
                totalWithGst = newSubtotal + newGst
            )
        } else {
            currentCart.add(OrderItem(
                variantId = variant.id,
                productId = product.id,
                productName = product.name,
                color = variant.color,
                size = variant.size,
                boxes = qty,
                costPerBox = costPerBox,
                gstPercent = gstPercent,
                subtotalWithoutGst = subtotal,
                gstAmount = gstAmount,
                totalWithGst = total
            ))
        }
        _cartItems.value = currentCart
        return null
    }

    fun removeFromCart(item: OrderItem) {
        val currentCart = _cartItems.value ?: return
        currentCart.remove(item)
        _cartItems.value = currentCart
    }

    fun placeOrder(businessName: String, contactPerson: String, contactNumber: String, salespersonId: String, salespersonName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val items = _cartItems.value ?: return@launch
                val gst = isGst.value ?: true
                val totalAmount = items.sumOf { it.subtotalWithoutGst }
                val totalGst = items.sumOf { it.gstAmount }
                val grandTotal = totalAmount + totalGst
                val orderId = generateOrderId()

                val order = Order(
                    orderId = orderId,
                    salespersonId = salespersonId,
                    salespersonName = salespersonName,
                    businessName = businessName,
                    contactPerson = contactPerson,
                    contactNumber = contactNumber,
                    status = "new",
                    isGst = gst,
                    items = items,
                    totalAmount = totalAmount,
                    totalGst = totalGst,
                    grandTotal = grandTotal,
                    createdAt = Timestamp.now()
                )

                ordersRef.add(order).await()

                // Deduct stock per item + create stock log
                for (item in items) {
                    if (item.variantId.isEmpty()) {
                        // Non-variant product — deduct from products collection
                        val productDoc = productsRef.document(item.productId).get().await()
                        val currentStock = productDoc.getLong("stockBoxes")?.toInt() ?: 0
                        val newStock = currentStock - item.boxes
                        val costPerBox = productDoc.getDouble("costPerBoxWithoutGst") ?: 0.0
                        val costWithGst = productDoc.getDouble("costPerBoxWithGst") ?: 0.0
                        productsRef.document(item.productId).update(mapOf(
                            "stockBoxes" to newStock,
                            "totalValueWithoutGst" to costPerBox * newStock,
                            "totalValueWithGst" to costWithGst * newStock
                        )).await()
                        stockLogRef.add(hashMapOf(
                            "productId" to item.productId,
                            "productName" to item.productName,
                            "variantId" to "",
                            "variantLabel" to "Single",
                            "oldStockBoxes" to currentStock,
                            "newStockBoxes" to newStock,
                            "differenceBoxes" to -item.boxes,
                            "action" to "Order Placed",
                            "referenceOrderId" to orderId,
                            "adminName" to salespersonName,
                            "timestamp" to Timestamp.now()
                        )).await()
                    } else {
                        // Variant product — deduct from variants collection
                        val variantDoc = variantsRef.document(item.variantId).get().await()
                        val currentStock = variantDoc.getLong("stockBoxes")?.toInt() ?: 0
                        val newStock = currentStock - item.boxes
                        val costPerBox = variantDoc.getDouble("costPerBoxWithoutGst") ?: 0.0
                        val costWithGst = variantDoc.getDouble("costPerBoxWithGst") ?: 0.0
                        variantsRef.document(item.variantId).update(mapOf(
                            "stockBoxes" to newStock,
                            "totalValueWithoutGst" to costPerBox * newStock,
                            "totalValueWithGst" to costWithGst * newStock
                        )).await()
                        stockLogRef.add(hashMapOf(
                            "productId" to item.productId,
                            "productName" to item.productName,
                            "variantId" to item.variantId,
                            "variantLabel" to "${item.color} / ${item.size}",
                            "oldStockBoxes" to currentStock,
                            "newStockBoxes" to newStock,
                            "differenceBoxes" to -item.boxes,
                            "action" to "Order Placed",
                            "referenceOrderId" to orderId,
                            "adminName" to salespersonName,
                            "timestamp" to Timestamp.now()
                        )).await()
                    }
                }

                _cartItems.value = mutableListOf()
                _orderPlaced.value = true
            } catch (e: Exception) {
                _message.value = "Failed to place order: ${e.message}"
            }
            _isLoading.value = false
        }
    }

    private suspend fun generateOrderId(): String {
        val yearStr = SimpleDateFormat("yy", Locale.getDefault()).format(Date())
        val counterDoc = countersRef.document("orders").get().await()
        val lastYear = counterDoc.getString("year") ?: yearStr
        val lastCount = counterDoc.getLong("count")?.toInt() ?: 0
        val newCount = if (lastYear == yearStr) lastCount + 1 else 1
        countersRef.document("orders").set(mapOf("year" to yearStr, "count" to newCount)).await()
        return "$yearStr-ORD${String.format("%04d", newCount)}"
    }
}
