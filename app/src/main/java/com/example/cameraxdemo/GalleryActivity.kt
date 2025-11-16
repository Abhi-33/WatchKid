package com.example.cameraxdemo

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class GalleryActivity : ComponentActivity(), GalleryAdapter.OnImageClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: GalleryAdapter
    private var imageList: MutableList<File> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gallery)

        recyclerView = findViewById(R.id.galleryRecyclerView)
        recyclerView.layoutManager = GridLayoutManager(this, 2)

        loadImages()
        adapter = GalleryAdapter(imageList, this)
        recyclerView.adapter = adapter
    }

    private fun loadImages() {
        val folder = getExternalFilesDir("child_photos")
        imageList.clear()

        folder?.listFiles()?.forEach { file ->
            if (file.extension.lowercase() in listOf("jpg", "jpeg", "png")) {
                imageList.add(file)
            }
        }
    }

    override fun onImageClick(position: Int) {
        // Open full-screen viewer
        val intent = Intent(this, FullScreenImageActivity::class.java)
        intent.putExtra("imagePath", imageList[position].absolutePath)
        intent.putExtra("position", position)
        startActivityForResult(intent, REQUEST_CODE_FULLSCREEN)
    }

    override fun onImageLongClick(position: Int) {
        // Show delete confirmation dialog
        showDeleteDialog(position)
    }

    private fun showDeleteDialog(position: Int) {
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("Delete Image")
        builder.setMessage("Are you sure you want to delete this image?")
        builder.setPositiveButton("Delete") { _, _ ->
            deleteImage(position)
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun deleteImage(position: Int) {
        try {
            val file = imageList[position]
            if (file.delete()) {
                imageList.removeAt(position)
                adapter.notifyItemRemoved(position)
                Toast.makeText(this, "Image deleted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to delete image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_FULLSCREEN && resultCode == RESULT_OK) {
            // Refresh gallery if an image was deleted from full-screen view
            val deletedPosition = data?.getIntExtra("deletedPosition", -1) ?: -1
            if (deletedPosition != -1) {
                imageList.removeAt(deletedPosition)
                adapter.notifyItemRemoved(deletedPosition)
            }
        }
    }

    companion object {
        const val REQUEST_CODE_FULLSCREEN = 1001
    }
}