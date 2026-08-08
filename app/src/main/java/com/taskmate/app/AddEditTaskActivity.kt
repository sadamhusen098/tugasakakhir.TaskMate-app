package com.taskmate.app

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.taskmate.app.R
import com.taskmate.app.data.AppDatabase
import com.taskmate.app.data.Task
import com.taskmate.app.databinding.ActivityAddEditTaskBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddEditTaskActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddEditTaskBinding
    private val db by lazy { AppDatabase.getDatabase(this) }
    private val notificationHelper by lazy { NotificationHelper(this) }
    private var task: Task? = null
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpinner()
        setupDatePicker()

        task = intent.getSerializableExtra("TASK_DATA") as? Task
        if (task != null) {
            binding.etTitle.setText(task?.title)
            binding.etDescription.setText(task?.description)
            binding.etCategory.setText(task?.category)
            binding.etDeadline.setText(task?.deadline)
            val statusArray = resources.getStringArray(R.array.task_status)
            binding.spStatus.setSelection(statusArray.indexOf(task?.status))
        }

        binding.btnSave.setOnClickListener {
            saveTask()
        }
    }

    private fun setupDatePicker() {
        binding.etDeadline.isFocusable = false
        binding.etDeadline.isClickable = true
        binding.etDeadline.setOnClickListener {
            showDatePicker()
        }
    }

    private fun showDatePicker() {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            
            val format = java.text.SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            binding.etDeadline.setText(format.format(calendar.time))
        }

        DatePickerDialog(
            this,
            dateSetListener,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun setupSpinner() {
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.task_status,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spStatus.adapter = adapter
    }

    private fun saveTask() {
        val title = binding.etTitle.text.toString().trim()
        val desc = binding.etDescription.text.toString().trim()
        val category = binding.etCategory.text.toString().trim()
        val deadline = binding.etDeadline.text.toString().trim()
        val status = binding.spStatus.selectedItem.toString()

        if (title.isNotEmpty() && desc.isNotEmpty()) {
            val newTask = Task(
                id = task?.id ?: 0,
                title = title,
                description = desc,
                category = category,
                deadline = deadline,
                status = status
            )

            lifecycleScope.launch {
                if (task == null) {
                    val newId = db.taskDao().insertTask(newTask)
                    scheduleReminder(newId.toInt(), title, deadline)
                    notificationHelper.showTaskNotification("Tugas Baru", "Tugas '$title' berhasil ditambahkan.")
                } else {
                    db.taskDao().updateTask(newTask)
                    scheduleReminder(newTask.id, title, deadline)
                    notificationHelper.showTaskNotification("Tugas Diperbarui", "Tugas '$title' berhasil diperbarui.")
                }
                finish()
            }
        } else {
            Toast.makeText(this, "Judul dan Deskripsi wajib diisi!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun scheduleReminder(taskId: Int, title: String, deadline: String) {
        try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = sdf.parse(deadline)
            if (date != null) {
                val calendar = Calendar.getInstance()
                calendar.time = date
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)

                if (calendar.timeInMillis > System.currentTimeMillis()) {
                    val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    val intent = Intent(this, ReminderReceiver::class.java).apply {
                        putExtra("TASK_TITLE", "Deadline Hari Ini!")
                        putExtra("TASK_DESC", "Tugas '$title' harus diselesaikan hari ini.")
                    }
                    
                    val pendingIntent = PendingIntent.getBroadcast(
                        this, taskId, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
