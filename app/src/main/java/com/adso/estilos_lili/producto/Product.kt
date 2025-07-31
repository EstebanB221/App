package com.adso.estiloslili

import android.os.Parcelable
import com.google.firebase.database.Exclude
import kotlinx.parcelize.Parcelize

@Parcelize
data class Product(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val imageUrl: String? = null,
    val supplier: String? = null,
    val description: String? = null,
    val createdAt: Long? = null,
    val createdBy: String? = null
) : Parcelable {

    @Exclude
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "name" to name,
            "price" to price,
            "imageUrl" to imageUrl,
            "supplier" to supplier,
            "description" to description,
            "createdAt" to createdAt,
            "createdBy" to createdBy
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any>): Product {
            // Manejar diferentes formatos numéricos para el precio
            val priceValue = when (val price = map["price"]) {
                is Double -> price
                is Long -> price.toDouble()
                is Int -> price.toDouble()
                is String -> price.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            return Product(
                id = map["id"] as? String ?: "",
                name = map["name"] as? String ?: "",
                price = priceValue,
                imageUrl = map["imageUrl"] as? String,
                supplier = map["supplier"] as? String,
                description = map["description"] as? String,
                createdAt = map["createdAt"] as? Long,
                createdBy = map["createdBy"] as? String
            )
        }
    }
}