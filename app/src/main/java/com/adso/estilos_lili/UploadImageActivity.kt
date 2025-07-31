package com.adso.estiloslili

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adso.estiloslili.databinding.ActivityUploadImageBinding
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UploadImageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUploadImageBinding
    private val storage = FirebaseStorage.getInstance()
    private var imageUri: Uri? = null
    private val services = arrayOf("Corte de cabello", "Coloración", "Peinado", "Tratamiento")
    private lateinit var galleryHelper: FirebaseGalleryHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUploadImageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        galleryHelper = FirebaseGalleryHelper()
        setupSpinner()
        setupButtons()
    }

    private fun setupSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            services
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.serviceSpinner.adapter = adapter
    }

    private fun setupButtons() {
        binding.fabBackToHome.setOnClickListener {
            finish()
        }

        binding.btnSelectImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        binding.btnSave.setOnClickListener {
            uploadImageToFirebase()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.data
            binding.ivImagePreview.setImageURI(imageUri)
        }
    }

    private fun uploadImageToFirebase() {
        if (imageUri == null) {
            Toast.makeText(this, "Selecciona una imagen primero", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedService = binding.serviceSpinner.selectedItem.toString()
        if (selectedService.isEmpty()) {
            Toast.makeText(this, "Selecciona un servicio", Toast.LENGTH_SHORT).show()
            return
        }

        val filename = UUID.randomUUID().toString()
        val storageRef = storage.reference.child("gallery_images/$filename")

        binding.btnSave.isEnabled = false
        binding.btnSave.text = "Subiendo..."

        CoroutineScope(Dispatchers.IO).launch {
            try {
                storageRef.putFile(imageUri!!).await()
                val downloadUrl = storageRef.downloadUrl.await()

                val galleryItem = GalleryItem(
                    id = UUID.randomUUID().toString(),
                    imageUrl = downloadUrl.toString(),
                    service = selectedService,
                    timestamp = System.currentTimeMillis()
                )

                val success = galleryHelper.addGalleryItem(galleryItem)

                runOnUiThread {
                    if (success) {
                        Toast.makeText(this@UploadImageActivity, "Imagen subida correctamente", Toast.LENGTH_SHORT).show()
                        setResult(Activity.RESULT_OK)
                        finish()
                    } else {
                        binding.btnSave.isEnabled = true
                        binding.btnSave.text = "Guardar"
                        Toast.makeText(this@UploadImageActivity, "Error al guardar en la galería", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.btnSave.isEnabled = true
                    binding.btnSave.text = "Guardar"
                    Toast.makeText(this@UploadImageActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        private const val PICK_IMAGE_REQUEST = 100
    }
}