package com.adso.estiloslili

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class FirebaseGalleryHelper {

    private val db = Firebase.database
    private val galleryRef = db.getReference("gallery")
    private val usersRef = db.getReference("users")

    suspend fun addGalleryItem(item: GalleryItem): Boolean {
        return try {
            galleryRef.child(item.id).setValue(item.toMap()).await()
            true
        } catch (e: Exception) {
            Log.e("FirebaseGalleryHelper", "Error adding gallery item", e)
            false
        }
    }

    suspend fun updateGalleryItem(item: GalleryItem): Boolean {
        return try {
            galleryRef.child(item.id).setValue(item.toMap()).await()
            true
        } catch (e: Exception) {
            Log.e("FirebaseGalleryHelper", "Error updating gallery item", e)
            false
        }
    }

    suspend fun deleteGalleryItem(itemId: String): Boolean {
        return try {
            galleryRef.child(itemId).removeValue().await()
            true
        } catch (e: Exception) {
            Log.e("FirebaseGalleryHelper", "Error deleting gallery item", e)
            false
        }
    }

    suspend fun getAllGalleryItems(): List<GalleryItem> = suspendCoroutine { continuation ->
        galleryRef.orderByChild("timestamp")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val items = mutableListOf<GalleryItem>()
                    snapshot.children.forEach { child ->
                        try {
                            val item = child.getValue(GalleryItem::class.java)
                            if (item != null) {
                                items.add(item)
                            }
                        } catch (e: Exception) {
                            Log.e("FirebaseGalleryHelper", "Error parsing gallery item", e)
                        }
                    }
                    continuation.resume(items.sortedByDescending { it.timestamp })
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e(
                        "FirebaseGalleryHelper",
                        "Error loading gallery items",
                        error.toException()
                    )
                    continuation.resume(emptyList())
                }
            })
    }

    fun listenToGalleryItems(
        onSuccess: (List<GalleryItem>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        galleryRef.orderByChild("timestamp").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<GalleryItem>()
                snapshot.children.forEach { child ->
                    try {
                        val item = child.getValue(GalleryItem::class.java)
                        if (item != null) {
                            items.add(item)
                        }
                    } catch (e: Exception) {
                        Log.e("FirebaseGalleryHelper", "Error parsing gallery item", e)
                    }
                }
                onSuccess(items.sortedByDescending { it.timestamp })
            }

            override fun onCancelled(error: DatabaseError) {
                onFailure(error.toException())
            }
        })
    }

    fun getUserRole(userId: String, callback: (Boolean) -> Unit) {
        val userRef = Firebase.database.getReference("users").child(userId).child("isAdmin")
        userRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val isAdmin = snapshot.getValue(Boolean::class.java) ?: false
                callback(isAdmin)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseGalleryHelper", "Error getting user role", error.toException())
                callback(false)
            }
        })
    }
}
