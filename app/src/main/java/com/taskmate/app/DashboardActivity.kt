package com.taskmate.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.taskmate.app.adapter.TaskAdapter
import com.taskmate.app.data.AppDatabase
import com.taskmate.app.databinding.ActivityDashboardBinding
import com.taskmate.app.data.Task
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.widget.SearchView
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var adapter: TaskAdapter
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var searchJob: Job? = null
    private var currentFilter: String = "ALL" // ALL, PENDING, COMPLETED, SORT_DEADLINE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        setupRecyclerView()
        setupSearch()

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddEditTaskActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        observeTasks("")
        requestNotificationPermission()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_sort_deadline -> {
                currentFilter = "SORT_DEADLINE"
                observeTasks(binding.searchView.query?.toString() ?: "")
                return true
            }
            R.id.action_filter_all -> {
                currentFilter = "ALL"
                observeTasks(binding.searchView.query?.toString() ?: "")
                return true
            }
            R.id.action_filter_pending -> {
                currentFilter = "PENDING"
                observeTasks(binding.searchView.query?.toString() ?: "")
                return true
            }
            R.id.action_filter_completed -> {
                currentFilter = "COMPLETED"
                observeTasks(binding.searchView.query?.toString() ?: "")
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val permission = android.Manifest.permission.POST_NOTIFICATIONS
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(permission), 101)
            }
        }
    }

    private fun setupSearch() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(newText: String?): Boolean {
                observeTasks(newText ?: "")
                return true
            }
        })
    }

    private fun observeTasks(query: String) {
        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            val flow: Flow<List<Task>> = if (query.isNotEmpty()) {
                db.taskDao().searchTasks(query)
            } else {
                when (currentFilter) {
                    "SORT_DEADLINE" -> db.taskDao().getAllTasksSortedByDeadline()
                    "PENDING" -> db.taskDao().getTasksByStatus("Belum Selesai")
                    "COMPLETED" -> db.taskDao().getTasksByStatus("Selesai")
                    else -> db.taskDao().getAllTasks()
                }
            }
            
            flow.collectLatest { list ->
                adapter.updateData(list)
                updateSummary(list)
                binding.tvEmpty.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            }
        }
    }

    private fun updateSummary(list: List<Task>) {
        binding.tvTotalTask.text = getString(R.string.total_tasks_format, list.size)
        binding.tvPendingTask.text = getString(R.string.pending_tasks_format, list.count { it.status == "Belum Selesai" })
        binding.tvCompletedTask.text = getString(R.string.completed_tasks_format, list.count { it.status == "Selesai" })
    }

    private fun setupRecyclerView() {
        adapter = TaskAdapter(emptyList<Task>()) { task ->
            val intent = Intent(this, DetailTaskActivity::class.java)
            intent.putExtra("TASK_DATA", task)
            startActivity(intent)
        }
        binding.rvTasks.layoutManager = LinearLayoutManager(this)
        binding.rvTasks.adapter = adapter
    }
}
