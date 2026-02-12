package com.example.termslearningapp

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.hamcrest.CoreMatchers.*
import org.hamcrest.core.IsInstanceOf.instanceOf
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class AuthorisationActivityTest {

    private fun createTestUser(
        context: Context,
        username: String,
        password: String,
        domainId: Int = 1
    ) {
        val dbHelper = DatabaseHelper(context)
        val db = dbHelper.writableDatabase

        val passwordHash = MessageDigest
            .getInstance("SHA-256")
            .digest(password.toByteArray())
            .joinToString("") { "%02x".format(it) }

        db.execSQL(
            """
        INSERT OR REPLACE INTO User (username, password_hash, domain_id)
        VALUES (?, ?, ?)
        """.trimIndent(),
            arrayOf(username, passwordHash, domainId)
        )

        db.close()
    }

    // ---------- TEST 1 (POSITIVE) ----------
    // Activity успешно запускается
    @Test
    fun authorisationActivity_isLaunchedSuccessfully() {
        ActivityScenario.launch(AuthorisationActivity::class.java)

        onView(withId(R.id.etUsername))
            .check(matches(isDisplayed()))

        onView(withId(R.id.etPassword))
            .check(matches(isDisplayed()))
    }

    // ---------- TEST 2 (POSITIVE) ----------
    // Успешная авторизация открывает MainMenuActivity
    @Test
    fun correctCredentials_openMainMenuActivity() {
        ActivityScenario.launch(AuthorisationActivity::class.java)

        val context = InstrumentationRegistry.getInstrumentation().targetContext

        createTestUser(
            context = context,
            username = "admin",
            password = "admin"
        )

        ActivityScenario.launch(AuthorisationActivity::class.java)

        onView(withId(R.id.etUsername))
            .perform(typeText("admin"), closeSoftKeyboard())

        onView(withId(R.id.etPassword))
            .perform(typeText("admin"), closeSoftKeyboard()) // пароль должен совпадать с БД

        onView(withId(R.id.btnConfirm))
            .perform(click())

        var resumedActivity: Activity? = null

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            resumedActivity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .first()
        }

        assertTrue(resumedActivity is MainMenuActivity)
    }

    // ---------- TEST 3 (POSITIVE) ----------
    // После успешной авторизации данные сохраняются в SharedPreferences
    @Test
    fun successfulLogin_savesUserSession() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // GIVEN — пользователь существует
        createTestUser(
            context = context,
            username = "admin",
            password = "admin"
        )

        ActivityScenario.launch(AuthorisationActivity::class.java)

        onView(withId(R.id.etUsername))
            .perform(typeText("admin"), closeSoftKeyboard())

        onView(withId(R.id.etPassword))
            .perform(typeText("admin"), closeSoftKeyboard())

        onView(withId(R.id.btnConfirm))
            .perform(click())

        // 🔑 Ждём завершения UI-очереди
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()

        // THEN — данные сохранены
        assertTrue(prefs.contains("user_id"))
        assertEquals("admin", prefs.getString("username", null))
    }

    // ---------- TEST 4 (NEGATIVE) ----------
    // Пустые поля логина и пароля → ошибка
    @Test
    fun emptyCredentials_showErrorMessage() {
        ActivityScenario.launch(AuthorisationActivity::class.java)

        onView(withId(R.id.btnConfirm))
            .perform(click())

        onView(withId(R.id.tvAuthError))
            .check(matches(isDisplayed()))
            .check(matches(withText("Введите логин и пароль")))
    }

    // ---------- TEST 5 (NEGATIVE) ----------
    // Неверный пароль → ошибка
    @Test
    fun wrongPassword_showErrorMessage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        // GIVEN — пользователь существует
        createTestUser(
            context = context,
            username = "testuser",
            password = "correctPass"
        )

        ActivityScenario.launch(AuthorisationActivity::class.java)

        // WHEN — вводим неправильный пароль
        onView(withId(R.id.etUsername))
            .perform(typeText("testuser"), closeSoftKeyboard())

        onView(withId(R.id.etPassword))
            .perform(typeText("wrongPass"), closeSoftKeyboard())

        onView(withId(R.id.btnConfirm))
            .perform(click())

        // THEN — ошибка неверного пароля
        onView(withId(R.id.tvAuthError))
            .check(matches(isDisplayed()))
            .check(matches(withText("Неверный пароль, попробуйте ещё раз")))
    }
}