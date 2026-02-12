package com.example.termslearningapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.termslearningapp.DatabaseHelper.Concept
import com.example.termslearningapp.databinding.ActivityLearningBinding

class LearningActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLearningBinding
    private lateinit var dbHelper: DatabaseHelper

    private val viewedConcepts = mutableMapOf<Int, Int>() // conceptId -> views

    private var currentConcept: Concept? = null
    private var isDefinitionVisible = true
    private var currentLevel = 1
    private var currentDomainId = 1

    private var userId: Int = -1

    // НАВИГАЦИЯ
    private val backStack = mutableListOf<Concept>()
    private val forwardStack = mutableListOf<Concept>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLearningBinding.inflate(layoutInflater)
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

        dbHelper = DatabaseHelper(this)

        currentLevel = intent.getIntExtra("level", 1)
        currentDomainId = intent.getIntExtra("domain_id", 1)

        binding.btnBack.setOnClickListener { showExitDialog() }
        onBackPressedDispatcher.addCallback(this) { showExitDialog() }

        binding.tvDomain.text = getDomainName(currentDomainId)

        loadInitialTerm()

        binding.btnToggleDefinition.setOnClickListener { toggleDefinition() }

        binding.btnPrevious.setOnClickListener { goBack() }
        binding.btnNext.setOnClickListener { goForward() }
        initUserSession()
    }

    // ---------------- INITIAL LOAD ----------------

    private fun loadInitialTerm() {
        val concept = dbHelper.getRandomConcept(currentLevel, currentDomainId)
        if (concept != null) {
            displayConcept(concept, saveHistory = false)
        } else {
            Toast.makeText(this, "Термины не найдены", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initUserSession() {
        val prefs = getSharedPreferences("user_session", MODE_PRIVATE)
        userId = prefs.getInt("user_id", -1)

        if (userId == -1) {
            Toast.makeText(
                this,
                "Ошибка пользователя. Перезапустите приложение.",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    private fun registerConceptView(conceptId: Int) {
        viewedConcepts[conceptId] = (viewedConcepts[conceptId] ?: 0) + 1
    }

    private fun onConceptDisplayed(conceptId: Int) {
        registerConceptView(conceptId)
    }

    // ---------- Сохранение прогресса ----------
    private fun saveLearningProgress() {
        if (viewedConcepts.isEmpty()) return

        dbHelper.applyLearningProgressBatch(
            userId = userId,
            views = viewedConcepts
        )

        viewedConcepts.clear()
    }

    // ---------- Перехват выхода ----------
    override fun onPause() {
        super.onPause()
        saveLearningProgress()
    }

    override fun onDestroy() {
        saveLearningProgress()
        super.onDestroy()
    }

    // ---------------- DISPLAY ----------------

    private fun displayConcept(concept: Concept, saveHistory: Boolean = true) {
        if (saveHistory && currentConcept != null) {
            backStack.add(currentConcept!!)
            forwardStack.clear()
        }

        currentConcept = concept
        isDefinitionVisible = true
        onConceptDisplayed(concept.id)

        binding.tvTerm.text = concept.term
        binding.tvDefinition.text = concept.definition
        binding.tvLevel.text = when (concept.difficulty) {
            1 -> "Простой уровень"
            2 -> "Средний уровень"
            3 -> "Сложный уровень"
            else -> "Уровень ${concept.difficulty}"
        }

        binding.btnToggleDefinition.text = "Спрятать определение"

        updateNavigationButtons()
        displayRelatedCategories(concept.id)
    }

    // ---------------- RELATED TERMS ----------------

    private fun displayRelatedCategories(conceptId: Int) {
        val container = binding.relatedContainer
        container.removeAllViews()

        val relatedMap = dbHelper.getRelatedConcepts(conceptId)

        for ((categoryName, list) in relatedMap) {
            if (list.isEmpty()) continue

            val title = TextView(this).apply {
                text = categoryName
                textSize = 16f
                setTextColor(android.graphics.Color.BLACK)
                setPadding(0, 16, 0, 8)
            }
            container.addView(title)

            list.forEach { concept ->
                val termView = TextView(this).apply {
                    text = "${concept.term} (уровень ${concept.difficulty})"
                    textSize = 14f
                    setTextColor(android.graphics.Color.parseColor("#D2691E"))
                    setPadding(16, 4, 0, 4)
                    setOnClickListener {
                        displayConcept(concept)
                    }
                }
                container.addView(termView)
            }
        }
    }

    // ---------------- NAVIGATION ----------------
    private fun goBack() {
        if (backStack.isEmpty()) return

        val previous = backStack.removeAt(backStack.lastIndex)
        currentConcept?.let { forwardStack.add(it) }
        displayConcept(previous, saveHistory = false)
    }

    private fun goForward() {
        if (forwardStack.isEmpty()) return

        val next = forwardStack.removeAt(forwardStack.lastIndex)
        currentConcept?.let { backStack.add(it) }
        displayConcept(next, saveHistory = false)
    }

    private fun updateNavigationButtons() {
        binding.btnPrevious.visibility =
            if (backStack.isNotEmpty()) View.VISIBLE else View.GONE

        binding.btnNext.visibility =
            if (forwardStack.isNotEmpty()) View.VISIBLE else View.GONE
    }

    // ---------------- UI HELPERS ----------------

    private fun toggleDefinition() {
        currentConcept ?: return
        isDefinitionVisible = !isDefinitionVisible

        if (isDefinitionVisible) {
            binding.tvDefinition.text = currentConcept!!.definition
            binding.btnToggleDefinition.text = "Спрятать определение"
        } else {
            binding.tvDefinition.text = ""
            binding.btnToggleDefinition.text = "Показать определение"
        }
    }

    private fun showExitDialog() {
        AlertDialog.Builder(this)
            .setTitle("Выход из режима обучения")
            .setMessage("Вы уверены, что хотите выйти из режима обучения?")
            .setPositiveButton("Да") { _, _ ->
                val intent = Intent(this, MainMenuActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                saveLearningProgress()
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Нет", null)
            .show()
    }

    private fun getDomainName(domainId: Int): String =
        when (domainId) {
            1 -> "IT"
            2 -> "Медицина"
            3 -> "Юриспруденция"
            else -> "Область"
        }
}