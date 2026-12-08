package com.example.cozycoco

import android.app.DatePickerDialog
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.Calendar
import java.util.Locale

// A class that holds the user's information
class ProfileUser(
    val username: String,
    val bio: String,
    val email: String,
    val birthday: String
)

// ProfileActivity inherits from AppCompatActivity
class ProfileActivity : AppCompatActivity() {

    private lateinit var imgAvatar: ImageView
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // What is currently shown on the screen
    private var user = ProfileUser("", "", "", "")

    // Runs after the user picks a picture
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imgAvatar.setPadding(0, 0, 0, 0)
            imgAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
            imgAvatar.clipToOutline = true
            imgAvatar.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        loadUser()
        setUpButtons()
        setUpBottomNav()
    }

    // Uses "guest" when nobody is logged in
    private fun userId(): String {
        return auth.currentUser?.uid ?: "guest"
    }

    // Gets the user's details from Firestore
    private fun loadUser() {
        db.collection("users")
            .document(userId())
            .get()
            .addOnSuccessListener { document ->
                user = ProfileUser(
                    document.getString("username") ?: "berryproductive",
                    document.getString("bio") ?: "Write something about yourself.",
                    auth.currentUser?.email ?: document.getString("email") ?: "",
                    document.getString("birthday") ?: ""
                )
                showUser(user)
            }
            .addOnFailureListener { error ->
                showMessage("Could not load: ${error.message}")
            }
    }

    // Puts the user's information on the screen
    private fun showUser(user: ProfileUser) {
        findViewById<TextView>(R.id.txtUsername).text = user.username
        findViewById<TextView>(R.id.txtBio).text = user.bio
        findViewById<TextView>(R.id.txtEmail).text = user.email
        findViewById<TextView>(R.id.txtBirthday).text = user.birthday
    }

    private fun setUpButtons() {
        imgAvatar = findViewById(R.id.imgAvatar)

        findViewById<ImageButton>(R.id.btnEditProfile).setOnClickListener {
            openEditDialog()
        }

//        findViewById<Button>(R.id.btnSettings).setOnClickListener {
//            startActivity(Intent(this, SettingsActivity::class.java))
//        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            // Signs out, then closes the app
            auth.signOut()
            finishAffinity()
        }
    }

    // Custom dialog box for editing the profile
    private fun openEditDialog() {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.edit_profile_dialogbox)

        val edtUsername = dialog.findViewById<EditText>(R.id.edtUsername)
        val edtBio = dialog.findViewById<EditText>(R.id.edtBio)
        val edtEmail = dialog.findViewById<EditText>(R.id.edtEmail)
        val edtBirthday = dialog.findViewById<EditText>(R.id.edtBirthday)

        // Show the current information
        edtUsername.setText(user.username)
        edtBio.setText(user.bio)
        edtEmail.setText(user.email)
        edtBirthday.setText(user.birthday)

        edtBirthday.setOnClickListener {
            pickDate(edtBirthday)
        }
        dialog.findViewById<Button>(R.id.btnChangePhoto).setOnClickListener {
            pickImage.launch("image/*")
        }
        dialog.findViewById<Button>(R.id.btnCancelEdit).setOnClickListener {
            dialog.dismiss()
        }
        dialog.findViewById<Button>(R.id.btnSaveEdit).setOnClickListener {
            // An empty username or email keeps the old one
            val username = edtUsername.text.toString().trim().ifEmpty { user.username }
            val email = edtEmail.text.toString().trim().ifEmpty { user.email }

            saveProfile(
                username,
                edtBio.text.toString().trim(),
                email,
                edtBirthday.text.toString()
            )

            // A logged-in user must confirm a new email first
            if (auth.currentUser != null && email != user.email) {
                changeEmail(email)
            }
            dialog.dismiss()
        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    // Calendar popup. Saves the date like 2008-11-10
    private fun pickDate(edtBirthday: EditText) {
        val today = Calendar.getInstance()
        var year = today.get(Calendar.YEAR)
        var month = today.get(Calendar.MONTH)
        var day = today.get(Calendar.DAY_OF_MONTH)

        // Start on the saved birthday if there is one
        val parts = edtBirthday.text.toString().split("-")
        if (parts.size == 3) {
            year = parts[0].toIntOrNull() ?: year
            month = (parts[1].toIntOrNull() ?: (month + 1)) - 1
            day = parts[2].toIntOrNull() ?: day
        }

        val picker = DatePickerDialog(this, { _, y, m, d ->
            edtBirthday.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
        }, year, month, day)

        picker.datePicker.maxDate = today.timeInMillis
        picker.show()
    }

    private fun getAge(birthday: String): Int? {
        val parts = birthday.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null

        val today = Calendar.getInstance()
        val thisMonth = today.get(Calendar.MONTH) + 1
        var age = today.get(Calendar.YEAR) - year

        // Birthday has not happened yet this year
        if (thisMonth < month || (thisMonth == month && today.get(Calendar.DAY_OF_MONTH) < day)) {
            age--
        }
        return age
    }

    private fun saveProfile(username: String, bio: String, email: String, birthday: String) {
        val data = HashMap<String, Any>()
        data["username"] = username
        data["bio"] = bio
        data["birthday"] = birthday
        val age = getAge(birthday)
        if (age != null) {
            data["age"] = age
        }

        // A guest has no login, so the email is just saved as text
        val isGuest = auth.currentUser == null
        if (isGuest) {
            data["email"] = email
        }
        val shownEmail = if (isGuest) email else user.email

        // merge keeps the other fields
        db.collection("users")
            .document(userId())
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                user = ProfileUser(username, bio, shownEmail, birthday)
                showUser(user)
                showMessage("Profile updated")
            }
            .addOnFailureListener { error ->
                showMessage("Could not save: ${error.message}")
            }
    }

    // The login email changes after the link sent to the new address is opened
    private fun changeEmail(newEmail: String) {
        auth.currentUser?.verifyBeforeUpdateEmail(newEmail)
            ?.addOnSuccessListener {
                showMessage("Check your new email to confirm the change")
            }
            ?.addOnFailureListener {
                showMessage("Email not changed. Log in again and retry.")
            }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun setUpBottomNav() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavBar)
        bottomNav.selectedItemId = R.id.nav_profile

        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.nav_todo) {
                startActivity(Intent(this, ToDoActivity::class.java))
                finish()
            } else if (item.itemId != R.id.nav_profile) {
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
            }
            // Only keep the new tab highlighted if we really move there
            item.itemId == R.id.nav_todo || item.itemId == R.id.nav_profile
        }
    }
}
