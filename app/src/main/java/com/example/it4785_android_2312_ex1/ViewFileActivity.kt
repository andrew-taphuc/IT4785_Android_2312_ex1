package com.example.it4785_android_2312_ex1

import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class ViewFileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_file)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val filePath = intent.getStringExtra("file_path") ?: return
        val fileType = intent.getStringExtra("file_type") ?: return

        val file = File(filePath)
        if (!file.exists()) {
            finish()
            return
        }

        supportActionBar?.title = file.name

        val imageView: ImageView = findViewById(R.id.imageView)
        val textView: TextView = findViewById(R.id.textView)

        when (fileType) {
            "text" -> {
                textView.visibility = TextView.VISIBLE
                imageView.visibility = ImageView.GONE
                try {
                    val content = file.readText()
                    textView.text = content
                } catch (e: Exception) {
                    textView.text = "Không thể đọc file: ${e.message}"
                }
            }
            "image" -> {
                imageView.visibility = ImageView.VISIBLE
                textView.visibility = TextView.GONE
                try {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    imageView.setImageBitmap(bitmap)
                } catch (e: Exception) {
                    textView.visibility = TextView.VISIBLE
                    textView.text = "Không thể hiển thị ảnh: ${e.message}"
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

