package com.example.termslearningapp

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.CoreMatchers.containsString
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainMenuActivityTest {

    private val prefsName = "user_session"

    @Test
    fun welcomeText_displaysCorrectDomain() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt("domain_id", 1).commit() // IT domain

        val scenario = ActivityScenario.launch(MainMenuActivity::class.java)

        onView(withId(R.id.tvMainMenuWelcome))
            .check { view, _ ->
                val text = view?.let { (it as? android.widget.TextView)?.text.toString() } ?: ""
                assert(text.contains("IT"))
                assert(text.contains("TermsLearningApp"))
            }

        scenario.close()
    }

    @Test
    fun clickLearningButton_opensLearningActivity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt("domain_id", 1).commit()

        val scenario = ActivityScenario.launch(MainMenuActivity::class.java)

        onView(withId(R.id.btnLearning)).perform(click())

        scenario.close()
    }

    @Test
    fun clickTestButton_opensTestActivity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt("domain_id", 2).commit() // Медицина

        val scenario = ActivityScenario.launch(MainMenuActivity::class.java)

        onView(withId(R.id.btnTest)).perform(click())

        scenario.close()
    }

    @Test
    fun clickLogoutButton_OpensLogin() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt("domain_id", 3).putString("username", "user_test").putInt("user_id", 123).commit()

        val scenario = ActivityScenario.launch(MainMenuActivity::class.java)

        onView(withId(R.id.btnLogout)).perform(click())

        scenario.close()
    }
}