package com.example.termslearningapp

import android.app.Activity
import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RegistrationActivityTest {

    // ---------- TEST 1 (POSITIVE) ----------
    // Activity успешно запускается
    @Test
    fun registrationActivity_isLaunchedSuccessfully() {
        ActivityScenario.launch(RegistrationActivity::class.java)

        onView(withId(R.id.etUsername))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btnRegister))
            .check(matches(isDisplayed()))
    }

    // ---------- TEST 2 (POSITIVE) ----------
    // Успешная регистрация открывает MainMenuActivity
    @Test
    fun correctData_opensMainMenuActivity() {
        val uniqueUsername = "user_" + UUID.randomUUID().toString().take(6)

        ActivityScenario.launch(RegistrationActivity::class.java)

        onView(withId(R.id.etUsername))
            .perform(typeText(uniqueUsername), closeSoftKeyboard())

        onView(withId(R.id.etPassword))
            .perform(typeText("validPass"), closeSoftKeyboard())

        onView(withId(R.id.etPasswordRepeat))
            .perform(typeText("validPass"), closeSoftKeyboard())

        onView(withId(R.id.btnRegister))
            .perform(click())

        var resumedActivity: Activity? = null

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            resumedActivity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .first()
        }

        assertTrue(resumedActivity is MainMenuActivity)
    }

    // ---------- TEST 3 (NEGATIVE) ----------
    // Пустые поля → сообщение об ошибке
    @Test
    fun emptyFields_showError() {
        ActivityScenario.launch(RegistrationActivity::class.java)

        onView(withId(R.id.btnRegister))
            .perform(click())

        onView(withId(R.id.tvRegError))
            .check(matches(isDisplayed()))
            .check(matches(withText("Заполните все поля")))
    }

    // ---------- TEST 4 (NEGATIVE) ----------
    // Пароли не совпадают → сообщение об ошибке
    @Test
    fun differentPasswords_showError() {
        val uniqueUsername = "user_" + UUID.randomUUID().toString().take(6)

        ActivityScenario.launch(RegistrationActivity::class.java)

        onView(withId(R.id.etUsername))
            .perform(typeText(uniqueUsername), closeSoftKeyboard())

        onView(withId(R.id.etPassword))
            .perform(typeText("password1"), closeSoftKeyboard())

        onView(withId(R.id.etPasswordRepeat))
            .perform(typeText("password2"), closeSoftKeyboard())

        onView(withId(R.id.btnRegister))
            .perform(click())

        onView(withId(R.id.tvRegError))
            .check(matches(isDisplayed()))
            .check(matches(withText("Пароли не совпадают")))
    }
}