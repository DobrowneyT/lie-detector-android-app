package com.example.liedetectorolivia

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.example.liedetectorolivia.databinding.ActivityMainBinding
import java.util.concurrent.Executor
import kotlin.random.Random

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding

    private lateinit var sensorManager: SensorManager
    private var gyroscope: Sensor? = null
    private var accelerometer: Sensor? = null

    private var isDetecting = false
    private var detectionStartTime = 0L
    private val DETECTION_DURATION = 3000L // 3 seconds

    private var gyroscopeX = 0f
    private var gyroscopeY = 0f

    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    private val handler = Handler(Looper.getMainLooper())
    private var updateRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize sensors
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // Check if biometric is available
        checkBiometricSupport()

        // Setup biometric prompt
        setupBiometricPrompt()

        // Start button click listener
        binding.startButton.setOnClickListener {
            startDetection()
        }
    }

    private fun checkBiometricSupport() {
        val biometricManager = BiometricManager.from(this)
        when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                // Biometric is available
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                Toast.makeText(this, R.string.no_fingerprint_sensor, Toast.LENGTH_SHORT).show()
            }
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                Toast.makeText(this, R.string.fingerprint_sensor_unavailable, Toast.LENGTH_SHORT).show()
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                Toast.makeText(this, R.string.no_fingerprints_enrolled, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupBiometricPrompt() {
        executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    stopDetection()
                    Toast.makeText(applicationContext, getString(R.string.authentication_error, errString), Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // Fingerprint detected, start the detection process
                    beginDetectionSequence()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(applicationContext, R.string.authentication_failed, Toast.LENGTH_SHORT).show()
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.lie_detector_analysis))
            .setSubtitle(getString(R.string.hold_finger_on_sensor))
            .setDescription(getString(R.string.keep_finger_steady))
            .setNegativeButtonText(getString(R.string.cancel))
            .build()
    }

    private fun startDetection() {
        binding.resultText.text = ""
        binding.resultText.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent))

        // Register sensors
        gyroscope?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }

        // Show biometric prompt
        biometricPrompt.authenticate(promptInfo)
    }

    private fun beginDetectionSequence() {
        isDetecting = true
        detectionStartTime = System.currentTimeMillis()

        binding.statusText.text = getString(R.string.analyzing)
        binding.instructionText.text = getString(R.string.keep_finger_on_sensor_instruction)
        binding.startButton.isEnabled = false

        // Start graph animation
        binding.graphView.startAnimation()

        // Update progress
        updateRunnable = object : Runnable {
            override fun run() {
                if (isDetecting) {
                    val elapsed = System.currentTimeMillis() - detectionStartTime
                    val remaining = ((DETECTION_DURATION - elapsed) / 1000.0).toInt() + 1

                    if (elapsed >= DETECTION_DURATION) {
                        showResult()
                    } else {
                        binding.statusText.text = getString(R.string.analyzing_with_progress, remaining)
                        handler.postDelayed(this, Constants.ANIMATION_DELAY)
                    }
                }
            }
        }
        handler.post(updateRunnable!!)
    }

    private fun showResult() {
        isDetecting = false
        binding.graphView.stopAnimation()

        val prefs = getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val mode = prefs.getString(Constants.KEY_DETECTION_MODE, Constants.MODE_RANDOM) ?: Constants.MODE_RANDOM

        val result = when (mode) {
            Constants.MODE_RANDOM -> Random.nextBoolean()
            Constants.MODE_ALWAYS_TRUE -> true
            Constants.MODE_ALWAYS_LIE -> false
            Constants.MODE_GYROSCOPE -> detectViaGyroscope()
            else -> Random.nextBoolean()
        }

        displayResult(result)

        handler.postDelayed({
            binding.statusText.text = getString(R.string.ready)
            binding.instructionText.text = getString(R.string.press_start_to_begin)
            binding.startButton.isEnabled = true
        }, Constants.RESULT_DELAY)
    }

    private fun detectViaGyroscope(): Boolean {
        // If device is tilted right (positive Y rotation), return TRUE
        // If device is tilted left (negative Y rotation), return FALSE
        // If relatively flat, use random
        return when {
            gyroscopeY > Constants.GYROSCOPE_THRESHOLD -> true
            gyroscopeY < -Constants.GYROSCOPE_THRESHOLD -> false
            else -> Random.nextBoolean()
        }
    }

    private fun displayResult(isTruthful: Boolean) {
        if (isTruthful) {
            binding.resultText.text = getString(R.string.truth)
            binding.resultText.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
            binding.resultText.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_green_light))
        } else {
            binding.resultText.text = getString(R.string.lie_detected)
            binding.resultText.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
            binding.resultText.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_red_light))
        }
    }

    private fun stopDetection() {
        isDetecting = false
        binding.graphView.stopAnimation()
        binding.statusText.text = getString(R.string.ready)
        binding.instructionText.text = getString(R.string.press_start_to_begin)
        binding.startButton.isEnabled = true
        updateRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_GYROSCOPE -> {
                    gyroscopeX = it.values[0]
                    gyroscopeY = it.values[1]
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    // Can use accelerometer data if needed
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this app
    }

    override fun onResume() {
        super.onResume()
        // Sensors are registered when detection starts
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        stopDetection()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}