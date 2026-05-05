package com.example.sahyadri

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var spinner: Spinner
    private lateinit var btnCamera: Button
    private lateinit var btnLocation: Button
    private lateinit var btnSend: Button
    private lateinit var btnViewStatus: Button
    private lateinit var btnEducation: Button
    private lateinit var imageView: ImageView
    private lateinit var tvLatitude: TextView
    private lateinit var tvLongitude: TextView

    private var capturedImageUri: Uri? = null
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var selectedAlertType: String = ""

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var firestore: FirebaseFirestore

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && capturedImageUri != null) {
                imageView.setImageURI(capturedImageUri)
                Toast.makeText(this, R.string.photo_captured, Toast.LENGTH_SHORT).show()
                // Requirement: Automatic capture of coordinate when photo is taken
                fetchLocation()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // UI Binding
        spinner = findViewById(R.id.spinner)
        btnCamera = findViewById(R.id.btnCamera)
        btnLocation = findViewById(R.id.btnLocation)
        btnSend = findViewById(R.id.btnSend)
        btnViewStatus = findViewById(R.id.btnViewStatus)
        btnEducation = findViewById(R.id.btnEducation)
        imageView = findViewById(R.id.imageView)
        tvLatitude = findViewById(R.id.tvLatitude)
        tvLongitude = findViewById(R.id.tvLongitude)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        // Firestore setup with offline persistence (Requirement: Work with low signal)
        firestore = FirebaseFirestore.getInstance()
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        firestore.firestoreSettings = settings

        setupSpinner()
        setupButtons()
    }

    private fun fetchLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                1001
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                latitude = location.latitude
                longitude = location.longitude
                tvLatitude.text = getString(R.string.latitude_label, latitude)
                tvLongitude.text = getString(R.string.longitude_label, longitude)
                Toast.makeText(this, R.string.location_captured, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.location_error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupSpinner() {
        val alertTypes = listOf(
            "Select Alert Type",
            "Forest Fire",
            "Landslide",
            "Illegal Tree Cutting",
            "Wildlife Sighting"
        )

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, alertTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                selectedAlertType = if (pos == 0) "" else alertTypes[pos]
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupButtons() {
        btnCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 1002)
            }
        }

        btnLocation.setOnClickListener {
            fetchLocation()
        }

        btnViewStatus.setOnClickListener {
            startActivity(Intent(this, AlertStatusActivity::class.java))
        }

        btnEducation.setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }

        btnSend.setOnClickListener {
            sendAlert()
        }
    }

    private fun launchCamera() {
        val storageDir = getExternalFilesDir(null) ?: return
        val file = File(
            storageDir,
            "alert_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        )

        val uri = FileProvider.getUriForFile(this, "${packageName}.provider", file)
        capturedImageUri = uri
        takePictureLauncher.launch(uri)
    }

    private fun sendAlert() {
        if (selectedAlertType.isEmpty()) {
            Toast.makeText(this, R.string.error_select_type, Toast.LENGTH_SHORT).show()
            return
        }
        if (capturedImageUri == null) {
            Toast.makeText(this, R.string.error_capture_photo, Toast.LENGTH_SHORT).show()
            return
        }
        if (latitude == null) {
            Toast.makeText(this, R.string.error_get_location, Toast.LENGTH_SHORT).show()
            return
        }

        val alert = hashMapOf(
            "alertType" to selectedAlertType,
            "latitude" to latitude,
            "longitude" to longitude,
            "status" to "Reported", // Initial Status: Reported (per Requirement)
            "timestamp" to System.currentTimeMillis(),
            "imageUri" to capturedImageUri.toString()
        )

        btnSend.isEnabled = false
        btnSend.setText(R.string.btn_sending)

        firestore.collection("alerts").add(alert)
            .addOnSuccessListener {
                Toast.makeText(this, R.string.alert_sent_success, Toast.LENGTH_LONG).show()
                resetForm()
            }
            .addOnFailureListener {
                // Requirement: Cache the report and send when signal returns. 
                // Firestore handles this automatically with persistence enabled.
                Toast.makeText(this, R.string.alert_sync_later, Toast.LENGTH_LONG).show()
                resetForm()
            }
    }

    private fun resetForm() {
        capturedImageUri = null
        latitude = null
        longitude = null
        selectedAlertType = ""
        imageView.setImageDrawable(null)
        tvLatitude.setText(R.string.latitude_empty)
        tvLongitude.setText(R.string.longitude_empty)
        spinner.setSelection(0)
        btnSend.isEnabled = true
        btnSend.setText(R.string.btn_send_alert)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            when (requestCode) {
                1001 -> fetchLocation()
                1002 -> launchCamera()
            }
        }
    }
}
