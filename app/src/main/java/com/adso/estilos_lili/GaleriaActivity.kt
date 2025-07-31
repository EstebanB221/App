package com.adso.estiloslili

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.adso.estiloslili.databinding.ActivityGaleriaBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class GaleriaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGaleriaBinding
    private lateinit var adapter: GalleryAdapter
    private lateinit var galleryHelper: FirebaseGalleryHelper
    private lateinit var auth: FirebaseAuth
    private var listener: ValueEventListener? = null
    private var isAdminUser: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGaleriaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        galleryHelper = FirebaseGalleryHelper()

        setupButtons()
        checkAdminStatus()
    }

    private fun checkAdminStatus() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            galleryHelper.getUserRole(currentUser.uid) { isAdmin ->
                isAdminUser = isAdmin
                updateUiBasedOnRole()
            }
        } else {
            updateUiBasedOnRole()
        }
    }

    private fun updateUiBasedOnRole() {
        binding.fabAddGallery.visibility = if (isAdminUser) View.VISIBLE else View.GONE
        setupRecyclerView()
        loadGalleryData()
    }

    private fun setupRecyclerView() {
        adapter = GalleryAdapter(
            isAdminUser,
            onGalleryItemClick = { galleryItem ->
                Toast.makeText(this, "Clicked on ${galleryItem.service}", Toast.LENGTH_SHORT).show()
            },
            onDeleteClick = { galleryItem ->
                CoroutineScope(Dispatchers.IO).launch {
                    val success = galleryHelper.deleteGalleryItem(galleryItem.id)
                    runOnUiThread {
                        if (success) {
                            Toast.makeText(this@GaleriaActivity, "Eliminado correctamente", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@GaleriaActivity, "Error al eliminar", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )

        binding.galleryRecyclerView.apply {
            layoutManager = GridLayoutManager(this@GaleriaActivity, 2)
            adapter = this@GaleriaActivity.adapter
        }
    }

    private fun setupButtons() {
        binding.fabBackToHome.setOnClickListener {
            startActivity(Intent(this, Home_Activity::class.java))
            finish()
        }

        binding.fabAddGallery.setOnClickListener {
            startActivity(Intent(this, UploadImageActivity::class.java))
        }

        // Ocultar por defecto hasta verificar rol
        binding.fabAddGallery.visibility = View.GONE
    }

    private fun loadGalleryData() {
        galleryHelper.listenToGalleryItems(
            onSuccess = { items ->
                adapter.updateGalleryItems(items)
            },
            onFailure = { error ->
                Toast.makeText(this, "Error cargando galería: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    override fun onStop() {
        super.onStop()
        listener?.let {
            Firebase.database.getReference("gallery").removeEventListener(it)
        }
    }
}
