package com.example.termslearningapp

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.hamcrest.CoreMatchers.instanceOf
import org.junit.Assert.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.platform.app.InstrumentationRegistry
import android.app.Activity

@RunWith(AndroidJUnit4::class)
class LoginActivityTest {

    // ---------- TEST 1 (POSITIVE) ----------
    // Activity успешно запускается
    @Test
    fun loginActivity_isLaunchedSuccessfully() {
        ActivityScenario.launch(LoginActivity::class.java)

        onView(withId(R.id.btnAuthorisation))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btnRegistration))
            .check(matches(isDisplayed()))
    }

    // ---------- TEST 2 (POSITIVE) ----------
    // Нажатие "Авторизация" открывает AuthorisationActivity
    @Test
    fun clickAuthorisationButton_opensAuthorisationActivity() {
        ActivityScenario.launch(LoginActivity::class.java)

        onView(withId(R.id.btnAuthorisation))
            .perform(click())

        var resumedActivity: Activity? = null

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            resumedActivity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .first()
        }

        assertThat(
            resumedActivity,
            instanceOf(AuthorisationActivity::class.java)
        )
    }

    // ---------- TEST 3 (POSITIVE) ----------
    // Нажатие "Регистрация" открывает RegistrationActivity
    @Test
    fun clickRegistrationButton_opensRegistrationActivity() {
        ActivityScenario.launch(LoginActivity::class.java)

        onView(withId(R.id.btnRegistration))
            .perform(click())

        var resumedActivity: Activity? = null

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            resumedActivity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .first()
        }

        assertThat(
            resumedActivity,
            instanceOf(RegistrationActivity::class.java)
        )
    }

    // ---------- TEST 4 (NEGATIVE) ----------
    // Activity корректно пересоздаётся (например, поворот экрана)
    @Test
    fun loginActivity_recreatesWithoutCrash() {
        val scenario = ActivityScenario.launch(LoginActivity::class.java)

        scenario.recreate()

        onView(withId(R.id.btnAuthorisation))
            .check(matches(isDisplayed()))
    }

    // ---------- TEST 5 (NEGATIVE) ----------
    // Кнопки активны и доступны для нажатия
    @Test
    fun buttons_areEnabled_andClickable() {
        ActivityScenario.launch(LoginActivity::class.java)

        onView(withId(R.id.btnAuthorisation))
            .check(matches(isEnabled()))
            .check(matches(isClickable()))

        onView(withId(R.id.btnRegistration))
            .check(matches(isEnabled()))
            .check(matches(isClickable()))
    }
}