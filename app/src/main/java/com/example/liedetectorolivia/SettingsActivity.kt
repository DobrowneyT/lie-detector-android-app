package com.example.liedetectorolivia

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.liedetectorolivia.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.detection_settings)

        val prefs = getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val savedMode = prefs.getString(Constants.KEY_DETECTION_MODE, Constants.MODE_RANDOM) ?: Constants.MODE_RANDOM

        when (savedMode) {
            Constants.MODE_RANDOM -> binding.radioRandom.isChecked = true
            Constants.MODE_ALWAYS_TRUE -> binding.radioAlwaysTrue.isChecked = true
            Constants.MODE_ALWAYS_LIE -> binding.radioAlwaysLie.isChecked = true
            Constants.MODE_GYROSCOPE -> binding.radioGyroscope.isChecked = true
        }

        binding.radioGroup.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.radioRandom -> Constants.MODE_RANDOM
                R.id.radioAlwaysTrue -> Constants.MODE_ALWAYS_TRUE
                R.id.radioAlwaysLie -> Constants.MODE_ALWAYS_LIE
                R.id.radioGyroscope -> Constants.MODE_GYROSCOPE
                else -> Constants.MODE_RANDOM
            }

            prefs.edit().putString(Constants.KEY_DETECTION_MODE, mode).apply()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}