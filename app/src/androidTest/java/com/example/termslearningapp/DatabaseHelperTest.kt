package com.example.termslearningapp

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseHelperTest {

    private lateinit var context: Context
    private lateinit var dbHelper: DatabaseHelper

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("vocabulary.db") // чистое состояние
        dbHelper = DatabaseHelper(context)
    }

    @After
    fun tearDown() {
        context.deleteDatabase("vocabulary.db")
    }

    // ---------- TEST 1 ----------
    @Test
    fun getRandomConcept_returnsConcept_whenExists() {
        val concept = dbHelper.getRandomConcept(difficulty = 1, domainId = 1)

        assertNotNull(concept)
        assertEquals(1, concept!!.difficulty)
        assertEquals(1, concept.domainId)
    }

    // ---------- TEST 2 ----------
    @Test
    fun insertUserProgress_and_getUserProgress_workCorrectly() {
        dbHelper.insertUserProgress(
            userId = 1,
            conceptId = 1,
            status = "изучается",
            number = 1
        )

        val progress = dbHelper.getUserProgress(1, 1)

        assertNotNull(progress)
        assertEquals("изучается", progress!!.status)
        assertEquals(1, progress.number)
    }

    // ---------- TEST 3 (NEGATIVE) ----------
    // Попытка получить несуществующий UserProgress
    @Test
    fun getUserProgress_returnsNull_whenRecordDoesNotExist() {
        val progress = dbHelper.getUserProgress(userId = 999, conceptId = 999)

        assertNull(progress)
    }

    // ---------- TEST 4 (NEGATIVE) ----------
    // Обновление статуса для несуществующей записи
    @Test
    fun updateStatusAfterTest_doesNotCrash_whenRecordDoesNotExist() {
        try {
            dbHelper.updateStatusAfterTest(
                userId = 999,
                conceptId = 999,
                newStatus = "пройдено"
            )
        } catch (e: Exception) {
            fail("Метод не должен выбрасывать исключение")
        }
    }
}