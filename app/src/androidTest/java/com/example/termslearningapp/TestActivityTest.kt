package com.example.termslearningapp

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.CoreMatchers.not
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TestActivityTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()

        // нужен user_id, иначе updateUserProgressAfterAnswer() вернётся
        context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
            .edit()
            .putInt("user_id", 1)
            .apply()
    }

    private fun launch(): ActivityScenario<TestActivity> {
        val intent = Intent(context, TestActivity::class.java).apply {
            putExtra("level", 1)
            putExtra("domain_id", 1)
        }
        return ActivityScenario.launch(intent)
    }

    // Activity запускается и вопрос отображается
    @Test
    fun activityStarts_questionAndAnswersAreVisible() {
        launch().use {
            onView(withId(R.id.tvTermTest))
                .check(matches(isDisplayed()))

            onView(withId(R.id.answersContainer))
                .check(matches(isDisplayed()))

            onView(withId(R.id.btnSubmitAnswer))
                .check(matches(isDisplayed()))
        }
    }

    // Выбор ответа + отправка блокирует кнопку
    @Test
    fun selectAnswerAndSubmit_disablesSubmitButton() {
        val scenario = launch()

        scenario.onActivity { activity ->
            val container =
                activity.findViewById<LinearLayout>(R.id.answersContainer)

            // гарантируем, что ответы есть
            assert(container.childCount > 0)

            // кликаем по первой карточке ответа
            val firstAnswer: View = container.getChildAt(0)
            firstAnswer.performClick()
        }

        onView(withId(R.id.btnSubmitAnswer))
            .perform(click())

        onView(withId(R.id.btnSubmitAnswer))
            .check(matches(not(isEnabled())))

        scenario.close()
    }

    // Диалог выхода появляется и отменяется
    @Test
    fun exitDialog_isShown_andCancelled() {
        launch().use {
            onView(withId(R.id.btnBackTest))
                .perform(click())

            onView(withText("Выход из теста"))
                .check(matches(isDisplayed()))

            onView(withText("Нет"))
                .perform(click())

            onView(withText("Выход из теста"))
                .check(doesNotExist())
        }
    }

    // Кнопка "Назад" скрыта на первом вопросе
    @Test
    fun previousButton_isHidden_onFirstQuestion() {
        launch().use {
            onView(withId(R.id.btnPrevious))
                .check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }
}