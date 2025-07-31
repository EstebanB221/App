package com.adso.estiloslili

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class Contactos_Activity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private var isEditing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contactos)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupBackButton()
        checkAdminStatus()
        loadSocialLinks()
    }

    private fun setupBackButton() {
        findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabBackToHome).setOnClickListener {
            val intent = Intent(this, Home_Activity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }
    }

    private fun checkAdminStatus() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            database.reference.child("users").child(currentUser.uid)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val isAdmin = snapshot.child("isAdmin").getValue(Boolean::class.java) ?: false
                        findViewById<MaterialButton>(R.id.btnEditSocial).visibility =
                            if (isAdmin) View.VISIBLE else View.GONE
                        setupEditButton()
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Toast.makeText(this@Contactos_Activity, "Error al verificar estado de administrador", Toast.LENGTH_SHORT).show()
                    }
                })
        }
    }

    private fun setupEditButton() {
        val editButton = findViewById<MaterialButton>(R.id.btnEditSocial)
        editButton.setOnClickListener {
            isEditing = !isEditing
            toggleEditMode()
            editButton.text = if (isEditing) "Guardar" else "Editar"
        }
    }

    private fun toggleEditMode() {
        // Alternar entre TextView y TextInputLayout para cada red social
        toggleFieldVisibility(R.id.tvFacebookLink, R.id.tilFacebookLink, R.id.etFacebookLink)
        toggleFieldVisibility(R.id.tvInstagramLink, R.id.tilInstagramLink, R.id.etInstagramLink)
        toggleFieldVisibility(R.id.tvWhatsAppLink, R.id.tilWhatsAppLink, R.id.etWhatsAppLink)

        if (!isEditing) {
            saveSocialLinks()
        }
    }

    private fun toggleFieldVisibility(textViewId: Int, textInputLayoutId: Int, editTextId: Int) {
        val textView = findViewById<TextView>(textViewId)
        val textInputLayout = findViewById<com.google.android.material.textfield.TextInputLayout>(textInputLayoutId)
        val editText = findViewById<EditText>(editTextId)

        if (isEditing) {
            editText.setText(textView.text)
            textView.visibility = View.GONE
            textInputLayout.visibility = View.VISIBLE
        } else {
            textView.text = editText.text.toString()
            textInputLayout.visibility = View.GONE
            textView.visibility = View.VISIBLE
        }
    }

    private fun loadSocialLinks() {
        database.reference.child("socialLinks").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    findViewById<TextView>(R.id.tvFacebookLink).text = snapshot.child("facebook").value.toString()
                    findViewById<TextView>(R.id.tvInstagramLink).text = snapshot.child("instagram").value.toString()
                    findViewById<TextView>(R.id.tvWhatsAppLink).text = snapshot.child("whatsapp").value.toString()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@Contactos_Activity, "Error al cargar enlaces sociales", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun saveSocialLinks() {
        val facebook = findViewById<EditText>(R.id.etFacebookLink).text.toString().trim()
        val instagram = findViewById<EditText>(R.id.etInstagramLink).text.toString().trim()
        val whatsapp = findViewById<EditText>(R.id.etWhatsAppLink).text.toString().trim()

        // Validaciones
        if (facebook.isEmpty() || instagram.isEmpty() || whatsapp.isEmpty()) {
            Toast.makeText(this, "Todos los campos son requeridos", Toast.LENGTH_SHORT).show()
            return
        }

        val updates = hashMapOf(
            "facebook" to facebook,
            "instagram" to instagram,
            "whatsapp" to whatsapp
        )

        database.reference.child("socialLinks").updateChildren(updates as Map<String, Any>)
            .addOnSuccessListener {
                Toast.makeText(this, "Enlaces actualizados correctamente", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al actualizar: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}