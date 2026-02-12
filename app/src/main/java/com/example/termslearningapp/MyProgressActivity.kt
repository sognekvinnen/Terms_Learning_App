package com.example.termslearningapp

import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.termslearningapp.databinding.ActivityMyProgressBinding

class MyProgressActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var binding: ActivityMyProgressBinding
    private var userId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyProgressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        recyclerView = findViewById(R.id.recyclerProgress)
        recyclerView.layoutManager = LinearLayoutManager(this)

        dbHelper = DatabaseHelper(this)

        // ---------- Получаем userId из SharedPreferences ----------
        val prefs: SharedPreferences = getSharedPreferences("user_session", MODE_PRIVATE)
        userId = prefs.getInt("user_id", -1)
        if (userId == -1) return

        loadProgress()
    }

    private fun loadProgress() {
        val cursor = dbHelper.readableDatabase.rawQuery(
            """
            SELECT c.term, c.difficulty, up.status, up.number
            FROM UserProgress up
            JOIN Concept c ON up.concept_id = c.id
            WHERE up.user_id = ?
            ORDER BY c.term ASC
            """.trimIndent(),
            arrayOf(userId.toString())
        )

        val progressList = mutableListOf<ProgressItem>()
        if (cursor.moveToFirst()) {
            do {
                val term = cursor.getString(cursor.getColumnIndexOrThrow("term"))
                val difficulty = cursor.getInt(cursor.getColumnIndexOrThrow("difficulty"))
                val status = cursor.getString(cursor.getColumnIndexOrThrow("status"))
                val number = cursor.getInt(cursor.getColumnIndexOrThrow("number"))
                progressList.add(ProgressItem(term, difficulty, status, number))
            } while (cursor.moveToNext())
        }
        cursor.close()

        recyclerView.adapter = ProgressAdapter(progressList)
    }

    data class ProgressItem(
        val term: String,
        val difficulty: Int,
        val status: String,
        val number: Int
    )

    class ProgressAdapter(private val data: List<ProgressItem>) :
        RecyclerView.Adapter<ProgressAdapter.ProgressViewHolder>() {

        class ProgressViewHolder(itemView: android.view.View) : RecyclerView.ViewHolder(itemView) {
            val tvTerm: android.widget.TextView = itemView.findViewById(R.id.tvTerm)
            val tvDifficulty: android.widget.TextView = itemView.findViewById(R.id.tvDifficulty)
            val tvStatus: android.widget.TextView = itemView.findViewById(R.id.tvStatus)
            val tvNumber: android.widget.TextView = itemView.findViewById(R.id.tvNumber)
        }

        override fun onCreateViewHolder(
            parent: android.view.ViewGroup,
            viewType: Int
        ): ProgressViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(R.layout.item_progress_row, parent, false)
            return ProgressViewHolder(view)
        }

        override fun onBindViewHolder(holder: ProgressViewHolder, position: Int) {
            val item = data[position]
            holder.tvTerm.text = item.term
            holder.tvDifficulty.text = when (item.difficulty) {
                1 -> "Простой"
                2 -> "Средний"
                3 -> "Сложный"
                else -> "Не указан"
            }
            holder.tvStatus.text = item.status
            holder.tvNumber.text = item.number.toString()
        }

        override fun getItemCount(): Int = data.size
    }
}