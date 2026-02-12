package com.example.termslearningapp

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.random.Random

class DatabaseHelper(private val context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "vocabulary.db"
        private const val DB_VERSION = 1
    }

    private var mDatabase: SQLiteDatabase? = null

    init {
        copyDatabaseIfNeeded()
        openDatabase()
    }

    // Копируем БД из assets в /data/data/... только если её нет
    private fun copyDatabaseIfNeeded() {
        val dbFile = context.getDatabasePath(DB_NAME)
        if (!dbFile.exists()) {
            dbFile.parentFile?.mkdirs()
            val inputStream: InputStream = context.assets.open(DB_NAME)
            val outputStream: OutputStream = FileOutputStream(dbFile)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.flush()
            outputStream.close()
        }
    }

    // Открываем БД
    private fun openDatabase() {
        val dbFile = context.getDatabasePath(DB_NAME)
        mDatabase = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
    }

    override fun onCreate(db: SQLiteDatabase?) {
        // Не используется, БД уже готова
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        // Не используется
    }

    // Возвращаем случайный термин по уровню и предметной области
    fun getRandomConcept(difficulty: Int, domainId: Int): Concept? {
        val cursor: Cursor = mDatabase!!.rawQuery(
            "SELECT id, term, definition, difficulty, domain_id FROM Concept WHERE difficulty=? AND domain_id=?",
            arrayOf(difficulty.toString(), domainId.toString())
        )

        return if (cursor.count > 0) {
            val randomIndex = Random.nextInt(cursor.count)
            cursor.moveToPosition(randomIndex)
            val concept = Concept(
                id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                term = cursor.getString(cursor.getColumnIndexOrThrow("term")),
                definition = cursor.getString(cursor.getColumnIndexOrThrow("definition")),
                difficulty = cursor.getInt(cursor.getColumnIndexOrThrow("difficulty")),
                domainId = cursor.getInt(cursor.getColumnIndexOrThrow("domain_id"))
            )
            cursor.close()
            concept
        } else {
            cursor.close()
            null
        }
    }

    fun getRelatedConcepts(conceptId: Int): Map<String, List<Concept>> {
        val db = readableDatabase
        val map = mutableMapOf<String, MutableList<Concept>>()

        val categories = mapOf(
            "is_a" to "Это…",
            "part_of" to "Часть…",
            "related_to" to "Связано с…",
            "prerequisite" to "Сначала изучи…"
        )

        for ((type, displayName) in categories) {
            val cursor = db.rawQuery(
                "SELECT c.id, c.term, c.definition, c.difficulty, c.domain_id " +
                        "FROM Concept c " +
                        "JOIN ConceptRelation cr ON c.id = cr.target_concept_id " +
                        "JOIN RelationType rt ON cr.relation_type_id = rt.id " +
                        "WHERE cr.source_concept_id = ? AND rt.name = ?",
                arrayOf(conceptId.toString(), type)
            )
            val list = mutableListOf<Concept>()
            if (cursor.moveToFirst()) {
                do {
                    list.add(
                        Concept(
                            id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                            term = cursor.getString(cursor.getColumnIndexOrThrow("term")),
                            definition = cursor.getString(cursor.getColumnIndexOrThrow("definition")),
                            difficulty = cursor.getInt(cursor.getColumnIndexOrThrow("difficulty")),
                            domainId = cursor.getInt(cursor.getColumnIndexOrThrow("domain_id"))
                        )
                    )
                } while (cursor.moveToNext())
            }
            cursor.close()
            map[displayName] = list
        }

        db.close()
        return map
    }

    private fun getLevelSortIndex(conceptLevel: Int, currentLevel: Int): Int {
        return when (currentLevel) {
            1 -> when (conceptLevel) {
                1 -> 0; 2 -> 1; 3 -> 2; else -> 3
            }

            2 -> when (conceptLevel) {
                2 -> 0; 1 -> 1; 3 -> 2; else -> 3
            }

            3 -> when (conceptLevel) {
                3 -> 0; 1 -> 1; 2 -> 2; else -> 3
            }

            else -> conceptLevel
        }
    }

    fun getConceptsByLevelAndDomain(level: Int, domainId: Int): List<Concept> {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM Concept WHERE difficulty = ? AND domain_id = ?",
            arrayOf(level.toString(), domainId.toString())
        )
        val list = mutableListOf<Concept>()
        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id")) // добавляем id
                val term = cursor.getString(cursor.getColumnIndexOrThrow("term"))
                val definition = cursor.getString(cursor.getColumnIndexOrThrow("definition"))
                val difficulty = cursor.getInt(cursor.getColumnIndexOrThrow("difficulty"))
                val domainIdDb = cursor.getInt(cursor.getColumnIndexOrThrow("domain_id"))
                list.add(Concept(id, term, definition, difficulty, domainIdDb))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    // Класс-модель Concept
    data class Concept(
        val id: Int,
        val term: String,
        val definition: String,
        val difficulty: Int,
        val domainId: Int
    )

    data class User(
        val id: Int,
        val username: String,
        val password: String,
        val domainId: Int
    )

    fun getUserByUsername(username: String): User? {
        val cursor = mDatabase!!.rawQuery(
            "SELECT id, username, password_hash, domain_id FROM User WHERE username = ?",
            arrayOf(username)
        )

        if (!cursor.moveToFirst()) {
            cursor.close()
            return null
        }

        val user = User(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
            username = cursor.getString(cursor.getColumnIndexOrThrow("username")),
            password = cursor.getString(cursor.getColumnIndexOrThrow("password_hash")),
            domainId = cursor.getInt(cursor.getColumnIndexOrThrow("domain_id"))
        )

        cursor.close()
        return user
    }

    // ======================= USER PROGRESS =======================

    data class UserProgress(
        val id: Int,
        val userId: Int,
        val conceptId: Int,
        val status: String,
        val number: Int
    )

    // ---------- Получить прогресс по пользователю и термину ----------
    fun getUserProgress(userId: Int, conceptId: Int): UserProgress? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            """
        SELECT id, user_id, concept_id, status, number
        FROM UserProgress
        WHERE user_id = ? AND concept_id = ?
        """.trimIndent(),
            arrayOf(userId.toString(), conceptId.toString())
        )

        val result = if (cursor.moveToFirst()) {
            UserProgress(
                id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                userId = cursor.getInt(cursor.getColumnIndexOrThrow("user_id")),
                conceptId = cursor.getInt(cursor.getColumnIndexOrThrow("concept_id")),
                status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                number = cursor.getInt(cursor.getColumnIndexOrThrow("number"))
            )
        } else null

        cursor.close()
        return result
    }

    // ---------- Вставка новой записи ----------
    fun insertUserProgress(
        userId: Int,
        conceptId: Int,
        status: String,
        number: Int
    ) {
        val db = writableDatabase
        db.execSQL(
            """
        INSERT INTO UserProgress (user_id, concept_id, status, number)
        VALUES (?, ?, ?, ?)
        """.trimIndent(),
            arrayOf(userId, conceptId, status, number)
        )
    }

    // ---------- Увеличить число просмотров (Learning) ----------
    fun incrementViewCount(
        userId: Int,
        conceptId: Int,
        incrementBy: Int = 1
    ) {
        val db = writableDatabase
        db.execSQL(
            """
        UPDATE UserProgress
        SET number = number + ?
        WHERE user_id = ? AND concept_id = ?
        """.trimIndent(),
            arrayOf(incrementBy, userId, conceptId)
        )
    }

    // ---------- Обновить статус после теста ----------
    fun updateStatusAfterTest(
        userId: Int,
        conceptId: Int,
        newStatus: String
    ) {
        val db = writableDatabase
        db.execSQL(
            """
        UPDATE UserProgress
        SET status = ?
        WHERE user_id = ? AND concept_id = ?
        """.trimIndent(),
            arrayOf(newStatus, userId, conceptId)
        )
    }

    // ---------- UPSERT после теста ----------
    fun upsertProgressAfterTest(
        userId: Int,
        conceptId: Int,
        status: String
    ) {
        val existing = getUserProgress(userId, conceptId)

        if (existing == null) {
            insertUserProgress(
                userId = userId,
                conceptId = conceptId,
                status = status,
                number = 1
            )
        } else {
            updateStatusAfterTest(
                userId = userId,
                conceptId = conceptId,
                newStatus = status
            )
        }
    }

    // ---------- Batch-обновление из LearningActivity ----------
    fun applyLearningProgressBatch(
        userId: Int,
        views: Map<Int, Int> // conceptId -> count
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for ((conceptId, count) in views) {
                val existing = getUserProgress(userId, conceptId)
                if (existing == null) {
                    insertUserProgress(
                        userId = userId,
                        conceptId = conceptId,
                        status = "просмотрено",
                        number = count
                    )
                } else {
                    incrementViewCount(
                        userId = userId,
                        conceptId = conceptId,
                        incrementBy = count
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getUserProgressWithConcept(userId: Int): List<MyProgressActivity.ProgressItem> {
        val db = readableDatabase
        val cursor = db.rawQuery(
            """
        SELECT c.term, up.status, up.number, c.difficulty
        FROM UserProgress up
        JOIN Concept c ON up.concept_id = c.id
        WHERE up.user_id = ?
        """.trimIndent(),
            arrayOf(userId.toString())
        )

        val list = mutableListOf<MyProgressActivity.ProgressItem>()
        if (cursor.moveToFirst()) {
            do {
                val term = cursor.getString(cursor.getColumnIndexOrThrow("term"))
                val status = cursor.getString(cursor.getColumnIndexOrThrow("status"))
                val number = cursor.getInt(cursor.getColumnIndexOrThrow("number"))
                val difficulty = cursor.getInt(cursor.getColumnIndexOrThrow("difficulty"))
                list.add(MyProgressActivity.ProgressItem(term, difficulty, status, number))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }
}