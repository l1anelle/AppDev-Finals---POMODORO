package com.example.cozycoco

// Stores the tasks while the app is running
class TaskManager {

    private val tasks = ArrayList<Task>()

    fun addTask(task: Task) {
        tasks.add(task)
    }

    fun removeTask(task: Task) {
        tasks.remove(task)
    }

    fun getTasks(): ArrayList<Task> {
        return tasks
    }

    fun totalCount(): Int {
        return tasks.size
    }

    fun doneCount(): Int {
        return tasks.count { it.isDone }
    }

    fun clear() {
        tasks.clear()
    }
}