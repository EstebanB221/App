package com.adso.estiloslili

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.adso.estilos_lili.producto.FirebaseDatabaseHelper
import com.adso.estiloslili.databinding.ActivityAddProductBinding
import com.bumptech.glide.Glide
import com.google.firebase.storage.FirebaseStorage
import java.util.UUID

class AddProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddProductBinding
    private lateinit var dbHelper: FirebaseDatabaseHelper
    private lateinit var storage: FirebaseStorage
    private var selectedImageUri: Uri? = null
    private var isEditing = false
    private var currentProduct: Product? = null

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            Glide.with(this)
                .load(it)
                .into(binding.imagePreview)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = FirebaseDatabaseHelper()
        storage = FirebaseStorage.getInstance()
        currentProduct = intent.getParcelableExtra("EDIT_PRODUCT")
        isEditing = currentProduct != null

        setupUI()
        setupButtonListeners()
    }

    private fun setupUI() {
        if (isEditing) {
            binding.addProductTitle.text = "Editar Producto"
            binding.buttonSave.text = "Actualizar"

            currentProduct?.let { product ->
                binding.editTextName.setText(product.name)
                binding.editTextSupplier.setText(product.supplier)
                binding.editTextPrice.setText(product.price.toString())
                binding.editTextDescription.setText(product.description)

                if (!product.imageUrl.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(product.imageUrl)
                        .into(binding.imagePreview)
                }
            }
        }
    }

    private fun setupButtonListeners() {
        binding.buttonSelectImage.setOnClickListener {
            getContent.launch("image/*")
        }

        binding.buttonSave.setOnClickListener {
            saveProduct()
        }

        binding.buttonBack.setOnClickListener {
            finish()
        }
    }

    private fun saveProduct() {
        val name = binding.editTextName.text.toString().trim()
        val supplier = binding.editTextSupplier.text.toString().trim()
        val priceText = binding.editTextPrice.text.toString().trim()
        val description = binding.editTextDescription.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(this, "El nombre es requerido", Toast.LENGTH_SHORT).show()
            return
        }

        if (priceText.isEmpty()) {
            Toast.makeText(this, "El precio es requerido", Toast.LENGTH_SHORT).show()
            return
        }

        val price = try {
            priceText.toDouble()
        } catch (e: NumberFormatException) {
            Toast.makeText(this, "Precio inválido", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedImageUri != null) {
            uploadImageAndSaveProduct(name, price, supplier, description)
        } else {
            saveProductToDatabase(name, price, supplier, description, currentProduct?.imageUrl)
        }
    }

    private fun uploadImageAndSaveProduct(name: String, price: Double, supplier: String, description: String) {
        val storageRef = storage.reference
        val imageRef = storageRef.child("product_images/${UUID.randomUUID()}")

        selectedImageUri?.let { uri ->
            imageRef.putFile(uri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                        saveProductToDatabase(name, price, supplier, description, downloadUri.toString())
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Error al subir imagen: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun saveProductToDatabase(name: String, price: Double, supplier: String, description: String, imageUrl: String?) {
        val product = if (isEditing) {
            currentProduct?.copy(
                name = name,
                price = price,
                supplier = supplier,
                description = description,
                imageUrl = imageUrl ?: currentProduct?.imageUrl
            ) ?: Product(
                id = UUID.randomUUID().toString(),
                name = name,
                price = price,
                supplier = supplier,
                description = description,
                imageUrl = imageUrl
            )
        } else {
            Product(
                id = UUID.randomUUID().toString(),
                name = name,
                price = price,
                supplier = supplier,
                description = description,
                imageUrl = imageUrl
            )
        }

        dbHelper.updateProduct(product) { success ->
            if (success) {
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                Toast.makeText(this, "Error al guardar el producto", Toast.LENGTH_SHORT).show()
            }
        }
    }
}