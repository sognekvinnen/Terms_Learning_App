package com.example.termslearningapp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.termslearningapp.databinding.ActivityMainMenuBinding

class MainMenuActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainMenuBinding

    // предметная область пользователя (1 — IT, 2 — медицина, 3 — юриспруденция)
    private var userDomainId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainMenuBinding.inflate(layoutInflater)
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

        // ---------- ЧИТАЕМ domain_id ИЗ SharedPreferences ----------
        val prefs = getSharedPreferences("user_session", MODE_PRIVATE)
        userDomainId = prefs.getInt("domain_id", -1)

        // ---------- ПОЛУЧАЕМ НАЗВАНИЕ ПРЕДМЕТНОЙ ОБЛАСТИ ----------
        val domainName = when (userDomainId) {
            1 -> "IT"
            2 -> "Медицина"
            3 -> "Юриспруденция"
            else -> "Не выбрана"
        }

        // ---------- Формируем надпись с выделением названия предметной области ----------
        val appName = "TermsLearningApp"

        val baseText = getString(R.string.main_menu_welcome_text)
        val fullText = baseText.replace(appName, appName) + " $domainName"

        val spannable = SpannableString(fullText)

// --- выделяем название приложения ---
        val appStart = fullText.indexOf(appName)
        val appEnd = appStart + appName.length

        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            appStart,
            appEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#B00020")),
            appStart,
            appEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

// --- выделяем предметную область ---
        val domainStart = fullText.lastIndexOf(domainName)
        val domainEnd = domainStart + domainName.length

        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            domainStart,
            domainEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#B00020")),
            domainStart,
            domainEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        binding.tvMainMenuWelcome.text = spannable

        // ---------- Кнопка "Обучение" ----------
        binding.btnLearning.setOnClickListener {
            showLevelDialog()
        }

        // ---------- Кнопка "Тест" ----------
        binding.btnTest.setOnClickListener {
            showTestLevelDialog()
        }

        // ---------- Кнопка "Мой прогресс" ----------
        binding.btnProgress.setOnClickListener {
            val intent = Intent(this, MyProgressActivity::class.java)
            startActivity(intent)
        }

        // ---------- Кнопка "Выйти из аккаунта" ----------
        binding.btnLogout.setOnClickListener {
            showLogoutDialog()
        }

        // ---------- Системная кнопка "Назад" — сворачиваем приложение ----------
        onBackPressedDispatcher.addCallback(this) {
            moveTaskToBack(true)
        }
    }

    // ---------- Диалог выбора уровня ТЕСТА ----------
    private fun showTestLevelDialog() {
        val levels = arrayOf("Простой уровень", "Средний уровень", "Сложный уровень")
        AlertDialog.Builder(this)
            .setTitle("Пожалуйста, выберите уровень теста")
            .setItems(levels) { _, which ->
                val selectedLevel = which + 1
                val intent = Intent(this, TestActivity::class.java)
                intent.putExtra("level", selectedLevel)
                intent.putExtra("domain_id", userDomainId)
                startActivity(intent)
            }
            .show()
    }

    // ---------- Диалог выбора уровня ОБУЧЕНИЯ ----------
    private fun showLevelDialog() {
        val levels = arrayOf("Простой уровень", "Средний уровень", "Сложный уровень")
        AlertDialog.Builder(this)
            .setTitle("Пожалуйста, выберите уровень обучения")
            .setItems(levels) { _, which ->
                val selectedLevel = which + 1
                val intent = Intent(this, LearningActivity::class.java)
                intent.putExtra("level", selectedLevel)
                intent.putExtra("domain_id", userDomainId)
                startActivity(intent)
            }
            .show()
    }

    // ---------- Диалог выхода из аккаунта ----------
    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Выход из аккаунта")
            .setMessage("Вы уверены, что хотите выйти из аккаунта?")
            .setPositiveButton("Да") { _, _ -> logout() }
            .setNegativeButton("Нет", null)
            .show()
    }

    // ---------- Выход из аккаунта ----------
    private fun logout() {
        // Очищаем SharedPreferences
        val prefs = getSharedPreferences("user_session", MODE_PRIVATE)
        prefs.edit().clear().apply()

        // Переход на LoginActivity с очисткой back stack
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}