package com.example.termslearningapp

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.CoreMatchers.not
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LearningActivityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()

        // Устанавливаем user_session, иначе activity сразу finish()
        val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
        prefs.edit().putInt("user_id", 1).apply()
    }

    @Test
    fun displaysTermAndDefinition_onLaunch() {
        val intent = Intent(context, LearningActivity::class.java)
        intent.putExtra("level", 1)
        intent.putExtra("domain_id", 1)

        ActivityScenario.launch<LearningActivity>(intent).use {
            // Проверяем, что термин и определение отображаются
            onView(withId(R.id.tvTerm)).check(matches(isDisplayed()))
            onView(withId(R.id.tvDefinition)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun toggleDefinition_hidesAndShowsDefinition() {
        val intent = Intent(context, LearningActivity::class.java)
        intent.putExtra("level", 1)
        intent.putExtra("domain_id", 1)

        ActivityScenario.launch<LearningActivity>(intent).use {
            // Сначала скрываем
            onView(withId(R.id.btnToggleDefinition)).perform(click())
            onView(withId(R.id.tvDefinition)).check(matches(withText("")))

            // Потом показываем обратно
            onView(withId(R.id.btnToggleDefinition)).perform(click())
            onView(withId(R.id.tvDefinition)).check(matches(not(withText(""))))
        }
    }

    @Test
    fun navigationButtons_showOrHide() {
        val intent = Intent(context, LearningActivity::class.java)
        intent.putExtra("level", 1)
        intent.putExtra("domain_id", 1)

        ActivityScenario.launch<LearningActivity>(intent).use {
            // При старте кнопки Previous и Next должны быть скрыты
            onView(withId(R.id.btnPrevious)).check(matches(withEffectiveVisibility(Visibility.GONE)))
            onView(withId(R.id.btnNext)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }

    @Test
    fun exitDialog_showsAndCanCancel() {
        val intent = Intent(context, LearningActivity::class.java)
        intent.putExtra("level", 1)
        intent.putExtra("domain_id", 1)

        ActivityScenario.launch<LearningActivity>(intent).use {
            // Кликаем по кнопке "Back"
            onView(withId(R.id.btnBack)).perform(click())

            // Проверяем, что диалог с заголовком "Выход из режима обучения" появился
            onView(withText("Выход из режима обучения")).check(matches(isDisplayed()))

            // Нажимаем "Нет" (отмена)
            onView(withText("Нет")).perform(click())

            // Диалог должен исчезнуть, activity не закрыта
            onView(withText("Выход из режима обучения")).check(doesNotExist())
        }
    }
}