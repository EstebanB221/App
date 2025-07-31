package com.adso.estiloslili

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.adso.estilos_lili.producto.FirebaseDatabaseHelper
import com.adso.estiloslili.databinding.ActivityProductDetailBinding
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import android.view.View

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private lateinit var dbHelper: FirebaseDatabaseHelper
    private lateinit var auth: FirebaseAuth
    private var currentProduct: Product? = null
    private var isAdminUser = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        dbHelper = FirebaseDatabaseHelper()

        currentProduct = intent.getParcelableExtra("PRODUCT")
        if (currentProduct == null) {
            finish()
            return
        }

        checkAdminStatus()
        setupUI()
        setupButtonListeners()
        setupRealTimeUpdates()
    }

    private fun checkAdminStatus() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            dbHelper.getUserRole(currentUser.uid) { isAdmin ->
                isAdminUser = isAdmin
                updateButtonVisibility()
            }
        } else {
            updateButtonVisibility()
        }
    }

    private fun updateButtonVisibility() {
        binding.editButton.visibility = if (isAdminUser) View.VISIBLE else View.GONE
        binding.deleteButton.visibility = if (isAdminUser) View.VISIBLE else View.GONE
    }

    private fun setupUI() {
        currentProduct?.let { product ->
            binding.productName.text = product.name
            binding.productPrice.text = "$${"%.2f".format(product.price)}"
            binding.productSupplier.text = "Proveedor: ${product.supplier ?: "No especificado"}"
            binding.productDescription.text = product.description ?: "Sin descripción"

            if (!product.imageUrl.isNullOrEmpty()) {
                Glide.with(this)
                    .load(product.imageUrl)
                    .into(binding.productImage)
            } else {
                Glide.with(this)
                    .load(R.drawable.placeholder_image)
                    .into(binding.productImage)
            }
        }
    }

    private fun setupButtonListeners() {
        binding.editButton.setOnClickListener {
            currentProduct?.let { product ->
                val intent = Intent(this, AddProductActivity::class.java).apply {
                    putExtra("EDIT_PRODUCT", product)
                }
                startActivityForResult(intent, EDIT_PRODUCT_REQUEST)
            }
        }

        binding.deleteButton.setOnClickListener {
            currentProduct?.id?.let { productId ->
                dbHelper.deleteProduct(productId) { success ->
                    if (success) {
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                }
            }
        }

        binding.backButton.setOnClickListener { finish() }
    }

    private fun setupRealTimeUpdates() {
        currentProduct?.id?.let { productId ->
            dbHelper.getProductById(productId) { updatedProduct ->
                updatedProduct?.let {
                    currentProduct = it
                    updateUI(it)
                }
            }
        }
    }

    private fun updateUI(product: Product) {
        binding.productName.text = product.name
        binding.productPrice.text = "$${"%.2f".format(product.price)}"
        binding.productSupplier.text = "Proveedor: ${product.supplier ?: "No especificado"}"
        binding.productDescription.text = product.description ?: "Sin descripción"

        if (!product.imageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(product.imageUrl)
                .into(binding.productImage)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == EDIT_PRODUCT_REQUEST && resultCode == Activity.RESULT_OK) {
            currentProduct?.id?.let { productId ->
                dbHelper.getProductById(productId) { updatedProduct ->
                    updatedProduct?.let {
                        currentProduct = it
                        updateUI(it)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        currentProduct?.id?.let { productId ->
            dbHelper.removeProductListener(productId)
        }
        super.onDestroy()
    }

    companion object {
        const val EDIT_PRODUCT_REQUEST = 1002
    }
}