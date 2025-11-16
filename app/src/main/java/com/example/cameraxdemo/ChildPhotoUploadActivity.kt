package com.example.cameraxdemo

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream

class ChildPhotoUploadActivity : ComponentActivity() {

    private lateinit var addPhotosBtn: Button
    private lateinit var container: LinearLayout

    private val pickImages =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {

                val data = result.data
                if (data != null) {

                    // MULTIPLE IMAGES SELECTED
                    if (data.clipData != null) {
                        val count = data.clipData!!.itemCount
                        for (i in 0 until count) {
                            val imageUri = data.clipData!!.getItemAt(i).uri
                            handleImage(imageUri)
                        }

                    } else {
                        // SINGLE IMAGE SELECTED
                        val imageUri = data.data
                        if (imageUri != null) handleImage(imageUri)
                    }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_child_photo_upload)

        addPhotosBtn = findViewById(R.id.btnAddPhotos)
        container = findViewById(R.id.photosContainer)

        addPhotosBtn.setOnClickListener {
            openGallery()
        }

        loadAlreadySavedPhotos()
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        pickImages.launch(intent)
    }

    private fun handleImage(uri: Uri) {
        saveToInternalStorage(uri)
        addImagePreview(uri)
    }

    private fun addImagePreview(uri: Uri) {
        val imageView = ImageView(this)
        val params = LinearLayout.LayoutParams(300, 300)
        params.setMargins(20, 20, 20, 20)
        imageView.layoutParams = params
        imageView.setImageURI(uri)
        imageView.scaleType = ImageView.ScaleType.CENTER_CROP

        container.addView(imageView)
    }

    private fun saveToInternalStorage(uri: Uri) {
        try {
            val folder = File(filesDir, "child_photos")
            if (!folder.exists()) folder.mkdirs()

            val inputStream = contentResolver.openInputStream(uri)
            val fileName = "child_" + System.currentTimeMillis() + ".jpg"
            val file = File(folder, fileName)

            val outputStream = FileOutputStream(file)
            inputStream?.copyTo(outputStream)

            outputStream.close()
            inputStream?.close()

            Toast.makeText(this, "Saved: $fileName", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(this, "Error saving image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadAlreadySavedPhotos() {
        val folder = File(filesDir, "child_photos")
        if (!folder.exists()) return

        val files = folder.listFiles() ?: return

        for (file in files) {
            val uri = Uri.fromFile(file)
            addImagePreview(uri)
        }
    }
}