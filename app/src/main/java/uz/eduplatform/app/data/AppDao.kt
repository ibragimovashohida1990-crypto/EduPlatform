package uz.eduplatform.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // ---- Foydalanuvchilar ----
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: User): Long

    @Query("SELECT * FROM users WHERE login = :login LIMIT 1")
    suspend fun findUser(login: String): User?

    @Query("UPDATE users SET isAdmin = :admin WHERE id = :id")
    suspend fun setAdmin(id: Long, admin: Boolean)

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeUser(id: Long): Flow<User?>

    @Query("SELECT * FROM users ORDER BY isAdmin DESC, name")
    fun allUsers(): Flow<List<User>>

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUser(id: Long)

    @Query("DELETE FROM completed_lessons WHERE userId = :id")
    suspend fun deleteCompletedByUser(id: Long)

    @Query("DELETE FROM test_results WHERE userId = :id")
    suspend fun deleteResultsByUser(id: Long)

    @Query("DELETE FROM notes WHERE userId = :id")
    suspend fun deleteNotesByUser(id: Long)

    // ---- Kurslar va darslar ----
    @Query("SELECT * FROM courses ORDER BY id")
    fun courses(): Flow<List<Course>>

    @Query("SELECT * FROM courses WHERE id = :id")
    suspend fun course(id: Long): Course?

    @Query("SELECT * FROM lessons ORDER BY courseId, orderNo")
    fun allLessons(): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE courseId = :courseId ORDER BY orderNo")
    fun lessons(courseId: Long): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE id = :id")
    suspend fun lesson(id: Long): Lesson?

    @Query("SELECT * FROM questions WHERE courseId = :courseId ORDER BY id")
    suspend fun questions(courseId: Long): List<Question>

    @Query("SELECT * FROM questions WHERE courseId = :courseId ORDER BY id")
    fun observeQuestions(courseId: Long): Flow<List<Question>>

    @Query("UPDATE lessons SET videoUrl = '' WHERE videoUrl LIKE '%youtube.com/results%'")
    suspend fun clearSearchLinks()

    @Query("UPDATE lessons SET videoUrl = :url WHERE id = :id AND videoUrl = ''")
    suspend fun setVideoIfBlank(id: Long, url: String)

    // ---- Admin: yozish/o'chirish ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(item: Course)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(item: Lesson)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(item: Question)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourse(id: Long)

    @Query("DELETE FROM lessons WHERE id = :id")
    suspend fun deleteLesson(id: Long)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestion(id: Long)

    @Query("DELETE FROM lessons WHERE courseId = :courseId")
    suspend fun deleteLessonsByCourse(courseId: Long)

    @Query("DELETE FROM questions WHERE courseId = :courseId")
    suspend fun deleteQuestionsByCourse(courseId: Long)

    @Query("DELETE FROM completed_lessons WHERE courseId = :courseId")
    suspend fun deleteCompletedByCourse(courseId: Long)

    @Query("DELETE FROM completed_lessons WHERE lessonId = :lessonId")
    suspend fun deleteCompletedByLesson(lessonId: Long)

    @Query("DELETE FROM test_results WHERE courseId = :courseId")
    suspend fun deleteResultsByCourse(courseId: Long)

    // ---- Statistika ----
    @Query("SELECT COUNT(*) FROM users") fun userCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM courses") fun courseCountFlow(): Flow<Int>
    @Query("SELECT COUNT(*) FROM lessons") fun lessonCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM questions") fun questionCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM test_results") fun resultCount(): Flow<Int>

    // ---- Progress ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markCompleted(item: CompletedLesson)

    @Query("SELECT lessonId FROM completed_lessons WHERE userId = :userId")
    fun completedIds(userId: Long): Flow<List<Long>>

    @Insert
    suspend fun insertResult(result: TestResult)

    @Query("SELECT * FROM test_results WHERE userId = :userId ORDER BY date DESC")
    fun results(userId: Long): Flow<List<TestResult>>

    // ---- Daftar ----
    @Query("SELECT * FROM notes WHERE userId = :userId ORDER BY updatedAt DESC")
    fun notes(userId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun note(id: Long): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    // ---- Firebase sinxronlash uchun ----
    @Query("SELECT * FROM courses") suspend fun courseList(): List<Course>
    @Query("SELECT * FROM lessons") suspend fun lessonList(): List<Lesson>
    @Query("SELECT * FROM questions") suspend fun questionList(): List<Question>
    @Query("SELECT id FROM lessons WHERE courseId = :courseId") suspend fun lessonIdsOfCourse(courseId: Long): List<Long>
    @Query("SELECT id FROM questions WHERE courseId = :courseId") suspend fun questionIdsOfCourse(courseId: Long): List<Long>

    @Query("SELECT * FROM completed_lessons WHERE userId = :userId") suspend fun completedList(userId: Long): List<CompletedLesson>
    @Query("SELECT * FROM test_results WHERE userId = :userId") suspend fun resultList(userId: Long): List<TestResult>
    @Query("SELECT date FROM test_results WHERE userId = :userId") suspend fun resultDates(userId: Long): List<Long>
    @Query("SELECT * FROM notes WHERE userId = :userId") suspend fun noteList(userId: Long): List<Note>

    // ---- Boshlang'ich ma'lumotlar ----
    @Query("SELECT COUNT(*) FROM courses")
    suspend fun courseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(items: List<Course>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(items: List<Lesson>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(items: List<Question>)
}
