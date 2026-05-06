package com.example.sahyadri

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.graphics.toColorInt
import com.google.firebase.firestore.*

class AlertStatusActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alert_status)

        val container = findViewById<LinearLayout>(R.id.alertsContainer)

        FirebaseFirestore.getInstance().collection("alerts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                container.removeAllViews()
                value?.forEach { doc ->
                    val card = CardView(this).apply {
                        radius = 16f
                        cardElevation = 6f
                        setCardBackgroundColor(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {
                            setMargins(0, 0, 0, 30)
                        }
                    }
                    val layout = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(40, 40, 40, 40)
                    }
                    val title = TextView(this).apply {
                        text = doc.getString("alertType")
                        textSize = 18f
                        setTextColor("#2E7D32".toColorInt())
                    }
                    val statusText = doc.getString("status") ?: "Reported"
                    val status = TextView(this).apply {
                        text = getString(R.string.status_label, statusText)
                        setTextColor(if (statusText == "Reported") Color.RED else Color.BLUE)
                    }
                    layout.addView(title)
                    layout.addView(status)
                    card.addView(layout)
                    container.addView(card)
                }
            }
    }
}
