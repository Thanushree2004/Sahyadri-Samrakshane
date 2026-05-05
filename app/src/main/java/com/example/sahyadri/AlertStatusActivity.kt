package com.example.sahyadri

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class AlertStatusActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var alertsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alert_status)

        firestore = FirebaseFirestore.getInstance()
        alertsContainer = findViewById(R.id.alertsContainer)

        fetchAlerts()
    }

    private fun fetchAlerts() {
        firestore.collection("alerts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                alertsContainer.removeAllViews()
                if (documents.isEmpty) {
                    showEmptyState()
                } else {
                    for (document in documents) {
                        val alertType = document.getString("alertType") ?: "Unknown"
                        val status = document.getString("status") ?: "N/A"
                        val timestamp = document.getLong("timestamp") ?: 0L
                        val lat = document.getDouble("latitude") ?: 0.0
                        val lon = document.getDouble("longitude") ?: 0.0

                        addAlertCard(alertType, status, timestamp, lat, lon)
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showEmptyState() {
        val tv = TextView(this)
        tv.setText(R.string.no_alerts)
        tv.gravity = Gravity.CENTER
        tv.setPadding(0, 100, 0, 0)
        alertsContainer.addView(tv)
    }

    private fun addAlertCard(type: String, status: String, time: Long, lat: Double, lon: Double) {
        val cardView = CardView(this)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 32)
        cardView.layoutParams = params
        cardView.radius = 16f
        cardView.cardElevation = 8f
        cardView.setCardBackgroundColor(Color.WHITE)
        cardView.setContentPadding(32, 32, 32, 32)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL

        val tvType = TextView(this)
        tvType.text = type
        tvType.textSize = 20f
        tvType.setTextColor(Color.parseColor("#2E7D32"))
        tvType.setPadding(0, 0, 0, 8)

        val tvStatus = TextView(this)
        tvStatus.text = getString(R.string.status_label, status)
        tvStatus.setTextColor(if (status == "Reported") Color.RED else Color.BLUE)
        tvStatus.setPadding(0, 0, 0, 4)

        val tvTime = TextView(this)
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        tvTime.text = getString(R.string.date_label, sdf.format(Date(time)))
        tvTime.textSize = 14f
        tvTime.setPadding(0, 0, 0, 4)

        val tvLoc = TextView(this)
        tvLoc.text = getString(R.string.location_display, lat, lon)
        tvLoc.textSize = 14f

        layout.addView(tvType)
        layout.addView(tvStatus)
        layout.addView(tvTime)
        layout.addView(tvLoc)

        cardView.addView(layout)
        alertsContainer.addView(cardView)
    }
}
