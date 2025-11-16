package com.example.cameraxdemo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.AttributeSet
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var viewFinder: PreviewView
    private lateinit var switchCameraBtn: Button
    private lateinit var uploadPhotosBtn: Button
    private lateinit var overlayView: FaceOverlayView
    private lateinit var viewGalleryBtn: Button
    private lateinit var captureBtn: Button

    private var cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null

    private val imagePickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                saveImageToAppFolder(uri)
            }
        }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewFinder = findViewById(R.id.viewFinder)
        overlayView = findViewById(R.id.overlayView)
        switchCameraBtn = findViewById(R.id.switchCameraBtn)
        uploadPhotosBtn = findViewById(R.id.uploadPhotosBtn)
        viewGalleryBtn = findViewById(R.id.viewGalleryBtn)
        captureBtn = findViewById(R.id.captureBtn)

        cameraExecutor = Executors.newSingleThreadExecutor()

        // Gallery button → open new screen
        viewGalleryBtn.setOnClickListener {
            startActivity(Intent(this, GalleryActivity::class.java))
        }

        // Capture button → take photo
        captureBtn.setOnClickListener {
            takePhoto()
        }

        // Ask camera permission
        val permissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) startCamera()
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }

        switchCameraBtn.setOnClickListener {
            cameraSelector =
                if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA)
                    CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA

            startCamera()
        }

        uploadPhotosBtn.setOnClickListener {
            pickImage()
        }
    }

    /** ───────────────────────────────────────────
     *  Take Photo with Camera
     *  ─────────────────────────────────────────── */
    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        // Create folder if it doesn't exist
        val photoFolder = getExternalFilesDir("child_photos")
        if (photoFolder?.exists() == false) photoFolder.mkdir()

        // Create time-stamped name for the file
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis())
        val photoFile = File(photoFolder, "IMG_$timeStamp.jpg")

        // Create output options object which contains file + metadata
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        // Set up image capture listener
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e("CameraXDemo", "Photo capture failed: ${exc.message}", exc)
                    Toast.makeText(this@MainActivity, "Photo capture failed", Toast.LENGTH_SHORT).show()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Toast.makeText(this@MainActivity, "Photo saved!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    /** ───────────────────────────────────────────
     *  Save uploaded child images in app folder
     *  ─────────────────────────────────────────── */
    private fun saveImageToAppFolder(uri: Uri) {
        val inputStream = contentResolver.openInputStream(uri) ?: return

        val folder = getExternalFilesDir("child_photos")
        if (folder?.exists() == false) folder.mkdir()

        val file = File(folder, "img_${System.currentTimeMillis()}.jpg")

        file.outputStream().use { out ->
            inputStream.copyTo(out)
        }

        Toast.makeText(this, "Photo saved!", Toast.LENGTH_SHORT).show()
    }

    private fun pickImage() {
        imagePickerLauncher.launch("image/*")
    }

    /** ───────────────────────────────────────────
     *  Start Camera + Face Analyzer + Image Capture
     *  ─────────────────────────────────────────── */
    @OptIn(ExperimentalGetImage::class)
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            // Preview
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }

            // Image Capture
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            // Image Analyzer for Face Detection
            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, FaceAnalyzer { faces, imageWidth, imageHeight ->
                        runOnUiThread {
                            overlayView.setFaces(
                                faces,
                                imageWidth,
                                imageHeight,
                                viewFinder.width,
                                viewFinder.height,
                                cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA
                            )
                        }
                    })
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture,  // Add image capture to lifecycle
                    imageAnalyzer
                )
            } catch (e: Exception) {
                Log.e("CameraXDemo", "Camera binding failed", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }
}

/** ───────────────────────────────────────────
 *   Face Analyzer Class
 *  ─────────────────────────────────────────── */
@androidx.camera.core.ExperimentalGetImage
class FaceAnalyzer(
    private val onFacesDetected: (faces: List<Rect>, imageWidth: Int, imageHeight: Int) -> Unit
) : ImageAnalysis.Analyzer {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .build()
    )

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val image = InputImage.fromMediaImage(mediaImage, rotation)

        detector.process(image)
            .addOnSuccessListener { faces ->
                val rects = faces.map { it.boundingBox }
                onFacesDetected(rects, image.width, image.height)
            }
            .addOnFailureListener { e -> Log.e("FaceAnalyzer", "Detection failed", e) }
            .addOnCompleteListener { imageProxy.close() }
    }
}

/** ───────────────────────────────────────────
 *   Face Rectangle Overlay
 *  ─────────────────────────────────────────── */
class FaceOverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var faces: List<Rect> = emptyList()
    private var imageWidth = 0
    private var imageHeight = 0
    private var viewWidth = 0
    private var viewHeight = 0
    private var isFrontCamera = false

    private val paint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
    }

    private var lastSmoothedRects = mutableMapOf<Int, RectF>()

    fun setFaces(
        faces: List<Rect>,
        imageWidth: Int,
        imageHeight: Int,
        viewWidth: Int,
        viewHeight: Int,
        isFrontCamera: Boolean
    ) {
        this.faces = faces
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        this.viewWidth = viewWidth
        this.viewHeight = viewHeight
        this.isFrontCamera = isFrontCamera
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (faces.isEmpty()) return

        val scaleX = viewWidth.toFloat() / imageHeight.toFloat()
        val scaleY = viewHeight.toFloat() / imageWidth.toFloat()

        val newRects = mutableMapOf<Int, RectF>()

        faces.forEachIndexed { index, rect ->
            var mapped = RectF(
                rect.left * scaleX,
                rect.top * scaleY,
                rect.right * scaleX,
                rect.bottom * scaleY
            )

            if (isFrontCamera) {
                mapped = RectF(
                    viewWidth - mapped.right,
                    mapped.top,
                    viewWidth - mapped.left,
                    mapped.bottom
                )
            }

            val oldRect = lastSmoothedRects[index]
            val smooth = if (oldRect != null) smoothRect(oldRect, mapped) else mapped
            newRects[index] = smooth

            canvas.drawRect(smooth, paint)
        }

        lastSmoothedRects = newRects
    }

    private fun smoothRect(old: RectF, new: RectF): RectF {
        val alpha = 0.7f
        return RectF(
            alpha * old.left + (1 - alpha) * new.left,
            alpha * old.top + (1 - alpha) * new.top,
            alpha * old.right + (1 - alpha) * new.right,
            alpha * old.bottom + (1 - alpha) * new.bottom
        )
    }
}