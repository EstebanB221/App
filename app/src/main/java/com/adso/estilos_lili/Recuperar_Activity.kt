package com.adso.estiloslili

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adso.estiloslili.databinding.ActivityRecuperarBinding
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

class Recuperar_Activity : AppCompatActivity() {

    private lateinit var binding: ActivityRecuperarBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecuperarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicializar Firebase con manejo de errores
        try {
            auth = Firebase.auth
        } catch (e: Exception) {
            Log.e("FirebaseInit", "Error inicializando Firebase: ${e.message}")
            showError("Error inicializando la aplicación. Reinicia la app.")
            finish()
            return
        }

        setupViews()
    }

    private fun setupViews() {
        binding.recuperarButton.setOnClickListener {
            val email = binding.recEmail.text.toString().trim()
            when {
                email.isEmpty() -> showError("Por favor, ingrese un correo electrónico")
                !isValidEmail(email) -> showError("Ingrese un correo electrónico válido")
                !isInternetAvailable() -> showError("Sin conexión a Internet")
                else -> resetPassword(email)
            }
        }

        binding.backToLoginFromRec.setOnClickListener {
            finish()
        }
    }

    private fun isInternetAvailable(): Boolean {
        return try {
            val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (e: Exception) {
            Log.e("NetworkCheck", "Error verificando conexión: ${e.message}")
            false
        }
    }

    private fun resetPassword(email: String) {
        showProgress(true)
        binding.recuperarButton.isEnabled = false

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener(this) { task ->
                showProgress(false)
                binding.recuperarButton.isEnabled = true

                if (task.isSuccessful) {
                    showSuccess("Enlace de recuperación enviado a $email")
                    finish()
                } else {
                    val errorMessage = when {
                        task.exception is FirebaseNetworkException -> {
                            if (!isInternetAvailable()) "Sin conexión a Internet"
                            else "Problema de conexión con el servidor"
                        }
                        else -> "Error al enviar enlace: ${task.exception?.message}"
                    }
                    showError(errorMessage)
                }
            }
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun showProgress(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.recoverLayout.alpha = if (show) 0.5f else 1f
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.e("Recover_Activity", message)
    }

    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.i("Recover_Activity", message)
    }
}