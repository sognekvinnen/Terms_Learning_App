package com.example.termslearningapp

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.termslearningapp.databinding.ActivityTestBinding

class TestActivity : AppCompatActivity() {

    private lateinit var appBar: LinearLayout
    private lateinit var btnBack: ImageButton
    private lateinit var tvDomain: TextView
    private lateinit var tvQuestionCounter: TextView
    private lateinit var answersContainer: LinearLayout
    private lateinit var btnSubmitAnswer: Button
    private lateinit var btnNext: Button
    private lateinit var btnPrevious: Button
    private lateinit var btnFinishTest: Button
    private lateinit var cardTermContainer: LinearLayout
    private lateinit var tvTerm: TextView
    private lateinit var navigationContainer: LinearLayout
    private lateinit var binding: ActivityTestBinding
    private var currentLevel = 1

    private val dbHelper by lazy { DatabaseHelper(this) }

    // Текущий вопрос
    private var currentQuestionIndex = 0
    private val questionList = mutableListOf<Question>()
    private val userAnswers = mutableMapOf<Int, Int>() // индекс вопроса -> выбранный вариант

    private lateinit var domainName: String
    private var totalQuestions = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_test)
        binding = ActivityTestBinding.inflate(layoutInflater)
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

        // ---------- findViewById ----------
        appBar = findViewById(R.id.appBarTest)
        btnBack = findViewById(R.id.btnBackTest)
        tvDomain = findViewById(R.id.tvDomainTest)
        tvQuestionCounter = findViewById(R.id.tvQuestionCounter)
        answersContainer = findViewById(R.id.answersContainer)
        btnSubmitAnswer = findViewById(R.id.btnSubmitAnswer)
        btnNext = findViewById(R.id.btnNext)
        btnFinishTest = findViewById(R.id.btnFinishTest)
        btnPrevious = findViewById(R.id.btnPrevious)
        cardTermContainer = findViewById(R.id.cardTermContainer)
        tvTerm = findViewById(R.id.tvTermTest)
        navigationContainer = findViewById(R.id.navigationContainerTest)

        btnBack.setOnClickListener { showExitDialog() }

        onBackPressedDispatcher.addCallback(this) { showExitDialog() }

        currentLevel = intent.getIntExtra("level", 1)

        // ---------- Заглушки ----------
        currentLevel = intent.getIntExtra("level", 1)
        val domainId = intent.getIntExtra("domain_id", 1)

        tvDomain.text = getDomainName(domainId)

        // ---------- Загружаем вопросы ----------
        loadQuestions()

        // ---------- Первое отображение ----------
        displayQuestion(currentQuestionIndex)

        // ---------- Кнопка Ответить ----------
        btnSubmitAnswer.setOnClickListener {
            val selectedIndex = getSelectedAnswerIndex()
            if (selectedIndex == -1) {
                Toast.makeText(this, "Выберите вариант ответа", Toast.LENGTH_SHORT).show()
            } else {
                lockAnswers(selectedIndex)
            }
        }

        // ---------- Навигация ----------
        btnNext.setOnClickListener {
            if (currentQuestionIndex < questionList.size - 1) {
                currentQuestionIndex++
                displayQuestion(currentQuestionIndex)
            }
        }

        btnPrevious.setOnClickListener {
            if (currentQuestionIndex > 0) {
                currentQuestionIndex--
                displayQuestion(currentQuestionIndex)
            }
        }
    }

    private fun showExitDialog() {
        AlertDialog.Builder(this)
            .setTitle("Выход из теста")
            .setMessage("Вы уверены, что хотите выйти из теста?")
            .setPositiveButton("Да") { _, _ ->
                val intent = Intent(this, MainMenuActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Нет", null)
            .show()
    }

    // --------------------------- ЗАГРУЗКА ВОПРОСОВ ---------------------------
    private fun loadQuestions() {
        val difficulty = currentLevel
        val domainId = intent.getIntExtra("domain_id", 1)

        val concepts = dbHelper
            .getConceptsByLevelAndDomain(difficulty, domainId)
            .toMutableList()

        if (concepts.isEmpty()) return

        concepts.shuffle()
        totalQuestions = concepts.size

        questionList.clear()

        for (concept in concepts) {
            val answers = mutableListOf<String>()
            answers.add(concept.definition)

            val otherConcepts = concepts
                .filter { it.id != concept.id }
                .shuffled()

            answers.addAll(otherConcepts.take(3).map { it.definition })
            answers.shuffle()

            questionList.add(
                Question(
                    concept.id,
                    concept.term,
                    concept.definition,
                    answers
                )
            )
        }
    }

    private fun selectCard(card: LinearLayout, radio: RadioButton) {
        if (!btnSubmitAnswer.isEnabled) return

        for (j in 0 until answersContainer.childCount) {
            val otherCard = answersContainer.getChildAt(j) as LinearLayout
            val otherRadio = otherCard.getChildAt(0) as RadioButton

            otherRadio.isChecked = false
            otherCard.isSelected = false
        }

        radio.isChecked = true
        card.isSelected = true
    }

    // --------------------------- ОТОБРАЖЕНИЕ ВОПРОСА ---------------------------
    private fun displayQuestion(index: Int) {
        val question = questionList[index]
        tvTerm.text = question.term
        tvQuestionCounter.text = "${index + 1}/$totalQuestions"

        // Очистка предыдущих ответов
        answersContainer.removeAllViews()
        btnSubmitAnswer.isEnabled = true
        btnSubmitAnswer.alpha = 1f

        // создаем карточки
        question.answers.forEachIndexed { i, answerText ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(24, 24, 24, 24)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 8, 0, 8) }
            }

            val radio = RadioButton(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                // Цвет кружка и текста в зависимости от состояния
                val states = arrayOf(
                    intArrayOf(android.R.attr.state_checked),   // выбрано
                    intArrayOf(-android.R.attr.state_checked)   // не выбрано
                )

                val colors = intArrayOf(
                    Color.parseColor("#4CAF50"), // зелёный для выбранного
                    Color.BLACK                   // черный для невыбранного
                )

                buttonTintList = ColorStateList(states, colors) // кружок
            }
            card.addView(radio)

            val tv = TextView(this, null, 0, R.style.CardDefinitionText).apply {
                text = answerText
                setPadding(16, 0, 0, 20)
            }
            card.addView(tv)

            card.setOnClickListener {
                if (btnSubmitAnswer.isEnabled) {
                    selectCard(card, radio)
                }
            }
            radio.setOnClickListener {
                if (btnSubmitAnswer.isEnabled) {
                    selectCard(card, radio)
                }
            }

            answersContainer.addView(card)
        }

        // ---------- Если уже отвечали на этот вопрос ----------
        if (userAnswers.containsKey(index)) {
            val selected = userAnswers[index]!!
            lockAnswers(selected)
        }

        // ---------- Кнопки Навигации ----------
        btnPrevious.visibility = if (index == 0) View.GONE else View.VISIBLE
        btnNext.visibility = if (index == questionList.lastIndex) View.GONE else View.VISIBLE

        // ---------- Кнопка "Завершить тест" ----------
        if (index == questionList.lastIndex) {
            btnFinishTest.visibility = View.VISIBLE
            btnNext.visibility = View.GONE
        } else {
            btnFinishTest.visibility = View.GONE
        }

        btnFinishTest.setOnClickListener {
            val skippedCount = getSkippedQuestionsCount()

            if (skippedCount == 0) {
                showResults()
            } else {
                showFinishConfirmationDialog(skippedCount)
            }
        }
    }

    // --------------------------- ВЫБРАННЫЙ ВАРИАНТ ---------------------------
    private fun getSelectedAnswerIndex(): Int {
        for (i in 0 until answersContainer.childCount) {
            val card = answersContainer.getChildAt(i)
            if (card.isSelected) return i
        }
        return -1
    }

    private fun lockAnswers(selectedIndex: Int) {
        val question = questionList[currentQuestionIndex]
        userAnswers[currentQuestionIndex] = selectedIndex

        for (i in 0 until answersContainer.childCount) {
            val card = answersContainer.getChildAt(i) as LinearLayout
            val radio = card.getChildAt(0) as RadioButton

            // ВОССТАНАВЛИВАЕМ ВЫБОР ПОЛЬЗОВАТЕЛЯ
            radio.isChecked = (i == selectedIndex)
            card.isSelected = (i == selectedIndex)

            // Блокируем
            radio.isEnabled = false
            card.isClickable = false

            val isAnswerCorrect = question.answers[i] == question.correctAnswer
            // Подсветка результата
            if (i == selectedIndex) {
                card.setBackgroundColor(
                    if (isAnswerCorrect)
                        0xFFB1E697.toInt()
                    else
                        0xFFE66761.toInt()
                )
            } else if (isAnswerCorrect) {
                card.setBackgroundColor(0xFFB1E697.toInt())
            }

            val states = arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_checked)
            )
            val colors = intArrayOf(
                if (i == selectedIndex && !isAnswerCorrect)
                    0xFF7a2020.toInt() // красный, если выбранный неверный
                else if (i == selectedIndex && isAnswerCorrect)
                    0xFF4CAF50.toInt() // зелёный, если выбранный верный
                else
                    0xFF000000.toInt(), // черный для остальных
                0xFF000000.toInt()       // черный для невыбранных
            )
            radio.buttonTintList = ColorStateList(states, colors)
        }

        btnSubmitAnswer.isEnabled = false
        btnSubmitAnswer.alpha = 0.5f
        btnNext.isEnabled = true

        val isCorrect = question.answers[selectedIndex] == question.correctAnswer
        updateUserProgressAfterAnswer(currentQuestionIndex, isCorrect)
    }

    private fun updateUserProgressAfterAnswer(questionIndex: Int, isCorrect: Boolean) {
        val question = questionList[questionIndex]
        val prefs = getSharedPreferences("user_session", Context.MODE_PRIVATE)
        val userId = prefs.getInt("user_id", -1)
        if (userId == -1) return

        val status = if (isCorrect) "хорошо изучено" else "плохо изучено"
        dbHelper.upsertProgressAfterTest(userId, question.conceptId, status)
    }

    private fun getSkippedQuestionsCount(): Int {
        return questionList.size - userAnswers.size
    }

    private fun showFinishConfirmationDialog(skippedCount: Int) {
        AlertDialog.Builder(this)
            .setTitle("Тест не завершён")
            .setMessage(
                "Вы не ответили на $skippedCount " +
                        getQuestionWordForm(skippedCount) +
                        ".\n\nВы хотите завершить тест?"
            )
            .setPositiveButton("Завершить") { _, _ ->
                showResults()
            }
            .setNegativeButton("Продолжить", null)
            .show()
    }

    private fun getQuestionWordForm(count: Int): String {
        return when {
            count % 100 in 11..14 -> "вопросов"
            count % 10 == 1 -> "вопрос"
            count % 10 in 2..4 -> "вопроса"
            else -> "вопросов"
        }
    }

    // --------------------------- РЕЗУЛЬТАТЫ ---------------------------
    private fun showResults() {
        val correctCount = userAnswers.count { (index, answer) ->
            questionList[index].answers[answer] == questionList[index].correctAnswer
        }

        val wrongTerms = userAnswers.filter { (index, answer) ->
            questionList[index].answers[answer] != questionList[index].correctAnswer
        }.map { questionList[it.key].term }

        val resultText =
            "$correctCount/${questionList.size}\nОшибки в терминах:\n${wrongTerms.joinToString("\n")}"

        val spannable = android.text.SpannableString(resultText)
        val firstLineEnd = resultText.indexOf('\n').takeIf { it != -1 } ?: resultText.length
        spannable.setSpan(
            android.text.style.AbsoluteSizeSpan(24, true), // размер шрифта, 24sp
            0, firstLineEnd,
            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Результаты теста")
        builder.setMessage(spannable)
        builder.setPositiveButton("Закрыть") { _, _ -> finish() }
        builder.setCancelable(false)
        builder.show()
    }

    data class Question(
        val conceptId: Int,
        val term: String,
        val correctAnswer: String,
        val answers: List<String>
    )

    private fun getDomainName(domainId: Int): String =
        when (domainId) {
            1 -> "IT"
            2 -> "Медицина"
            3 -> "Юриспруденция"
            else -> "Область"
        }
}