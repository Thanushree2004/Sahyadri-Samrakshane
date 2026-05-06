package com.example.sahyadri

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import java.io.File
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var spinner: Spinner
    private lateinit var btnSend: Button
    private lateinit var imageView: ImageView
    private lateinit var tvLatitude: TextView
    private lateinit var tvLongitude: TextView

    private var capturedImageUri: Uri? = null
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var selectedAlertType: String = ""

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var firestore: FirebaseFirestore

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && capturedImageUri != null) {
            imageView.setImageURI(capturedImageUri)
            Toast.makeText(this, R.string.photo_captured, Toast.LENGTH_SHORT).show()
            // Ensure location is being fetched or retry if not yet available
            if (latitude == null) fetchHighPrecisionLocation()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        firestore = FirebaseFirestore.getInstance()

        // Offline Persistence
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        firestore.firestoreSettings = settings

        initUI()
    }

    private fun initUI() {
        spinner = findViewById(R.id.spinner)
        btnSend = findViewById(R.id.btnSend)
        imageView = findViewById(R.id.imageView)
        tvLatitude = findViewById(R.id.tvLatitude)
        tvLongitude = findViewById(R.id.tvLongitude)

        setupSpinner()

        findViewById<Button>(R.id.btnCamera).setOnClickListener { 
            checkPermissionsAndLaunch() 
        }
        
        findViewById<Button>(R.id.btnViewStatus).setOnClickListener {
            startActivity(Intent(this, AlertStatusActivity::class.java))
        }
        findViewById<Button>(R.id.btnEducation).setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }
        btnSend.setOnClickListener { sendAlert() }
    }

    private fun checkPermissionsAndLaunch() {
        val cameraPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        val locationPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)

        if (cameraPerm == PackageManager.PERMISSION_GRANTED && locationPerm == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
            fetchHighPrecisionLocation() 
        } else {
            ActivityCompat.requestPermissions(
                this, 
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION), 
                1001
            )
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            val cameraGranted = grantResults.getOrNull(0) == PackageManager.PERMISSION_GRANTED
            val locationGranted = grantResults.getOrNull(1) == PackageManager.PERMISSION_GRANTED
            
            if (cameraGranted) {
                launchCamera()
            }
            if (locationGranted) {
                fetchHighPrecisionLocation()
            }
        }
    }

    private fun fetchHighPrecisionLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        tvLatitude.text = getString(R.string.location_loading)
        tvLongitude.text = ""

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                location?.let {
                    latitude = it.latitude
                    longitude = it.longitude
                    tvLatitude.text = getString(R.string.latitude_label, latitude)
                    tvLongitude.text = getString(R.string.longitude_label, longitude)
                } ?: run {
                    tvLatitude.text = getString(R.string.latitude_empty)
                    tvLongitude.text = getString(R.string.longitude_empty)
                    Toast.makeText(this, R.string.location_error, Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                tvLatitude.text = getString(R.string.latitude_empty)
                tvLongitude.text = getString(R.string.longitude_empty)
            }
    }

    private fun launchCamera() {
        val file = File(getExternalFilesDir(null), "alert_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "${packageName}.provider", file)
        capturedImageUri = uri
        takePictureLauncher.launch(uri)
    }

    private fun sendAlert() {
        if (selectedAlertType.isEmpty() || capturedImageUri == null || latitude == null) {
            val errorMsg = when {
                selectedAlertType.isEmpty() -> getString(R.string.error_select_type)
                capturedImageUri == null -> getString(R.string.error_capture_photo)
                latitude == null -> getString(R.string.error_get_location)
                else -> "Complete all fields first"
            }
            Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show()
            return
        }

        val alert = hashMapOf(
            "alertType" to selectedAlertType,
            "latitude" to latitude,
            "longitude" to longitude,
            "status" to "Reported",
            "timestamp" to System.currentTimeMillis()
        )

        btnSend.isEnabled = false
        btnSend.text = getString(R.string.btn_sending)

        firestore.collection("alerts").add(alert)
            .addOnSuccessListener {
                Toast.makeText(this, R.string.alert_sent_success, Toast.LENGTH_LONG).show()
                resetForm()
            }
            .addOnFailureListener {
                Toast.makeText(this, R.string.alert_sync_later, Toast.LENGTH_LONG).show()
                resetForm()
            }
    }

    private fun resetForm() {
        latitude = null; longitude = null; capturedImageUri = null
        imageView.setImageDrawable(null)
        tvLatitude.text = getString(R.string.latitude_empty)
        tvLongitude.text = getString(R.string.longitude_empty)
        spinner.setSelection(0)
        btnSend.isEnabled = true
        btnSend.text = getString(R.string.btn_send_alert)
    }

    private fun setupSpinner() {
        val types = listOf("Select Alert Type", "Forest Fire", "Landslide", "Illegal Tree Cutting", "Wildlife Sighting")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, types)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                selectedAlertType = if (pos == 0) "" else types[pos]
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
    }
}
