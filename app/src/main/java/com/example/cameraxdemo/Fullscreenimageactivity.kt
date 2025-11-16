package com.example.cameraxdemo

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.io.File
import kotlin.math.abs

class FullScreenImageActivity : ComponentActivity() {

    private lateinit var imageView: ImageView
    private lateinit var deleteBtn: Button
    private lateinit var backBtn: Button
    private var imagePaths: ArrayList<String> = arrayListOf()
    private var currentPosition: Int = 0
    private lateinit var gestureDetector: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fullscreen_image)

        imageView = findViewById(R.id.fullScreenImageView)
        deleteBtn = findViewById(R.id.deleteBtn)
        backBtn = findViewById(R.id.backBtn)

        // Get all image paths and current position
        val currentImagePath = intent.getStringExtra("imagePath")
        currentPosition = intent.getIntExtra("position", 0)

        // Load all images from the folder
        loadAllImagePaths()

        // Display current image
        if (imagePaths.isNotEmpty() && currentPosition < imagePaths.size) {
            displayImage(imagePaths[currentPosition])
        }

        // Set up gesture detector for pinch-to-zoom and swipe
        setupGestureDetector()

        // Back button
        backBtn.setOnClickListener {
            finish()
        }

        // Delete button
        deleteBtn.setOnClickListener {
            showDeleteConfirmation()
        }

        // Make system UI full screen
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
    }

    private fun loadAllImagePaths() {
        val folder = getExternalFilesDir("child_photos")
        imagePaths.clear()

        folder?.listFiles()?.forEach { file ->
            if (file.extension.lowercase() in listOf("jpg", "jpeg", "png")) {
                imagePaths.add(file.absolutePath)
            }
        }
    }

    private fun displayImage(path: String) {
        val bitmap = BitmapFactory.decodeFile(path)
        imageView.setImageBitmap(bitmap)

        // Update title or show position indicator
        val currentNum = currentPosition + 1
        val total = imagePaths.size
        Toast.makeText(this, "$currentNum / $total", Toast.LENGTH_SHORT).show()
    }

    private fun setupGestureDetector() {
        gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                // Toggle zoom on double tap
                if (imageView.scaleX == 1f) {
                    imageView.animate().scaleX(2f).scaleY(2f).setDuration(300).start()
                } else {
                    imageView.animate().scaleX(1f).scaleY(1f).setDuration(300).start()
                }
                return true
            }

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (e1 == null) return false

                val diffX = e2.x - e1.x
                if (abs(diffX) > 100 && abs(velocityX) > 100) {
                    if (diffX > 0) {
                        // Swipe right - show previous image
                        showPreviousImage()
                    } else {
                        // Swipe left - show next image
                        showNextImage()
                    }
                    return true
                }
                return false
            }
        })

        imageView.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }
    }

    private fun showNextImage() {
        if (currentPosition < imagePaths.size - 1) {
            currentPosition++
            displayImage(imagePaths[currentPosition])
            // Reset zoom
            imageView.scaleX = 1f
            imageView.scaleY = 1f
        } else {
            Toast.makeText(this, "Last image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showPreviousImage() {
        if (currentPosition > 0) {
            currentPosition--
            displayImage(imagePaths[currentPosition])
            // Reset zoom
            imageView.scaleX = 1f
            imageView.scaleY = 1f
        } else {
            Toast.makeText(this, "First image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showDeleteConfirmation() {
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("Delete Image")
        builder.setMessage("Are you sure you want to delete this image?")
        builder.setPositiveButton("Delete") { _, _ ->
            deleteImage()
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun deleteImage() {
        if (currentPosition < imagePaths.size) {
            val file = File(imagePaths[currentPosition])
            if (file.exists() && file.delete()) {
                Toast.makeText(this, "Image deleted", Toast.LENGTH_SHORT).show()

                // Return result to gallery
                val resultIntent = Intent()
                resultIntent.putExtra("deletedPosition", currentPosition)
                setResult(Activity.RESULT_OK, resultIntent)

                // Remove from list and show next/previous image
                imagePaths.removeAt(currentPosition)

                if (imagePaths.isEmpty()) {
                    finish()
                } else if (currentPosition >= imagePaths.size) {
                    currentPosition = imagePaths.size - 1
                    displayImage(imagePaths[currentPosition])
                } else {
                    displayImage(imagePaths[currentPosition])
                }
            } else {
                Toast.makeText(this, "Failed to delete image", Toast.LENGTH_SHORT).show()
            }
        }
    }
}