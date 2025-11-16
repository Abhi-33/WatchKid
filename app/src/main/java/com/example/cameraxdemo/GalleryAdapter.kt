package com.example.cameraxdemo

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class GalleryAdapter(
    private val images: List<File>,
    private val listener: OnImageClickListener
) : RecyclerView.Adapter<GalleryAdapter.ImageViewHolder>() {

    interface OnImageClickListener {
        fun onImageClick(position: Int)
        fun onImageLongClick(position: Int)
    }

    inner class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.galleryImageView)

        init {
            // Set click listener for full-screen view
            itemView.setOnClickListener {
                listener.onImageClick(adapterPosition)
            }

            // Set long click listener for delete
            itemView.setOnLongClickListener {
                listener.onImageLongClick(adapterPosition)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_image, parent, false)
        return ImageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val imageFile = images[position]
        holder.imageView.setImageURI(Uri.fromFile(imageFile))
    }

    override fun getItemCount(): Int {
        return images.size
    }
}