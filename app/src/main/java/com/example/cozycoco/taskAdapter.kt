package com.example.cozycoco

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Connects the list of tasks to the RecyclerView
class TaskAdapter(
    private val manager: TaskManager,
    private val onChecked: (Task, Boolean) -> Unit,
    private val onEdit: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    // Holds the views of one row (item_task.xml)
    class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val chkTask: CheckBox = view.findViewById(R.id.chkTask)
        val txtMinutes: TextView = view.findViewById(R.id.txtMinutes)
        val btnEdit: View = view.findViewById(R.id.btnEdit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun getItemCount(): Int {
        return manager.totalCount()
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = manager.getTasks()[position]

        // Rows are reused, so remove the old listener first
        holder.chkTask.setOnCheckedChangeListener(null)
        holder.chkTask.text = task.name
        holder.chkTask.isChecked = task.isDone
        holder.txtMinutes.text = "${task.minutes} min"

        // Finished tasks are green, bold and crossed out
        if (task.isDone) {
            holder.chkTask.paintFlags = holder.chkTask.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.chkTask.setTextColor(Color.parseColor("#5B7B3E"))
            holder.chkTask.typeface = Typeface.DEFAULT_BOLD
        } else {
            holder.chkTask.paintFlags =
                holder.chkTask.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            holder.chkTask.setTextColor(Color.parseColor("#2F3E2B"))
            holder.chkTask.typeface = Typeface.DEFAULT
        }

        holder.chkTask.setOnCheckedChangeListener { _, isChecked ->
            onChecked(task, isChecked)
        }

        // The pen button opens the edit / delete dialog
        holder.btnEdit.setOnClickListener { onEdit(task) }
    }
}
