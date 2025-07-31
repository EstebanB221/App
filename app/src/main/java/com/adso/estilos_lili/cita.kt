package com.adso.estiloslili

data class Cita(
    var id: String = "",
    val userId: String = "",
    val nombre: String = "",
    val email: String = "",
    val telefono: String = "",
    val tipoCita: String = "",
    val servicio: String = "",
    val fecha: String = "",
    val hora: String = "",
    val direccion: String = "",
    val estado: String = "pendiente", // Añadido el campo estado
    val fechaRegistro: String = "" // Cambiado a String para coincidir con Citas_Activity
)