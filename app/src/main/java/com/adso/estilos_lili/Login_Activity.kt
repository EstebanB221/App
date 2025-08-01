package com.adso.estiloslili

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.adso.estiloslili.databinding.ActivityLoginBinding
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class Login_Activity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private var isLoginPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicializar Firebase con manejo de errores
        try {
            auth = Firebase.auth
            database = Firebase.database
        } catch (e: Exception) {
            Log.e("FirebaseInit", "Error inicializando Firebase: ${e.message}")
            if (!isInternetAvailable()) {
                showError("Sin conexión a Internet. Verifica tu conexión e intenta de nuevo.")
            } else {
                showError("Error inicializando la aplicación. Verifica tu conexión e intenta de nuevo.")
            }
            return // Don't finish(), allow retry
        }

        setupViews()
        setupPasswordToggles()

        // Botón de prueba para diagnóstico (opcional, puede removerse después)
        binding.email.setOnLongClickListener {
            testFirebaseConnection()
            true
        }
    }

    private fun setupViews() {
        binding.ingresar.setOnClickListener {
            val email = binding.email.text.toString().trim()
            val password = binding.Password.text.toString().trim()

            when {
                email.isEmpty() || password.isEmpty() ->
                    showError("Por favor, complete todos los campos")
                !isValidEmail(email) ->
                    showError("Por favor, ingrese un correo electrónico válido")
                !isInternetAvailable() ->
                    showError("Sin conexión a Internet. Verifica tu conexión")
                else -> loginUser(email, password)
            }
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, Registrar_Activity::class.java))
        }
        binding.tvRecover.setOnClickListener {
            startActivity(Intent(this, Recuperar_Activity::class.java))
        }
    }

    private fun isInternetAvailable(): Boolean {
        return try {
            val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (e: Exception) {
            Log.e("NetworkCheck", "Error verificando conexión: ${e.message}")
            false
        }
    }

    private fun loginUser(email: String, password: String, attempt: Int = 1) {
        if (attempt > 3) {
            showError("Demasiados intentos fallidos. Intenta más tarde")
            return
        }

        showProgress(true)
        binding.ingresar.isEnabled = false

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                showProgress(false)
                binding.ingresar.isEnabled = true

                if (task.isSuccessful) {
                    handleSuccessfulLogin()
                } else {
                    handleLoginError(task.exception, email, password, attempt)
                }
            }

        setupTimeoutHandler()
    }

    private fun handleSuccessfulLogin() {
        val user = auth.currentUser
        if (user != null) {
            checkUserRoleAndRedirect(user.uid)
        } else {
            showError("Error inesperado al obtener datos del usuario")
        }
    }

    private fun handleLoginError(exception: Exception?, email: String, password: String, attempt: Int) {
        val errorMessage = when {
            exception is FirebaseNetworkException -> {
                if (!isInternetAvailable()) {
                    "Sin conexión a Internet. Verifica tu conexión"
                } else {
                    Handler(Looper.getMainLooper()).postDelayed({
                        loginUser(email, password, attempt + 1)
                    }, 2000)
                    "Problema de conexión. Intentando nuevamente (${attempt}/3)..."
                }
            }
            exception is FirebaseTooManyRequestsException -> "Demasiados intentos. Intenta más tarde"
            else -> "Error al iniciar sesión: ${exception?.message ?: "Error desconocido"}"
        }

        if (exception !is FirebaseNetworkException || !isInternetAvailable()) {
            showError(errorMessage)
        }
    }

    private fun setupTimeoutHandler() {
        Handler(Looper.getMainLooper()).postDelayed({
            if (!binding.ingresar.isEnabled) {
                showError("Tiempo de espera agotado. Verifica tu conexión")
                showProgress(false)
                binding.ingresar.isEnabled = true
            }
        }, 15000)
    }

    private fun checkUserRoleAndRedirect(userId: String) {
        showProgress(true)

        database.reference.child("users").child(userId).get()
            .addOnSuccessListener { snapshot ->
                showProgress(false)
                if (snapshot.exists()) {
                    redirectToHome()
                } else {
                    handleMissingUserData()
                }
            }
            .addOnFailureListener { error ->
                showProgress(false)
                showError("Error al verificar rol: ${error.message}")
                auth.signOut()
            }
    }

    private fun redirectToHome() {
        startActivity(Intent(this, Home_Activity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun handleMissingUserData() {
        showError("Datos de usuario no encontrados")
        auth.signOut()
    }

    private fun setupPasswordToggles() {
        binding.Password.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                if (event.rawX >= (binding.Password.right - binding.Password.compoundDrawables[2].bounds.width())) {
                    toggleLoginPasswordVisibility()
                    return@setOnTouchListener true
                }
            }
            false
        }
    }

    private fun toggleLoginPasswordVisibility() {
        isLoginPasswordVisible = !isLoginPasswordVisible
        updatePasswordVisibility(binding.Password, isLoginPasswordVisible)
    }

    private fun updatePasswordVisibility(editText: com.google.android.material.textfield.TextInputEditText, isVisible: Boolean) {
        val drawable = if (isVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off
        editText.setCompoundDrawablesWithIntrinsicBounds(null, null, ContextCompat.getDrawable(this, drawable), null)
        editText.inputType = if (isVisible) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        editText.setSelection(editText.text?.length ?: 0)
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun showProgress(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun clearLoginFields() {
        binding.email.text?.clear()
        binding.Password.text?.clear()
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.e("Login_Activity", message)
    }

    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.i("Login_Activity", message)
    }

    private fun testFirebaseConnection() {
        Toast.makeText(this, "Probando conexión con Firebase...", Toast.LENGTH_SHORT).show()

        auth.signInWithEmailAndPassword("test@test.com", "wrongpassword")
            .addOnCompleteListener { task ->
                when {
                    task.exception is FirebaseNetworkException -> {
                        val errorMsg = if (isInternetAvailable())
                            "Conexión a Internet OK pero falla con Firebase"
                        else
                            "Sin conexión a Internet"
                        Log.e("FirebaseTest", errorMsg)
                        showError("Diagnóstico: $errorMsg")
                    }
                    task.exception?.message?.contains("password") == true -> {
                        Log.i("FirebaseTest", "Conexión a Firebase OK (error esperado por credenciales incorrectas)")
                        showSuccess("Conexión a Firebase funciona correctamente")
                    }
                    else -> {
                        Log.e("FirebaseTest", "Error inesperado: ${task.exception?.message}")
                        showError("Diagnóstico: ${task.exception?.message}")
                    }
                }
            }
    }
}