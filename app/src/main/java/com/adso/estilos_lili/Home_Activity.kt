package com.adso.estiloslili

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class Home_Activity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private var isFabSocialVisible = false
    private var isAdminUser = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        try {
            auth = FirebaseAuth.getInstance()
            database = FirebaseDatabase.getInstance()
        } catch (e: Exception) {
            Log.e("HomeActivity", "Error inicializando Firebase: ${e.message}")
            showToast("Error inicializando la aplicación: ${e.message}")
            navigateToLogin()
            return
        }

        loadUserData()
        setupViews()
        setupFabSocial()
    }

    private fun setupFabSocial() {
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAdd)
        val fabSocialLayout = findViewById<LinearLayout>(R.id.fabSocialLayout)
        val fabFacebook = findViewById<FloatingActionButton>(R.id.fabFacebook)
        val fabInstagram = findViewById<FloatingActionButton>(R.id.fabInstagram)
        val fabWhatsApp = findViewById<FloatingActionButton>(R.id.fabWhatsApp)

        fabAdd.setOnClickListener {
            isFabSocialVisible = !isFabSocialVisible
            fabSocialLayout.visibility = if (isFabSocialVisible) View.VISIBLE else View.GONE
        }

        database.reference.child("socialLinks").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    fabFacebook.setOnClickListener {
                        openSocialLink(snapshot.child("facebook").getValue(String::class.java)
                            ?: "https://www.facebook.com/tuperfil")
                    }

                    fabInstagram.setOnClickListener {
                        openSocialLink(snapshot.child("instagram").getValue(String::class.java)
                            ?: "https://www.instagram.com/estiloslilis25")
                    }

                    fabWhatsApp.setOnClickListener {
                        val whatsappNumber = snapshot.child("whatsapp").getValue(String::class.java)
                            ?: "+573203920036"
                        openWhatsApp(whatsappNumber)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                fabFacebook.setOnClickListener {
                    openSocialLink("https://www.facebook.com/tuperfil")
                }

                fabInstagram.setOnClickListener {
                    openSocialLink("https://www.instagram.com/estiloslilis25")
                }

                fabWhatsApp.setOnClickListener {
                    openWhatsApp("+573203920036")
                }
                Log.e("HomeActivity", "Error loading social links: ${error.message}")
            }
        })
    }

    private fun openSocialLink(url: String) {
        try {
            val formattedUrl = when {
                url.startsWith("http://") || url.startsWith("https://") -> url
                url.startsWith("www.") -> "https://$url"
                else -> "https://www.$url"
            }

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                showToast("No se encontró una aplicación para abrir el enlace")
            }
        } catch (e: Exception) {
            showToast("Error al abrir el enlace: ${e.message}")
            Log.e("HomeActivity", "Error opening social link", e)
        }
    }

    private fun openWhatsApp(phoneNumber: String) {
        try {
            val formattedNumber = phoneNumber.replace("[^0-9+]".toRegex(), "")
            val uri = Uri.parse("https://wa.me/$formattedNumber")
            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
        } catch (e: Exception) {
            showToast("Error al abrir WhatsApp: ${e.message}")
            Log.e("HomeActivity", "Error opening WhatsApp", e)
        }
    }

    private fun loadUserData() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            showToast("Usuario no autenticado")
            navigateToLogin()
            return
        }

        database.reference.child("users").child(currentUser.uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val name = snapshot.child("name").getValue(String::class.java) ?: "Usuario"
                        isAdminUser = snapshot.child("isAdmin").getValue(Boolean::class.java) ?: false

                        findViewById<TextView>(R.id.userName).text = name
                        findViewById<TextView>(R.id.userRole).text = if (isAdminUser) "Administrador" else "Usuario"

                        if (isAdminUser) {
                            setupAdminFeatures()
                        }
                    } else {
                        showToast("Datos de usuario no encontrados")
                        createDefaultUserDocument(currentUser.uid)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    showToast("Error al cargar datos: ${error.message}")
                    Log.e("HomeActivity", "Error loading user data", error.toException())
                }
            })
    }

    private fun createDefaultUserDocument(uid: String) {
        val userData = hashMapOf(
            "name" to "Nuevo Usuario",
            "isAdmin" to false,
            "createdAt" to System.currentTimeMillis()
        )

        database.reference.child("users").child(uid).setValue(userData)
            .addOnSuccessListener {
                showToast("Perfil creado automáticamente")
                loadUserData()
            }
            .addOnFailureListener { e ->
                showToast("Error al crear perfil: ${e.message}")
                Log.e("HomeActivity", "Error creating user document", e)
            }
    }

    private fun setupViews() {
        findViewById<ImageButton>(R.id.imageproductos).setOnClickListener { navigateToProductos() }
        findViewById<ImageButton>(R.id.imageubicacion).setOnClickListener { navigateToMaps() }
        findViewById<ImageButton>(R.id.imagegaleria).setOnClickListener { navigateToGaleria() }
        findViewById<ImageButton>(R.id.imagecontactos).setOnClickListener { navigateToContactos() }
        findViewById<ImageButton>(R.id.imagecitas).setOnClickListener { navigateToCitas() }

        findViewById<TextView>(R.id.productosLabel).setOnClickListener { navigateToProductos() }
        findViewById<TextView>(R.id.ubicacionLabel).setOnClickListener { navigateToMaps() }
        findViewById<TextView>(R.id.galeriaLabel).setOnClickListener { navigateToGaleria() }
        findViewById<TextView>(R.id.contactosLabel).setOnClickListener { navigateToContactos() }
        findViewById<TextView>(R.id.citasLabel).setOnClickListener { navigateToCitas() }

        findViewById<Button>(R.id.logoutbutton).setOnClickListener {
            Log.d("HomeActivity", "Logout button clicked")
            try {
                auth.signOut()
                Handler(Looper.getMainLooper()).postDelayed({
                    val intent = Intent(this, Login_Activity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                    showToast("Sesión cerrada")
                }, 500) // 500ms delay
            } catch (e: Exception) {
                Log.e("HomeActivity", "Error during logout: ${e.message}")
                showToast("Error al cerrar sesión: ${e.message}")
            }
        }
    }

    private fun setupAdminFeatures() {
        Log.d("HomeActivity", "User is admin, setting up admin features")
    }

    private fun navigateToProductos() {
        try {
            startActivity(Intent(this, ProductosActivity::class.java))
        } catch (e: Exception) {
            showToast("Error al abrir Productos: ${e.message}")
            Log.e("HomeActivity", "Error navigating to ProductosActivity", e)
        }
    }

    private fun navigateToLogin() {
        try {
            startActivity(Intent(this, Login_Activity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        } catch (e: Exception) {
            showToast("Error al abrir Login: ${e.message}")
            Log.e("HomeActivity", "Error navigating to Login_Activity", e)
        }
    }

    private fun navigateToMaps() {
        try {
            startActivity(Intent(this, MapsActivity::class.java))
        } catch (e: Exception) {
            showToast("Error al abrir Mapas: ${e.message}")
            Log.e("HomeActivity", "Error navigating to MapsActivity", e)
        }
    }

    private fun navigateToGaleria() {
        try {
            startActivity(Intent(this, GaleriaActivity::class.java))
        } catch (e: Exception) {
            showToast("Error al abrir Galería: ${e.message}")
            Log.e("HomeActivity", "Error navigating to GaleriaActivity", e)
        }
    }

    private fun navigateToContactos() {
        try {
            startActivity(Intent(this, Contactos_Activity::class.java))
        } catch (e: Exception) {
            showToast("Error al abrir Contactos: ${e.message}")
            Log.e("HomeActivity", "Error navigating to Contactos_Activity", e)
        }
    }

    private fun navigateToCitas() {
        try {
            val intent = if (isAdminUser) {
                showToast("Accediendo a agenda de citas")
                Intent(this, Agenda_Activity::class.java)
            } else {
                showToast("Agendar nueva cita")
                Intent(this, Citas_Activity::class.java)
            }
            startActivity(intent)
        } catch (e: Exception) {
            showToast("Error al abrir Citas: ${e.message}")
            Log.e("HomeActivity", "Error navigating to appointments", e)
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}