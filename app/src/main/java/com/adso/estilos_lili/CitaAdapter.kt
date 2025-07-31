package com.adso.estiloslili

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CitaAdapter(
    private var citas: List<Cita>,
    private val onActionClick: (Cita, String) -> Unit // Cambiado para aceptar ambos tipos de acción
) : RecyclerView.Adapter<CitaAdapter.CitaViewHolder>() {

    inner class CitaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvNombre: TextView = itemView.findViewById(R.id.tvNombre)
        private val tvFecha: TextView = itemView.findViewById(R.id.tvFecha)
        private val tvHora: TextView = itemView.findViewById(R.id.tvHora)
        private val tvServicio: TextView = itemView.findViewById(R.id.tvServicio)
        private val btnAceptar: Button = itemView.findViewById(R.id.btnAceptar)
        private val btnRechazar: Button = itemView.findViewById(R.id.btnRechazar)

        fun bind(cita: Cita) {
            tvNombre.text = cita.nombre
            tvFecha.text = "Fecha: ${cita.fecha}"
            tvHora.text = "Hora: ${cita.hora}"
            tvServicio.text = "Servicio: ${cita.servicio}"

            btnAceptar.setOnClickListener { onActionClick(cita, "aceptar") }
            btnRechazar.setOnClickListener { onActionClick(cita, "rechazar") }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CitaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cita, parent, false)
        return CitaViewHolder(view)
    }

    override fun onBindViewHolder(holder: CitaViewHolder, position: Int) {
        holder.bind(citas[position])
    }

    override fun getItemCount(): Int = citas.size

    fun updateCitas(newCitas: List<Cita>) {
        citas = newCitas
        notifyDataSetChanged()
    }
}