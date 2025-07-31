package com.adso.estiloslili

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class Citas_Activity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_citas)

        // Configurar botones
        val backButton: ImageButton = findViewById(R.id.fabBackToHome)
        backButton.setOnClickListener { navigateToHome() }

        val buttonSchedule: Button = findViewById(R.id.btnSchedule)
        buttonSchedule.setOnClickListener {
            if (validateForm()) {
                scheduleAppointment()
            }
        }

        val buttonCancel: Button = findViewById(R.id.btnCancel)
        buttonCancel.setOnClickListener { navigateToHome() }

        database = FirebaseDatabase.getInstance().reference.child("citas")
        setupSpinners()
        setupDatePicker()
        setupTimePicker()
    }

    private fun navigateToHome() {
        finish()
    }

    private fun setupSpinners() {
        val spinnerAppointmentType: Spinner = findViewById(R.id.spinnerAppointmentType)
        val spinnerService: Spinner = findViewById(R.id.spinnerService)
        val editTextAddress: EditText = findViewById(R.id.editTextAddress)

        val tiposCita = arrayOf("Seleccione servicio", "Salon", "Domicilio")
        val tipoCitaAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, tiposCita)
        tipoCitaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerAppointmentType.adapter = tipoCitaAdapter

        val servicios = arrayOf("Seleccione servicio", "Tinte", "Corte hombre", "Corte mujer", "Peinado", "Keratina")
        val servicioAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, servicios)
        servicioAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerService.adapter = servicioAdapter

        // Listener para el spinner de tipo de cita
        spinnerAppointmentType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                when (parent.getItemAtPosition(position).toString()) {
                    "Salon" -> {
                        editTextAddress.isEnabled = false
                        editTextAddress.setText("") // Clear address field
                        editTextAddress.hint = "No requerido para cita en salón"
                    }
                    "Domicilio" -> {
                        editTextAddress.isEnabled = true
                        editTextAddress.hint = "Ingrese su dirección"
                    }
                    else -> {
                        editTextAddress.isEnabled = false
                        editTextAddress.setText("")
                        editTextAddress.hint = "Seleccione un tipo de cita"
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                editTextAddress.isEnabled = false
                editTextAddress.setText("")
                editTextAddress.hint = "Seleccione un tipo de cita"
            }
        }
    }

    private fun setupDatePicker() {
        val editTextDate: EditText = findViewById(R.id.editTextDate)
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            updateDateInView()
        }

        editTextDate.setOnClickListener {
            DatePickerDialog(
                this,
                dateSetListener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun updateDateInView() {
        val editTextDate: EditText = findViewById(R.id.editTextDate)
        val myFormat = "dd/MM/yyyy"
        val sdf = SimpleDateFormat(myFormat, Locale.getDefault())
        editTextDate.setText(sdf.format(calendar.time))
    }

    private fun setupTimePicker() {
        val editTextTime: EditText = findViewById(R.id.editTextTime)
        val timeSetListener = TimePickerDialog.OnTimeSetListener { _, hourOfDay, minute ->
            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
            calendar.set(Calendar.MINUTE, minute)
            updateTimeInView()
        }

        editTextTime.setOnClickListener {
            TimePickerDialog(
                this,
                timeSetListener,
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            ).show()
        }
    }

    private fun updateTimeInView() {
        val editTextTime: EditText = findViewById(R.id.editTextTime)
        val myFormat = "HH:mm"
        val sdf = SimpleDateFormat(myFormat, Locale.getDefault())
        editTextTime.setText(sdf.format(calendar.time))
    }

    private fun validateForm(): Boolean {
        val editTextName: EditText = findViewById(R.id.editTextName)
        val editTextEmail: EditText = findViewById(R.id.editTextEmail)
        val editTextPhone: EditText = findViewById(R.id.editTextPhone)
        val editTextDate: EditText = findViewById(R.id.editTextDate)
        val editTextTime: EditText = findViewById(R.id.editTextTime)
        val editTextAddress: EditText = findViewById(R.id.editTextAddress)
        val spinnerAppointmentType: Spinner = findViewById(R.id.spinnerAppointmentType)
        val spinnerService: Spinner = findViewById(R.id.spinnerService)

        if (editTextName.text.toString().trim().isEmpty()) {
            editTextName.error = "Nombre requerido"
            return false
        }
        if (editTextEmail.text.toString().trim().isEmpty()) {
            editTextEmail.error = "Email requerido"
            return false
        }
        if (editTextPhone.text.toString().trim().isEmpty()) {
            editTextPhone.error = "Teléfono requerido"
            return false
        }
        if (editTextDate.text.toString().isEmpty()) {
            Toast.makeText(this, "Selecciona una fecha", Toast.LENGTH_SHORT).show()
            return false
        }
        if (editTextTime.text.toString().isEmpty()) {
            Toast.makeText(this, "Selecciona una hora", Toast.LENGTH_SHORT).show()
            return false
        }
        if (spinnerAppointmentType.selectedItem.toString() == "Seleccione servicio") {
            Toast.makeText(this, "Selecciona un tipo de cita", Toast.LENGTH_SHORT).show()
            return false
        }
        if (spinnerService.selectedItem.toString() == "Seleccione servicio") {
            Toast.makeText(this, "Selecciona un servicio", Toast.LENGTH_SHORT).show()
            return false
        }
        if (spinnerAppointmentType.selectedItem.toString() == "Domicilio" && editTextAddress.text.toString().trim().isEmpty()) {
            editTextAddress.error = "Dirección requerida para cita a domicilio"
            return false
        }
        return true
    }

    private fun scheduleAppointment() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            showError("Debes iniciar sesión para agendar citas")
            return
        }

        val editTextName: EditText = findViewById(R.id.editTextName)
        val editTextEmail: EditText = findViewById(R.id.editTextEmail)
        val editTextPhone: EditText = findViewById(R.id.editTextPhone)
        val spinnerAppointmentType: Spinner = findViewById(R.id.spinnerAppointmentType)
        val spinnerService: Spinner = findViewById(R.id.spinnerService)
        val editTextDate: EditText = findViewById(R.id.editTextDate)
        val editTextTime: EditText = findViewById(R.id.editTextTime)
        val editTextAddress: EditText = findViewById(R.id.editTextAddress)

        val cita = Cita(
            userId = user.uid,
            nombre = editTextName.text.toString().trim(),
            email = editTextEmail.text.toString().trim(),
            telefono = editTextPhone.text.toString().trim(),
            tipoCita = spinnerAppointmentType.selectedItem.toString(),
            servicio = spinnerService.selectedItem.toString(),
            fecha = editTextDate.text.toString(),
            hora = editTextTime.text.toString(),
            direccion = if (spinnerAppointmentType.selectedItem.toString() == "Salon") "" else editTextAddress.text.toString().trim(),
            estado = "pendiente",
            fechaRegistro = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        )

        val citaId = database.push().key ?: return

        database.child(citaId).setValue(cita)
            .addOnSuccessListener {
                Toast.makeText(this, "Cita agendada exitosamente", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al agendar la cita: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}