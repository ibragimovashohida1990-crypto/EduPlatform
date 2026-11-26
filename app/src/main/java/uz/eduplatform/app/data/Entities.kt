package uz.eduplatform.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["login"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val login: String,          // email, telefon yoki admin login
    val passwordHash: String,
    val isAdmin: Boolean = false
)

@Entity(tableName = "courses")
data class Course(
    @PrimaryKey val id: Long,
    val title: String,
    val description: String,
    val icon: String,
    val titleRu: String = "",
    val descriptionRu: String = ""
)

@Entity(tableName = "lessons", indices = [Index("courseId")])
data class Lesson(
    @PrimaryKey val id: Long,
    val courseId: Long,
    val orderNo: Int,
    val title: String,
    val summary: String,
    val content: String,
    val videoUrl: String,
    val titleRu: String = "",
    val summaryRu: String = "",
    val contentRu: String = ""
)

@Entity(tableName = "questions", indices = [Index("courseId")])
data class Question(
    @PrimaryKey val id: Long,
    val courseId: Long,
    val text: String,
    val options: String,        // "A|B|C|D"
    val correctIndex: Int,
    val textRu: String = "",
    val optionsRu: String = ""
)

@Entity(tableName = "completed_lessons", primaryKeys = ["userId", "lessonId"])
data class CompletedLesson(val userId: Long, val lessonId: Long, val courseId: Long)

@Entity(tableName = "test_results")
data class TestResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val courseId: Long,
    val score: Int,
    val total: Int,
    val date: Long
)

/** Daftar yozuvi. type: "word" | "text" | "exercise" */
@Entity(tableName = "notes", indices = [Index("userId")])
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val type: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)
