package com.example.omrgrader.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.Transaction
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "students")
data class Student(
    @PrimaryKey val studentId: String,
    val code: String,
    val name: String,
    val section: String,
    /** Subject/course names, separated by ';' when a student takes several. */
    @ColumnInfo(defaultValue = "''") val className: String = "",
)

@Entity(tableName = "exams")
data class Exam(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val yearLevel: Int,
    val section: String,
    val subject: String,
    val configJson: String,
    val passPercent: Int = 60,
    val createdAt: Long = System.currentTimeMillis(),
)

/** answers: one char per question, 'A'..'E' or '-' if not set. */
@Entity(tableName = "answer_keys", primaryKeys = ["examId", "setCode"])
data class AnswerKey(
    val examId: Long,
    val setCode: String,
    val answers: String,
)

/** answers: one char per question: 'A'..'E', '-' blank, '*' double mark. */
@Entity(tableName = "results", indices = [Index(value = ["examId", "studentId"], unique = true)])
data class ScanRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: String,
    val studentName: String,
    val section: String,
    val setCode: String,
    val answers: String,
    val score: Int,
    val total: Int,
    val scannedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "questions")
data class Question(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val topic: String,
    val difficulty: String,      // Easy | Moderate | Difficult
    val text: String,
    val optA: String,
    val optB: String,
    val optC: String,
    val optD: String,
    val optE: String = "",
    val answer: String,          // "A".."E"
) {
    fun options(): List<String> = listOf(optA, optB, optC, optD, optE)
}

@Entity(tableName = "tos")
data class Tos(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subject: String,
    val totalItems: Int,
    val easyPct: Int,
    val modPct: Int,
    val hardPct: Int,
    val rowsJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A question as it was printed on one set of one exam (a snapshot, so later edits to the bank don't change old papers). */
@Entity(tableName = "paper_items")
data class PaperItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val setCode: String,
    val position: Int,
    val topic: String,
    val difficulty: String,
    val text: String,
    val optA: String,
    val optB: String,
    val optC: String,
    val optD: String,
    val optE: String,
    val answer: String,
) {
    fun options(): List<String> = listOf(optA, optB, optC, optD, optE)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY subject, topic, difficulty, id")
    fun all(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun find(id: Long): Question?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(q: Question): Long

    @Insert
    suspend fun insertAll(list: List<Question>)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface TosDao {
    @Query("SELECT * FROM tos ORDER BY createdAt DESC")
    fun all(): Flow<List<Tos>>

    @Query("SELECT * FROM tos WHERE id = :id")
    suspend fun find(id: Long): Tos?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(t: Tos): Long

    @Query("DELETE FROM tos WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PaperDao {
    @Query("SELECT * FROM paper_items WHERE examId = :examId ORDER BY setCode, position")
    fun forExam(examId: Long): Flow<List<PaperItem>>

    @Insert
    suspend fun insertAll(list: List<PaperItem>)

    @Query("SELECT * FROM paper_items WHERE examId = :examId")
    suspend fun forExamOnce(examId: Long): List<PaperItem>

    @Update
    suspend fun updateAll(list: List<PaperItem>)

    @Query("DELETE FROM paper_items WHERE examId = :examId")
    suspend fun deleteForExam(examId: Long)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY section, name")
    fun all(): Flow<List<Student>>

    @Query("SELECT studentId FROM students")
    suspend fun ids(): List<String>

    @Query("SELECT * FROM students WHERE studentId = :id")
    suspend fun find(id: String): Student?

    @Query("DELETE FROM students WHERE studentId IN (:ids)")
    suspend fun deleteIds(ids: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(s: Student)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<Student>)

    @Delete
    suspend fun delete(s: Student)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY yearLevel, section, createdAt DESC")
    fun all(): Flow<List<Exam>>

    @Query("SELECT * FROM exams WHERE id = :id")
    fun observe(id: Long): Flow<Exam?>

    @Insert
    suspend fun insert(e: Exam): Long

    @Query("SELECT * FROM exams WHERE id = :id")
    suspend fun get(id: Long): Exam?

    @Update
    suspend fun update(e: Exam)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface KeyDao {
    @Query("SELECT * FROM answer_keys WHERE examId = :examId")
    fun forExam(examId: Long): Flow<List<AnswerKey>>

    @Query("SELECT * FROM answer_keys WHERE examId = :examId")
    suspend fun forExamOnce(examId: Long): List<AnswerKey>

    @Query("SELECT * FROM answer_keys WHERE examId = :examId AND setCode = :setCode")
    suspend fun find(examId: Long, setCode: String): AnswerKey?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<AnswerKey>)

    @Query("DELETE FROM answer_keys WHERE examId = :examId")
    suspend fun deleteForExam(examId: Long)
}

@Dao
interface ResultDao {
    @Query("SELECT * FROM results")
    fun all(): Flow<List<ScanRecord>>

    @Query("SELECT * FROM results WHERE examId = :examId ORDER BY score DESC, studentName")
    fun forExam(examId: Long): Flow<List<ScanRecord>>

    @Query("SELECT * FROM results WHERE id = :id")
    fun observe(id: Long): Flow<ScanRecord?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(r: ScanRecord)

    @Query("DELETE FROM results WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM results WHERE examId = :examId")
    suspend fun deleteForExam(examId: Long)

    @Query("UPDATE OR IGNORE results SET studentId = :newId WHERE studentId = :oldId")
    suspend fun relink(oldId: String, newId: String)

    @Query("UPDATE results SET studentName = :name, section = :section WHERE studentId = :id")
    suspend fun refreshNames(id: String, name: String, section: String)
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE students ADD COLUMN className TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `questions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`subject` TEXT NOT NULL, `topic` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                "`optA` TEXT NOT NULL, `optB` TEXT NOT NULL, `optC` TEXT NOT NULL, `optD` TEXT NOT NULL, " +
                "`optE` TEXT NOT NULL, `answer` TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `subject` TEXT NOT NULL, `totalItems` INTEGER NOT NULL, " +
                "`easyPct` INTEGER NOT NULL, `modPct` INTEGER NOT NULL, `hardPct` INTEGER NOT NULL, " +
                "`rowsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `paper_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`examId` INTEGER NOT NULL, `setCode` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                "`topic` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                "`optA` TEXT NOT NULL, `optB` TEXT NOT NULL, `optC` TEXT NOT NULL, `optD` TEXT NOT NULL, " +
                "`optE` TEXT NOT NULL, `answer` TEXT NOT NULL)"
        )
    }
}

@Database(
    entities = [
        Student::class, Exam::class, AnswerKey::class, ScanRecord::class,
        Question::class, Tos::class, PaperItem::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun students(): StudentDao
    abstract fun exams(): ExamDao
    abstract fun keys(): KeyDao
    abstract fun results(): ResultDao
    abstract fun questions(): QuestionDao
    abstract fun tos(): TosDao
    abstract fun paper(): PaperDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "omr.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
