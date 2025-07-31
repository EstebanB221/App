package com.adso.estiloslili

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class Agenda_Activity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var citaAdapter: CitaAdapter
    private lateinit var database: FirebaseDatabase
    private val citasList = mutableListOf<Cita>()
    private var citasListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agenda)

        database = FirebaseDatabase.getInstance()

        // Set up back button
        val backButton: ImageButton = findViewById(R.id.fabBackToHome)
        backButton.setOnClickListener {
            navigateToHome()
        }

        setupRecyclerView()
        cargarCitas()
    }

    private fun navigateToHome() {
        val intent = Intent(this, Home_Activity::class.java)
        startActivity(intent)
        finish()
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recyclerViewCitas)
        recyclerView.layoutManager = LinearLayoutManager(this)
        citaAdapter = CitaAdapter(citasList) { cita, action ->
            when (action) {
                "rechazar" -> rechazarCita(cita)
                "aceptar" -> aceptarCita(cita)
            }
        }
        recyclerView.adapter = citaAdapter
    }

    private fun cargarCitas() {
        citasListener?.let { database.reference.child("citas").removeEventListener(it) }

        citasListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                citasList.clear()
                for (citaSnapshot in snapshot.children) {
                    val cita = citaSnapshot.getValue(Cita::class.java)
                    cita?.let {
                        it.id = citaSnapshot.key ?: ""
                        citasList.add(it)
                    }
                }
                citaAdapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@Agenda_Activity, "Error al cargar citas: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        }

        database.reference.child("citas").addValueEventListener(citasListener!!)
    }

    private fun rechazarCita(cita: Cita) {
        AlertDialog.Builder(this)
            .setTitle("Rechazar cita")
            .setMessage("¿Estás seguro de rechazar esta cita?")
            .setPositiveButton("Sí") { _, _ ->
                database.reference.child("citas").child(cita.id).removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Cita rechazada", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al rechazar cita: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun aceptarCita(cita: Cita) {
        AlertDialog.Builder(this)
            .setTitle("Aceptar cita")
            .setMessage("¿Confirmar esta cita?")
            .setPositiveButton("Sí") { _, _ ->
                database.reference.child("citas").child(cita.id).child("estado").setValue("aceptada")
                    .addOnSuccessListener {
                        Toast.makeText(this, "Cita aceptada", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al aceptar cita: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        citasListener?.let { database.reference.child("citas").removeEventListener(it) }
    }
}