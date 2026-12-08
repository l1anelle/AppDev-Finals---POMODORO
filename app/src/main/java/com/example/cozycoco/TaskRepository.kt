package com.example.cozycoco

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// Saves and loads data in Cloud Firestore
class TaskRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // users / (user id) . Uses "guest" if nobody is logged in.
    private val userDocument = db.collection("users")
        .document(auth.currentUser?.uid ?: "guest")

    // Makes a new unique id for a task
    fun newId(): String {
        return userDocument.collection("tasks").document().id
    }

    // Adds a new task, or updates it if it already exists
    fun saveTask(task: Task, onError: (String) -> Unit) {
        val taskData = HashMap<String, Any?>()
        taskData["name"] = task.name
        taskData["minutes"] = task.minutes
        taskData["isDone"] = task.isDone
        taskData["createdAt"] = task.createdAt

        userDocument.collection("tasks")
            .document(task.id)
            .set(taskData)
            .addOnFailureListener { e ->
                Log.e("Firestore", "Save failed", e)
                onError(e.message ?: "unknown error")
            }
    }

    // Removes a task from Firestore
    fun deleteTask(task: Task, onError: (String) -> Unit) {
        userDocument.collection("tasks")
            .document(task.id)
            .delete()
            .addOnFailureListener { e ->
                Log.e("Firestore", "Delete failed", e)
                onError(e.message ?: "unknown error")
            }
    }

    fun loadTasks(manager: TaskManager, onDone: () -> Unit, onError: (String) -> Unit) {
        userDocument.collection("tasks")
            .orderBy("createdAt")
            .get()
            .addOnSuccessListener { result ->
                manager.clear()
                for (item in result) {
                    manager.addTask(
                        Task(
                            item.id,
                            item.getString("name") ?: "",
                            item.getLong("minutes")?.toInt() ?: 25,
                            item.getBoolean("isDone") ?: false,
                            item.getLong("createdAt") ?: 0L
                        )
                    )
                }
                onDone()
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Load failed", e)
                onError(e.message ?: "unknown error")
            }
    }
}