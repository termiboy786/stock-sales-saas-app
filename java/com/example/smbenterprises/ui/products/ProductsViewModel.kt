package com.example.smbenterprises.ui.products

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smbenterprises.data.models.Product
import com.example.smbenterprises.data.models.Variant
import com.example.smbenterprises.utils.FirebaseHelper
import com.example.smbenterprises.utils.SessionManager
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProductsViewModel : ViewModel() {

    private val db = FirebaseHelper.db
    private val productsRef = db.collection("products")
    private val variantsRef = db.collection("variants")
    private val stockLogRef = db.collection("stockLog")

    private val _products = MutableLiveData<List<Product>>()
    val products: LiveData<List<Product>> = _products

    private val _variants = MutableLiveData<List<Variant>>()
    val variants: LiveData<List<Variant>> = _variants

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _inventoryValues = MutableLiveData<Map<String, Double>>()
    val inventoryValues: LiveData<Map<String, Double>> = _inventoryValues

    init { loadProducts() }

    fun loadProducts() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docs = productsRef.orderBy("createdAt").get().await()
                val list = docs.documents.mapNotNull {
                    it.toObject(Product::class.java)?.copy(id = it.id)
                }
                _products.value = list
                loadAllInventoryValues(list)
            } catch (e: Exception) {
                _message.value = "Failed to load products"
            }
            _isLoading.value = false
        }
    }

    private suspend fun loadAllInventoryValues(products: List<Product>) {
        val map = mutableMapOf<String, Double>()
        for (product in products) {
            try {
                if (product.hasVariants) {
                    val vDocs = variantsRef.whereEqualTo("productId", product.id).get().await()
                    val variants = vDocs.documents.mapNotNull {
                        it.toObject(Variant::class.java)?.copy(id = it.id)
                    }
                    map[product.id] = variants.sumOf { it.totalValueWithoutGst }
                } else {
                    map[product.id] = product.totalValueWithoutGst
                }
            } catch (_: Exception) {}
        }
        _inventoryValues.value = map
    }

    fun loadVariants(productId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docs = variantsRef.whereEqualTo("productId", productId).orderBy("createdAt").get().await()
                val list = docs.documents.mapNotNull {
                    it.toObject(Variant::class.java)?.copy(id = it.id)
                }
                _variants.value = list
            } catch (e: Exception) {
                _message.value = "Failed to load variants"
            }
            _isLoading.value = false
        }
    }

    fun addProduct(name: String, piecesPerBox: Int, gstPercent: Double, hasVariants: Boolean,
                   costPerBox: Double = 0.0, initialStock: Int = 0) {
        viewModelScope.launch {
            try {
                val costWithGst = costPerBox * (1 + gstPercent / 100)
                val totalWithout = costPerBox * initialStock
                val totalWithGst = costWithGst * initialStock
                val data = hashMapOf(
                    "name" to name,
                    "piecesPerBox" to piecesPerBox,
                    "gstPercent" to gstPercent,
                    "hasVariants" to hasVariants,
                    "costPerBoxWithoutGst" to costPerBox,
                    "costPerBoxWithGst" to costWithGst,
                    "stockBoxes" to initialStock,
                    "totalValueWithoutGst" to totalWithout,
                    "totalValueWithGst" to totalWithGst,
                    "createdAt" to Timestamp.now(),
                    "createdBy" to SessionManager.userName
                )
                val ref = productsRef.add(data).await()
                if (!hasVariants && initialStock > 0) {
                    logStock(ref.id, name, ref.id, "Single", 0, initialStock, initialStock)
                }
                _message.value = "Product added"
                loadProducts()
            } catch (e: Exception) {
                _message.value = "Failed to add product"
            }
        }
    }

    fun updateProduct(productId: String, name: String, piecesPerBox: Int, gstPercent: Double) {
        viewModelScope.launch {
            try {
                productsRef.document(productId).update(
                    mapOf("name" to name, "piecesPerBox" to piecesPerBox, "gstPercent" to gstPercent)
                ).await()
                _message.value = "Product updated"
                loadProducts()
            } catch (e: Exception) {
                _message.value = "Failed to update product"
            }
        }
    }

    fun updateNoVariantStock(product: Product, changeBoxes: Int) {
        viewModelScope.launch {
            try {
                val oldBoxes = product.stockBoxes
                val newBoxes = (oldBoxes + changeBoxes).coerceAtLeast(0)
                val costWithGst = product.costPerBoxWithoutGst * (1 + product.gstPercent / 100)
                val totalWithout = product.costPerBoxWithoutGst * newBoxes
                val totalWithGst = costWithGst * newBoxes
                productsRef.document(product.id).update(mapOf(
                    "stockBoxes" to newBoxes,
                    "totalValueWithoutGst" to totalWithout,
                    "totalValueWithGst" to totalWithGst
                )).await()
                logStock(product.id, product.name, product.id, "Single", oldBoxes, newBoxes, changeBoxes)
                _message.value = "Stock updated"
                loadProducts()
            } catch (e: Exception) {
                _message.value = "Failed to update stock"
            }
        }
    }

    fun updateNoVariantCost(product: Product, newCostPerBox: Double) {
        viewModelScope.launch {
            try {
                val costWithGst = newCostPerBox * (1 + product.gstPercent / 100)
                val totalWithout = newCostPerBox * product.stockBoxes
                val totalWithGst = costWithGst * product.stockBoxes
                productsRef.document(product.id).update(mapOf(
                    "costPerBoxWithoutGst" to newCostPerBox,
                    "costPerBoxWithGst" to costWithGst,
                    "totalValueWithoutGst" to totalWithout,
                    "totalValueWithGst" to totalWithGst
                )).await()
                _message.value = "Cost updated"
                loadProducts()
            } catch (e: Exception) {
                _message.value = "Failed to update cost"
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            try {
                val orders = db.collection("orders").whereEqualTo("productId", productId).get().await()
                if (!orders.isEmpty) { _message.value = "Cannot delete: product has order history"; return@launch }
                val vDocs = variantsRef.whereEqualTo("productId", productId).get().await()
                for (doc in vDocs.documents) doc.reference.delete().await()
                productsRef.document(productId).delete().await()
                _message.value = "Product deleted"
                loadProducts()
            } catch (e: Exception) { _message.value = "Failed to delete product" }
        }
    }

    fun addVariant(productId: String, productName: String, color: String, size: String,
                   costPerBox: Double, initialStockBoxes: Int, gstPercent: Double) {
        viewModelScope.launch {
            try {
                val costWithGst = costPerBox * (1 + gstPercent / 100)
                val totalWithout = costPerBox * initialStockBoxes
                val totalWithGst = costWithGst * initialStockBoxes
                val variant = hashMapOf(
                    "productId" to productId,
                    "color" to color,
                    "size" to size,
                    "gstPercent" to gstPercent,
                    "costPerBoxWithoutGst" to costPerBox,
                    "costPerBoxWithGst" to costWithGst,
                    "stockBoxes" to initialStockBoxes,
                    "totalValueWithoutGst" to totalWithout,
                    "totalValueWithGst" to totalWithGst,
                    "createdAt" to Timestamp.now()
                )
                val ref = variantsRef.add(variant).await()
                logStock(productId, productName, ref.id, "$color / $size", 0, initialStockBoxes, initialStockBoxes)
                _message.value = "Variant added"
                loadVariants(productId)
            } catch (e: Exception) { _message.value = "Failed to add variant" }
        }
    }

    fun updateVariant(productId: String, variant: Variant, color: String, size: String,
                      costPerBox: Double, gstPercent: Double) {
        viewModelScope.launch {
            try {
                val costWithGst = costPerBox * (1 + gstPercent / 100)
                val totalWithout = costPerBox * variant.stockBoxes
                val totalWithGst = costWithGst * variant.stockBoxes
                variantsRef.document(variant.id).update(mapOf(
                    "color" to color, "size" to size,
                    "gstPercent" to gstPercent,
                    "costPerBoxWithoutGst" to costPerBox,
                    "costPerBoxWithGst" to costWithGst,
                    "totalValueWithoutGst" to totalWithout,
                    "totalValueWithGst" to totalWithGst
                )).await()
                _message.value = "Variant updated"
                loadVariants(productId)
            } catch (e: Exception) { _message.value = "Failed to update variant" }
        }
    }

    fun updateStock(productId: String, productName: String, variant: Variant,
                    changeBoxes: Int, gstPercent: Double) {
        viewModelScope.launch {
            try {
                val oldBoxes = variant.stockBoxes
                val newBoxes = (oldBoxes + changeBoxes).coerceAtLeast(0)
                val totalWithout = variant.costPerBoxWithoutGst * newBoxes
                val totalWithGst = variant.costPerBoxWithGst * newBoxes
                variantsRef.document(variant.id).update(mapOf(
                    "stockBoxes" to newBoxes,
                    "totalValueWithoutGst" to totalWithout,
                    "totalValueWithGst" to totalWithGst
                )).await()
                logStock(productId, productName, variant.id,
                    "${variant.color} / ${variant.size}", oldBoxes, newBoxes, changeBoxes)
                _message.value = "Stock updated"
                loadVariants(productId)
            } catch (e: Exception) { _message.value = "Failed to update stock" }
        }
    }

    fun deleteVariant(productId: String, variantId: String) {
        viewModelScope.launch {
            try {
                val orders = db.collection("orders").whereEqualTo("variantId", variantId).get().await()
                if (!orders.isEmpty) { _message.value = "Cannot delete: variant has order history"; return@launch }
                variantsRef.document(variantId).delete().await()
                _message.value = "Variant deleted"
                loadVariants(productId)
            } catch (e: Exception) { _message.value = "Failed to delete variant" }
        }
    }

    private suspend fun logStock(productId: String, productName: String, variantId: String,
                                  variantLabel: String, oldBoxes: Int, newBoxes: Int, diffBoxes: Int) {
        try {
            stockLogRef.add(hashMapOf(
                "productId" to productId, "productName" to productName,
                "variantId" to variantId, "variantLabel" to variantLabel,
                "oldStockBoxes" to oldBoxes, "newStockBoxes" to newBoxes,
                "differenceBoxes" to diffBoxes, "adminName" to SessionManager.userName,
                "timestamp" to Timestamp.now()
            )).await()
        } catch (_: Exception) {}
    }
}
