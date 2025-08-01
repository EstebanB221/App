package com.adso.estiloslili

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adso.estiloslili.databinding.ActivityRegistrarBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class Registrar_Activity : AppCompatActivity() {

    private var binding: ActivityRegistrarBinding? = null
    private var auth: FirebaseAuth? = null
    private var database: FirebaseDatabase? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("Registrar_Activity", "onCreate started")
        try {
            binding = ActivityRegistrarBinding.inflate(layoutInflater)
            setContentView(binding?.root ?: throw IllegalStateException("Binding root is null"))
            Log.d("Registrar_Activity", "View binding initialized successfully")
        } catch (e: Exception) {
            Log.e("Registrar_Activity", "Error inflating layout: ${e.message}", e)
            showError("Error al cargar la interfaz: ${e.message}")
            return
        }

        try {
            auth = Firebase.auth
            database = Firebase.database
            FirebaseDatabase.getInstance().setPersistenceEnabled(false)
            Log.d("Registrar_Activity", "Firebase initialized successfully")
        } catch (e: Exception) {
            Log.e("Registrar_Activity", "Error initializing Firebase: ${e.message}", e)
            showError("Error conectando con el servidor: ${e.message}")
        }

        setupViews()
    }

    private fun setupViews() {
        binding?.registrar?.setOnClickListener {
            Log.d("Registrar_Activity", "Registrar button clicked")
            val name = binding?.edtFullName?.text.toString().trim()
            val email = binding?.edtEmail?.text.toString().trim()
            val password = binding?.edtPassword?.text.toString().trim()
            val confirmPassword = binding?.edtConfirmPassword?.text.toString().trim()

            when {
                name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() ->
                    showError("Por favor, complete todos los campos")
                !isValidEmail(email) ->
                    showError("Por favor, ingrese un correo electrónico válido")
                password.length < 6 ->
                    showError("La contraseña debe tener al menos 6 caracteres")
                password != confirmPassword ->
                    showError("Las contraseñas no coinciden")
                else -> registerUser(name, email, password)
            }
        }

        binding?.tvLogin?.setOnClickListener {
            Log.d("Registrar_Activity", "Back to Login clicked")
            startActivity(Intent(this, Login_Activity::class.java))
            finish()
        }
    }

    private fun registerUser(name: String, email: String, password: String) {
        showProgress(true)
        binding?.registrar?.isEnabled = false

        auth?.createUserWithEmailAndPassword(email, password)
            ?.addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth?.currentUser
                    if (user != null) {
                        saveUserData(user.uid, name, email)
                    } else {
                        showError("Error inesperado al obtener datos del usuario")
                        showProgress(false)
                        binding?.registrar?.isEnabled = true
                    }
                } else {
                    Log.e("Registrar_Activity", "Registration failed: ${task.exception?.message}")
                    showError("Error al registrar: ${task.exception?.message ?: "Error desconocido"}")
                    showProgress(false)
                    binding?.registrar?.isEnabled = true
                }
            } ?: run {
            showError("Error de servidor. Intenta de nuevo más tarde.")
            Log.e("Registrar_Activity", "Firebase Auth is null")
            showProgress(false)
            binding?.registrar?.isEnabled = true
        }
    }

    private fun saveUserData(userId: String, name: String, email: String) {
        val userData = hashMapOf(
            "name" to name,
            "email" to email,
            "isAdmin" to false,
            "createdAt" to System.currentTimeMillis()
        )

        database?.reference?.child("users")?.child(userId)?.setValue(userData)
            ?.addOnSuccessListener {
                Log.d("Registrar_Activity", "User data saved successfully")
                showSuccess("Registro exitoso")
                startActivity(Intent(this, Login_Activity::class.java))
                finish()
            }
            ?.addOnFailureListener { e ->
                Log.e("Registrar_Activity", "Error saving user data: ${e.message}", e)
                showError("Error al guardar datos: ${e.message}")
                auth?.signOut()
                showProgress(false)
                binding?.registrar?.isEnabled = true
            } ?: run {
            showError("Error de servidor. No se pudo guardar el perfil.")
            Log.e("Registrar_Activity", "Firebase Database is null")
            showProgress(false)
            binding?.registrar?.isEnabled = true
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return try {
            android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
        } catch (e: Exception) {
            Log.e("Registrar_Activity", "Error validating email: ${e.message}", e)
            false
        }
    }

    private fun showProgress(show: Boolean) {
        try {
            binding?.progressBar?.visibility = if (show) View.VISIBLE else View.GONE

        } catch (e: Exception) {
            Log.e("Registrar_Activity", "Error showing/hiding progress: ${e.message}", e)
        }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.e("Registrar_Activity", message)
    }

    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.i("Registrar_Activity", message)
    }

    override fun onDestroy() {
        super.onDestroy()
        binding = null
        Log.d("Registrar_Activity", "onDestroy called")
    }
}