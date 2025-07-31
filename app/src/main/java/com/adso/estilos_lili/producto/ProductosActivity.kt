package com.adso.estiloslili

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.adso.estilos_lili.producto.FirebaseDatabaseHelper
import com.adso.estiloslili.databinding.ActivityProductosBinding
import com.google.firebase.auth.FirebaseAuth

class ProductosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductosBinding
    private lateinit var productAdapter: ProductAdapter
    private lateinit var dbHelper: FirebaseDatabaseHelper
    private lateinit var auth: FirebaseAuth
    private var isAdminUser = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        dbHelper = FirebaseDatabaseHelper()

        setupAdapter()
        setupRecyclerView()
        setupButtonListeners()
        checkAdminStatus()
        loadProducts()
    }

    private fun checkAdminStatus() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            dbHelper.getUserRole(currentUser.uid) { isAdmin ->
                isAdminUser = isAdmin
                updateFabVisibility()
            }
        } else {
            updateFabVisibility()
        }
    }

    private fun updateFabVisibility() {
        binding.fabAddProduct.visibility = if (isAdminUser) View.VISIBLE else View.GONE
    }

    private fun setupAdapter() {
        productAdapter = ProductAdapter { product ->
            val intent = Intent(this, ProductDetailActivity::class.java).apply {
                putExtra("PRODUCT", product)
            }
            startActivity(intent)
        }
    }

    private fun setupRecyclerView() {
        binding.recyclerViewProducts.apply {
            layoutManager = GridLayoutManager(this@ProductosActivity, 2)
            adapter = productAdapter
            setHasFixedSize(true)
            addItemDecoration(SpacingItemDecoration(resources.getDimensionPixelSize(R.dimen.grid_spacing)))
        }
    }

    private fun setupButtonListeners() {
        binding.fabBackToHome.setOnClickListener { finish() }
        binding.fabAddProduct.setOnClickListener {
            startActivityForResult(
                Intent(this, AddProductActivity::class.java),
                ADD_PRODUCT_REQUEST
            )
        }
    }

    private fun loadProducts() {
        binding.progressBar.visibility = View.VISIBLE
        dbHelper.getAllProducts { products ->
            binding.progressBar.visibility = View.GONE
            productAdapter.updateProducts(products)
            if (products.isEmpty()) {
                Toast.makeText(this, "No hay productos disponibles", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_PRODUCT_REQUEST && resultCode == RESULT_OK) {
            loadProducts()
        }
    }

    companion object {
        private const val ADD_PRODUCT_REQUEST = 1001
    }
}