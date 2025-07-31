package com.adso.estiloslili

import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.adso.estiloslili.databinding.ActivityMapsBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.*

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private companion object {
        private const val TAG = "MapsActivity"
        private const val DEFAULT_ZOOM_LEVEL = 15f
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
        private const val DEFAULT_LATITUDE = 5.7101389
        private const val DEFAULT_LONGITUDE = -72.9336944
    }

    private lateinit var binding: ActivityMapsBinding
    private lateinit var googleMap: GoogleMap
    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth
    private var currentMarkerPosition: LatLng? = null
    private var currentAddress: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicializar Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        setupUI()
        checkAdminStatus()
        checkPermissionsAndLoadMap()
        loadSavedLocation() // Cargar ubicación siempre
    }

    private fun setupUI() {
        binding.backButton.setOnClickListener { finish() }

        binding.btnSearch.setOnClickListener {
            val address = binding.etAddress.text.toString().trim()
            val department = binding.etDepartment.text.toString().trim()

            when {
                address.isEmpty() -> showError("Ingresa una dirección")
                department.isEmpty() -> showError("Ingresa un departamento")
                else -> searchLocation("$address, $department, Colombia")
            }
        }

        binding.btnSaveLocation.setOnClickListener {
            currentMarkerPosition?.let { position ->
                saveLocationToFirebase(position, currentAddress)
            } ?: showError("No hay ubicación seleccionada")
        }
    }

    private fun checkAdminStatus() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            database.reference.child("users").child(currentUser.uid)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val isAdmin = snapshot.child("isAdmin").getValue(Boolean::class.java) ?: false
                        updateUIVisibility(isAdmin)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.e(TAG, "Error al verificar admin: ${error.message}")
                        updateUIVisibility(false)
                    }
                })
        } else {
            updateUIVisibility(false)
        }
    }

    private fun updateUIVisibility(isAdmin: Boolean) {
        runOnUiThread {
            binding.searchContainer.visibility = if (isAdmin) View.VISIBLE else View.GONE
            binding.btnSaveLocation.visibility = if (isAdmin) View.VISIBLE else View.GONE

            // Solución más robusta para el layout del mapa
            val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as? SupportMapFragment
            mapFragment?.view?.let { mapView ->
                val params = mapView.layoutParams as? RelativeLayout.LayoutParams ?: RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT
                )

                if (isAdmin) {
                    params.addRule(RelativeLayout.BELOW, R.id.searchContainer)
                } else {
                    params.addRule(RelativeLayout.BELOW, 0)
                    params.topMargin = 0
                }

                mapView.layoutParams = params
            }
        }
    }

    private fun checkPermissionsAndLoadMap() {
        if (ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            loadMap()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun loadMap() {
        (supportFragmentManager.findFragmentById(R.id.map) as? SupportMapFragment)?.getMapAsync(this)
            ?: showError("Error al cargar el mapa")
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    loadMap()
                } else {
                    showError("Permisos de ubicación requeridos")
                }
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map.apply {
            try {
                uiSettings.apply {
                    isZoomControlsEnabled = true
                    isMyLocationButtonEnabled = true
                }

                if (hasLocationPermissions()) {
                    try {
                        isMyLocationEnabled = true
                    } catch (e: SecurityException) {
                        Log.e(TAG, "Error al activar ubicación: ${e.message}")
                    }
                }

                setOnMapClickListener { latLng ->
                    currentMarkerPosition = latLng
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val geocoder = Geocoder(this@MapsActivity, Locale.getDefault())
                            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                            val address = addresses?.get(0)?.getAddressLine(0) ?: "Ubicación desconocida"
                            currentAddress = address

                            withContext(Dispatchers.Main) {
                                updateMapWithLocation(latLng, address)
                                if (binding.searchContainer.visibility == View.VISIBLE) {
                                    binding.etAddress.setText(address.split(",")[0].trim())
                                    binding.etDepartment.setText(
                                        address.split(",").getOrNull(1)?.trim() ?: ""
                                    )
                                }
                            }
                        } catch (e: IOException) {
                            withContext(Dispatchers.Main) {
                                updateMapWithLocation(latLng, "Ubicación seleccionada")
                                showError("No se pudo obtener la dirección")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error en onMapReady: ${e.message}")
            }
        }
    }

    private fun hasLocationPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun loadSavedLocation() {
        database.reference.child("businessLocation").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val latitude = snapshot.child("latitude").getValue(Double::class.java) ?: DEFAULT_LATITUDE
                    val longitude = snapshot.child("longitude").getValue(Double::class.java) ?: DEFAULT_LONGITUDE
                    val address = snapshot.child("address").getValue(String::class.java) ?: ""

                    currentMarkerPosition = LatLng(latitude, longitude)
                    currentAddress = address

                    if (::googleMap.isInitialized) {
                        updateMapWithLocation(currentMarkerPosition!!, currentAddress)
                        if (binding.searchContainer.visibility == View.VISIBLE) {
                            binding.etAddress.setText(address.split(",")[0].trim())
                            binding.etDepartment.setText(
                                address.split(",").getOrNull(1)?.trim() ?: ""
                            )
                        }
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error cargando ubicación: ${error.message}")
            }
        })
    }

    private fun saveLocationToFirebase(position: LatLng, address: String) {
        val locationData = hashMapOf(
            "latitude" to position.latitude,
            "longitude" to position.longitude,
            "address" to address
        )

        database.reference.child("businessLocation").setValue(locationData)
            .addOnSuccessListener {
                showSuccess("Ubicación guardada correctamente")
            }
            .addOnFailureListener { e ->
                showError("Error guardando ubicación: ${e.message}")
            }
    }

    private fun searchLocation(fullAddress: String) {
        currentAddress = fullAddress
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val geocoder = Geocoder(this@MapsActivity, Locale.getDefault())
                val addresses = geocoder.getFromLocationName(fullAddress, 1)

                if (addresses.isNullOrEmpty()) {
                    withContext(Dispatchers.Main) { showError("Ubicación no encontrada") }
                    return@launch
                }

                val location = addresses[0]
                val latLng = LatLng(location.latitude, location.longitude).also {
                    currentMarkerPosition = it
                }

                withContext(Dispatchers.Main) {
                    updateMapWithLocation(latLng, fullAddress)
                    showSuccess("Ubicación encontrada")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { showError("Error buscando ubicación") }
                Log.e(TAG, "Error en geocodificación: ${e.message}")
            }
        }
    }

    private fun updateMapWithLocation(location: LatLng, address: String) {
        try {
            googleMap.clear()
            googleMap.addMarker(
                MarkerOptions()
                    .position(location)
                    .title("Ubicación actual")
                    .snippet(address)
            )?.showInfoWindow()

            googleMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(location, DEFAULT_ZOOM_LEVEL)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error actualizando mapa: ${e.message}")
        }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}