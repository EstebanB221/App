package com.adso.estiloslili

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterInside
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions

class GalleryAdapter(
    private val isAdmin: Boolean,
    private val onGalleryItemClick: (GalleryItem) -> Unit,
    private val onDeleteClick: (GalleryItem) -> Unit
) : RecyclerView.Adapter<GalleryAdapter.GalleryViewHolder>() {

    private val galleryItems = mutableListOf<GalleryItem>()

    inner class GalleryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val galleryImage: ImageView = itemView.findViewById(R.id.gallery_image)
        val galleryService: TextView = itemView.findViewById(R.id.gallery_title)
        val deleteButton: View = itemView.findViewById(R.id.delete_button)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onGalleryItemClick(galleryItems[position])
                }
            }

            deleteButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onDeleteClick(galleryItems[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GalleryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_gallery, parent, false)
        return GalleryViewHolder(view)
    }

    override fun onBindViewHolder(holder: GalleryViewHolder, position: Int) {
        val item = galleryItems[position]

        val requestOptions = RequestOptions()
            .transform(CenterInside(), RoundedCorners(12))
            .placeholder(R.drawable.placeholder_image)
            .error(R.drawable.error_image)

        Glide.with(holder.itemView.context)
            .load(item.imageUrl)
            .apply(requestOptions)
            .into(holder.galleryImage)

        holder.galleryService.text = item.service

        // Mostrar u ocultar el botón de eliminar
        holder.deleteButton.visibility = if (isAdmin) View.VISIBLE else View.GONE
    }

    override fun getItemCount(): Int = galleryItems.size

    fun updateGalleryItems(newItems: List<GalleryItem>) {
        galleryItems.clear()
        galleryItems.addAll(newItems)
        notifyDataSetChanged()
    }
}
