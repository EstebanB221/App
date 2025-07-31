package com.adso.estilos_lili.producto

import android.util.Log
import com.adso.estiloslili.Product
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class FirebaseDatabaseHelper {
    private val database = Firebase.database
    private val productsRef = database.getReference("products")
    private val activeListeners = mutableMapOf<String, ValueEventListener>()

    fun addProduct(product: Product, onComplete: (Boolean) -> Unit) {
        productsRef.child(product.id).setValue(product.toMap())
            .addOnCompleteListener { task ->
                onComplete(task.isSuccessful)
            }
    }

    fun updateProduct(product: Product, onComplete: (Boolean) -> Unit) {
        productsRef.child(product.id).setValue(product.toMap())
            .addOnCompleteListener { task ->
                onComplete(task.isSuccessful)
            }
    }

    fun deleteProduct(productId: String, onComplete: (Boolean) -> Unit) {
        productsRef.child(productId).removeValue()
            .addOnCompleteListener { task ->
                onComplete(task.isSuccessful)
            }
    }

    fun getAllProducts(onDataLoaded: (List<Product>) -> Unit) {
        productsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val products = mutableListOf<Product>()
                for (childSnapshot in snapshot.children) {
                    try {
                        val productMap = childSnapshot.value as? Map<String, Any>
                        productMap?.let {
                            val product = Product.fromMap(it)
                            products.add(product)
                        }
                    } catch (e: Exception) {
                        Log.e("FIREBASE_ERROR", "Error al leer producto", e)
                    }
                }
                onDataLoaded(products)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FIREBASE_ERROR", error.message)
                onDataLoaded(emptyList())
            }
        })
    }

    fun getProductById(productId: String, onDataLoaded: (Product?) -> Unit) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val productMap = snapshot.value as? Map<String, Any>
                val product = productMap?.let { Product.fromMap(it) }
                onDataLoaded(product)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FIREBASE_ERROR", "Error al obtener producto: ${error.message}")
                onDataLoaded(null)
            }
        }
        activeListeners[productId] = listener
        productsRef.child(productId).addValueEventListener(listener)
    }

    fun removeProductListener(productId: String) {
        activeListeners[productId]?.let { listener ->
            productsRef.child(productId).removeEventListener(listener)
            activeListeners.remove(productId)
        }
    }

    fun getUserRole(userId: String, callback: (Boolean) -> Unit) {
        database.getReference("users").child(userId).child("isAdmin")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val isAdmin = snapshot.getValue(Boolean::class.java) ?: false
                    callback(isAdmin)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("FirebaseError", "Error getting user role", error.toException())
                    callback(false)
                }
            })
    }
    fun cleanupAllListeners() {
        activeListeners.forEach { (productId, listener) ->
            productsRef.child(productId).removeEventListener(listener)
        }
        activeListeners.clear()
    }
}