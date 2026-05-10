package com.example.timecapsule

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    // SharedPreferences key constants
    companion object {
        const val PREFS_NAME = "TimeCapsulePrefs"
        const val KEY_MESSAGE = "message"
        const val KEY_IMAGE_URI = "image_uri"
        const val KEY_UNLOCK_DATE = "unlock_date"
        const val KEY_MOOD = "mood"
        const val REQUEST_CODE_PICK_IMAGE = 1001
    }

    private lateinit var prefs: SharedPreferences
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // Views - Create Screen
    private lateinit var createScreen: View
    private lateinit var editMessage: EditText
    private lateinit var btnPickImage: Button
    private lateinit var btnPickDate: Button
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvSelectedImage: TextView
    private lateinit var btnMoodHappy: Button
    private lateinit var btnMoodSad: Button
    private lateinit var btnMoodExcited: Button
    private lateinit var btnSave: Button

    // Views - Locked Screen
    private lateinit var lockedScreen: View
    private lateinit var tvLockedMessage: TextView
    private lateinit var tvLockedDate: TextView

    // Views - Opened Screen
    private lateinit var openedScreen: View
    private lateinit var tvOpenedMessage: TextView
    private lateinit var tvOpenedMood: TextView
    private lateinit var imgOpened: ImageView
    private lateinit var btnReset: Button

    // State
    private var selectedImageUri: Uri? = null
    private var selectedDateMillis: Long = 0L
    private var selectedMood: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        bindViews()
        setupMoodButtons()

        // Decide which screen to show
        val savedDate = prefs.getLong(KEY_UNLOCK_DATE, 0L)
        val savedMessage = prefs.getString(KEY_MESSAGE, null)

        when {
            savedMessage == null -> {
                // No capsule saved yet — show create screen
                showCreateScreen()
            }
            System.currentTimeMillis() >= savedDate -> {
                // Date has passed — show opened screen
                showOpenedScreen()
            }
            else -> {
                // Capsule is sealed — show locked screen
                showLockedScreen(savedDate)
            }
        }

        setupSaveButton()
        setupResetButton()
    }

    // ---- View Binding ----

    private fun bindViews() {
        createScreen = findViewById(R.id.createScreen)
        editMessage = findViewById(R.id.editMessage)
        btnPickImage = findViewById(R.id.btnPickImage)
        btnPickDate = findViewById(R.id.btnPickDate)
        tvSelectedDate = findViewById(R.id.tvSelectedDate)
        tvSelectedImage = findViewById(R.id.tvSelectedImage)
        btnMoodHappy = findViewById(R.id.btnMoodHappy)
        btnMoodSad = findViewById(R.id.btnMoodSad)
        btnMoodExcited = findViewById(R.id.btnMoodExcited)
        btnSave = findViewById(R.id.btnSave)

        lockedScreen = findViewById(R.id.lockedScreen)
        tvLockedMessage = findViewById(R.id.tvLockedMessage)
        tvLockedDate = findViewById(R.id.tvLockedDate)

        openedScreen = findViewById(R.id.openedScreen)
        tvOpenedMessage = findViewById(R.id.tvOpenedMessage)
        tvOpenedMood = findViewById(R.id.tvOpenedMood)
        imgOpened = findViewById(R.id.imgOpened)
        btnReset = findViewById(R.id.btnReset)

        btnPickDate.setOnClickListener { showDatePicker() }
        btnPickImage.setOnClickListener { openImagePicker() }
    }

    // ---- Screen Visibility ----

    private fun showCreateScreen() {
        createScreen.visibility = View.VISIBLE
        lockedScreen.visibility = View.GONE
        openedScreen.visibility = View.GONE
    }

    private fun showLockedScreen(unlockDateMillis: Long) {
        createScreen.visibility = View.GONE
        lockedScreen.visibility = View.VISIBLE
        openedScreen.visibility = View.GONE

        val formattedDate = dateFormat.format(Date(unlockDateMillis))
        tvLockedDate.text = "Unlocks on: $formattedDate"
        tvLockedMessage.text = "🔒 Your time capsule is sealed.\nCome back on $formattedDate!"
    }

    private fun showOpenedScreen() {
        createScreen.visibility = View.GONE
        lockedScreen.visibility = View.GONE
        openedScreen.visibility = View.VISIBLE

        val message = prefs.getString(KEY_MESSAGE, "No message.") ?: "No message."
        val mood = prefs.getString(KEY_MOOD, "") ?: ""
        val imageUriString = prefs.getString(KEY_IMAGE_URI, null)

        tvOpenedMessage.text = message

        // Show mood with emoji
        tvOpenedMood.text = when (mood) {
            "happy" -> "Mood: 😊 Happy"
            "sad" -> "Mood: 😢 Sad"
            "excited" -> "Mood: 🎉 Excited"
            else -> "Mood: Not selected"
        }

        // Load image if saved
        if (imageUriString != null) {
            try {
                val uri = Uri.parse(imageUriString)
                imgOpened.setImageURI(uri)
                imgOpened.visibility = View.VISIBLE
            } catch (e: Exception) {
                imgOpened.visibility = View.GONE
            }
        } else {
            imgOpened.visibility = View.GONE
        }
    }

    // ---- Date Picker ----

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val selectedCalendar = Calendar.getInstance()
            selectedCalendar.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
            selectedCalendar.set(Calendar.MILLISECOND, 0)
            selectedDateMillis = selectedCalendar.timeInMillis

            val formatted = dateFormat.format(selectedCalendar.time)
            tvSelectedDate.text = "Unlock date: $formatted"
        }, year, month, day).show()
    }

    // ---- Image Picker ----

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, REQUEST_CODE_PICK_IMAGE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_PICK_IMAGE && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri != null) {
                selectedImageUri = uri
                tvSelectedImage.text = "Image selected ✓"

                // Grant persistent read permission so the URI works after app restart
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    // ---- Mood Selection ----

    private fun setupMoodButtons() {
        val moodButtons = listOf(btnMoodHappy, btnMoodSad, btnMoodExcited)

        btnMoodHappy.setOnClickListener {
            selectedMood = "happy"
            highlightMoodButton(btnMoodHappy, moodButtons)
        }
        btnMoodSad.setOnClickListener {
            selectedMood = "sad"
            highlightMoodButton(btnMoodSad, moodButtons)
        }
        btnMoodExcited.setOnClickListener {
            selectedMood = "excited"
            highlightMoodButton(btnMoodExcited, moodButtons)
        }
    }

    private fun highlightMoodButton(selected: Button, all: List<Button>) {
        all.forEach { btn ->
            btn.alpha = if (btn == selected) 1.0f else 0.5f
        }
    }

    // ---- Save Capsule ----

    private fun setupSaveButton() {
        btnSave.setOnClickListener {
            val message = editMessage.text.toString().trim()

            if (message.isEmpty()) {
                Toast.makeText(this, "Please write a message.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedDateMillis == 0L) {
                Toast.makeText(this, "Please select an unlock date.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedDateMillis <= System.currentTimeMillis()) {
                Toast.makeText(this, "Please select a future date.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save everything to SharedPreferences
            prefs.edit()
                .putString(KEY_MESSAGE, message)
                .putLong(KEY_UNLOCK_DATE, selectedDateMillis)
                .putString(KEY_MOOD, selectedMood)
                .putString(KEY_IMAGE_URI, selectedImageUri?.toString())
                .apply()

            Toast.makeText(this, "Time capsule sealed! 🔒", Toast.LENGTH_SHORT).show()
            showLockedScreen(selectedDateMillis)
        }
    }

    // ---- Reset / New Capsule ----

    private fun setupResetButton() {
        btnReset.setOnClickListener {
            // Clear all saved data
            prefs.edit().clear().apply()

            // Reset local state
            selectedImageUri = null
            selectedDateMillis = 0L
            selectedMood = ""
            editMessage.setText("")
            tvSelectedDate.text = ""
            tvSelectedImage.text = ""

            showCreateScreen()
        }
    }
}
