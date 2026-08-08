package com.taskmate.app

import androidx.appcompat.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.taskmate.app.data.AppDatabase
import com.taskmate.app.data.Task
import com.taskmate.app.databinding.ActivityDetailTaskBinding
import kotlinx.coroutines.launch

class DetailTaskActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDetailTaskBinding
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var task: Task? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)

        task = intent.getSerializableExtra("TASK_DATA") as? Task
        displayTask()

        binding.btnEdit.setOnClickListener {
            val intent = Intent(this, AddEditTaskActivity::class.java)
            intent.putExtra("TASK_DATA", task)
            startActivity(intent)
            finish()
        }

        binding.btnDelete.setOnClickListener {
            showDeleteConfirmation()
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Hapus Tugas")
            .setMessage("Apakah Anda yakin ingin menghapus tugas ini?")
            .setPositiveButton("Hapus") { _, _ ->
                deleteTask()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteTask() {
        task?.let {
            lifecycleScope.launch {
                db.taskDao().deleteTask(it)
                Toast.makeText(this@DetailTaskActivity, "Tugas dihapus", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun displayTask() {
        task?.let {
            binding.tvDetailTitle.text = it.title
            binding.tvDetailDescription.text = it.description
            binding.tvDetailCategory.text = "Kategori: ${it.category}"
            binding.tvDetailDeadline.text = "Deadline: ${it.deadline}"
            binding.tvDetailStatus.text = "Status: ${it.status}"
        }
    }
}
