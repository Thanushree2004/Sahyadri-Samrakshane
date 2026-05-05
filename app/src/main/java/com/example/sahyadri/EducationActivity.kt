package com.example.sahyadri

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class EducationActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_education)

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }
}
