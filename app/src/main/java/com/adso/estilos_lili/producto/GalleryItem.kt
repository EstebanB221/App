package com.adso.estiloslili

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class GalleryItem(
    val id: String = "",
    val imageUrl: String = "",
    val service: String = "",
    val timestamp: Long = 0L
) : Parcelable {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "imageUrl" to imageUrl,
            "service" to service,
            "timestamp" to timestamp
        )
    }
}