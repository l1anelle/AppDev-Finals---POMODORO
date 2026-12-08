package com.example.cozycoco

import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ToDoActivity : AppCompatActivity() {

    private val manager = TaskManager()
    private val repository = TaskRepository()
    private lateinit var adapter: TaskAdapter

    // What the user picked in the New task sheet
    private var selectedMinutes = 25

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_to_do)

        val today = SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date())
        findViewById<TextView>(R.id.txtDate).text = "$today · a fresh little start"

        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            openSheet()
        }

        setUpList()
        setUpSheet()
        setUpBackButton()
        setUpBottomNav()
        showTasks()
        loadTasks()
    }

    // ---------- Task list ----------

    private fun setUpList() {
        adapter = TaskAdapter(
            manager,
            onChecked = { task, isChecked ->
                task.isDone = isChecked
                repository.saveTask(task) { showSaveError(it) }
                showTasks()
            },
            onEdit = { task -> showEditDialog(task) }
        )

        val recycler = findViewById<RecyclerView>(R.id.recyclerTasks)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter
    }

    private fun loadTasks() {
        repository.loadTasks(
            manager,
            onDone = { showTasks() },
            onError = { message ->
                Toast.makeText(this, "Could not load tasks: $message", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showTasks() {
        adapter.notifyDataSetChanged()

        // Progress card
        val done = manager.doneCount()
        val total = manager.totalCount()
        findViewById<TextView>(R.id.txtProgress).text = "$done of $total done"

        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        progressBar.max = total
        progressBar.progress = done

        // Empty screen
        val isEmpty = total == 0
        findViewById<View>(R.id.txtEmpty).visibility = if (isEmpty) View.VISIBLE else View.GONE
        findViewById<View>(R.id.cardProgress).visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    // Shows the real reason (for example PERMISSION_DENIED) so it is easy to debug
    private fun showSaveError(message: String) {
        Toast.makeText(this, "Could not save online: $message", Toast.LENGTH_LONG).show()
    }

    // ---------- Edit and delete ----------

    // Custom dialog (dialog_edit_task.xml) to change the name and minutes, or delete
    private fun showEditDialog(task: Task) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_edit_task)
        // Transparent window so the rounded corners of the layout show
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val edtName = dialog.findViewById<EditText>(R.id.edtEditName)
        val edtMinutes = dialog.findViewById<EditText>(R.id.edtEditMinutes)
        edtName.setText(task.name)
        edtMinutes.setText(task.minutes.toString())

        dialog.findViewById<View>(R.id.btnCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<View>(R.id.btnDelete).setOnClickListener {
            dialog.dismiss()
            confirmDelete(task)
        }

        dialog.findViewById<Button>(R.id.btnSave).setOnClickListener {
            val name = edtName.text.toString().trim()
            val minutes = edtMinutes.text.toString().toIntOrNull()

            if (name.isEmpty() || minutes == null || minutes <= 0) {
                Toast.makeText(this, "Enter a name and minutes", Toast.LENGTH_SHORT).show()
            } else {
                task.name = name
                task.minutes = minutes
                repository.saveTask(task) { showSaveError(it) }
                showTasks()
                dialog.dismiss()
                Toast.makeText(this, "Task updated", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    // Custom dialog (dialog_confirm_delete.xml) that asks before deleting
    private fun confirmDelete(task: Task) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_confirm_delete)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.findViewById<TextView>(R.id.txtDeleteMessage).text =
            "\"${task.name}\" will be removed."

        dialog.findViewById<View>(R.id.btnDeleteCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<View>(R.id.btnDeleteConfirm).setOnClickListener {
            manager.removeTask(task)
            repository.deleteTask(task) { showSaveError(it) }
            showTasks()
            dialog.dismiss()
            Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    // ---------- New task sheet ----------

    private fun setUpSheet() {
        val edtTaskName = findViewById<EditText>(R.id.edtTaskName)
        val btnAddTask = findViewById<Button>(R.id.btnAddTask)

        // "Add task" only works after typing a name
        edtTaskName.doAfterTextChanged {
            btnAddTask.isEnabled = it.toString().trim().isNotEmpty()
            btnAddTask.alpha = if (btnAddTask.isEnabled) 1f else 0.5f
        }

        findViewById<View>(R.id.btnClose).setOnClickListener {
            closeSheet()
        }

        findViewById<Button>(R.id.btn10).setOnClickListener { selectTime(R.id.btn10, 10) }
        findViewById<Button>(R.id.btn15).setOnClickListener { selectTime(R.id.btn15, 15) }
        findViewById<Button>(R.id.btn25).setOnClickListener { selectTime(R.id.btn25, 25) }
        findViewById<Button>(R.id.btn50).setOnClickListener { selectTime(R.id.btn50, 50) }
        findViewById<Button>(R.id.btnCustom).setOnClickListener { askCustomTime() }

        btnAddTask.setOnClickListener {
            val name = edtTaskName.text.toString().trim()
            val task = Task(repository.newId(), name, selectedMinutes)
            manager.addTask(task)
            repository.saveTask(task) { showSaveError(it) }
            showTasks()
            closeSheet()
            Toast.makeText(this, "Task added", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSheet() {
        // Start with a clean form
        findViewById<EditText>(R.id.edtTaskName).setText("")
        findViewById<Button>(R.id.btnAddTask).isEnabled = false
        findViewById<Button>(R.id.btnAddTask).alpha = 0.5f
        findViewById<Button>(R.id.btnCustom).text = "Custom"
        selectTime(R.id.btn25, 25)

        findViewById<View>(R.id.overlaySheet).visibility = View.VISIBLE
    }

    private fun closeSheet() {
        val sheet = findViewById<View>(R.id.overlaySheet)
        sheet.visibility = View.GONE

        // Hide the keyboard
        val keyboard = getSystemService(InputMethodManager::class.java)
        keyboard.hideSoftInputFromWindow(sheet.windowToken, 0)
    }

    private fun selectTime(chosenId: Int, minutes: Int) {
        selectedMinutes = minutes
        val ids = listOf(R.id.btn10, R.id.btn15, R.id.btn25, R.id.btn50, R.id.btnCustom)
        for (id in ids) {
            setColor(findViewById(id), if (id == chosenId) "#8DAA68" else "#FFFCF7")
        }
    }

    private fun askCustomTime() {
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_NUMBER

        AlertDialog.Builder(this)
            .setTitle("Minutes")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK") { _, _ ->
                val minutes = input.text.toString().toIntOrNull()
                if (minutes != null && minutes > 0) {
                    findViewById<Button>(R.id.btnCustom).text = "$minutes min"
                    selectTime(R.id.btnCustom, minutes)
                }
            }
            .show()
    }

    // ---------- Other ----------

    // The phone's back button closes the sheet first
    private fun setUpBackButton() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (findViewById<View>(R.id.overlaySheet).visibility == View.VISIBLE) {
                    closeSheet()
                } else {
                    finish()
                }
            }
        })
    }

    private fun setColor(button: Button, color: String) {
        button.backgroundTintList = ColorStateList.valueOf(Color.parseColor(color))
    }

    private fun setUpBottomNav() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavBar)
        bottomNav.selectedItemId = R.id.nav_todo

        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.nav_profile) {
                startActivity(Intent(this, ProfileActivity::class.java))
                finish()
            } else if (item.itemId != R.id.nav_todo) {
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
            }
            item.itemId == R.id.nav_profile || item.itemId == R.id.nav_todo
        }
    }
}
