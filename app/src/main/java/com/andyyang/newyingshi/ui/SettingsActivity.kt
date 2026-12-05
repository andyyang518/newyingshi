package com.andyyang.newyingshi.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.andyyang.newyingshi.App
import com.andyyang.newyingshi.R
import com.andyyang.newyingshi.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val store = App.from(this).configStore
        binding.etConfigUrl.setText(store.configUrl)

        binding.btnSave.setOnClickListener {
            val value = binding.etConfigUrl.text.toString().trim()
            if (!value.startsWith("http://") && !value.startsWith("https://")) {
                Toast.makeText(this, "请输入 http/https 地址", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            store.configUrl = value
            Toast.makeText(this, R.string.config_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
