package com.example.myfirstapp

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            text = "مرحباً يا علي!"
            textSize = 22f
            textAlignment = TextView.TEXT_ALIGNMENT_CENTER
        }

        val button = Button(this).apply {
            text = "اضغط هنا"
            setOnClickListener {
                textView.text = "تم الضغط بنجاح!"
            }
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(40, 40, 40, 40)
            addView(textView)
            addView(button)
        }

        setContentView(layout)
    }
}
