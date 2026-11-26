package uz.eduplatform.app.data

import android.content.Context
import android.widget.Toast
import com.google.android.gms.tasks.OnFailureListener
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * Firebase (Firestore) bilan sinxronlash.
 *  - kurslar, darslar, savollar bulutda saqlanadi; ilova ularni Room bazasiga ko'chirib turadi (offline ham ishlaydi);
 *  - faqat admin (Firestore'dagi admins/{uid} hujjati bor foydalanuvchi) yoza oladi (firestore.rules).
 * google-services.json bo'lmasa [enabled] = false va hech narsa qilinmaydi.
 */
class CloudSync(private val ctx: Context, private val dao: AppDao) {

    val enabled: Boolean = runCatching { FirebaseApp.getApps(ctx).isNotEmpty() }.getOrDefault(false)

    val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val fs: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var started = false

    private val onFail = OnFailureListener { e ->
        Toast.makeText(ctx, "Firebase: ${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
    }

    // ---------------- Bulutdan -> Room ----------------
    /**
     * Bulutdagi to'plam bo'sh bo'lmasa, Room'ni unga to'liq moslaydi (qo'shadi/yangilaydi/ortiqchasini o'chiradi).
     * Bo'sh bo'lsa (bulut hali to'ldirilmagan) lokal ma'lumotga tegmaydi.
     */
    fun start() {
        if (!enabled || started) return
        started = true

        fs.collection("courses").addSnapshotListener { snap, err ->
            if (snap == null || err != null || snap.isEmpty) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toCourse() }
            scope.launch {
                mutex.withLock {
                    dao.insertCourses(items)
                    val keep = items.map { it.id }.toSet()
                    dao.courseList().filter { it.id !in keep }.forEach { dao.deleteCourse(it.id) }
                }
            }
        }
        fs.collection("lessons").addSnapshotListener { snap, err ->
            if (snap == null || err != null || snap.isEmpty) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toLesson() }
            scope.launch {
                mutex.withLock {
                    dao.insertLessons(items)
                    val keep = items.map { it.id }.toSet()
                    dao.lessonList().filter { it.id !in keep }.forEach { dao.deleteLesson(it.id) }
                }
            }
        }
        fs.collection("questions").addSnapshotListener { snap, err ->
            if (snap == null || err != null || snap.isEmpty) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toQuestion() }
            scope.launch {
                mutex.withLock {
                    dao.insertQuestions(items)
                    val keep = items.map { it.id }.toSet()
                    dao.questionList().filter { it.id !in keep }.forEach { dao.deleteQuestion(it.id) }
                }
            }
        }
    }

    // ---------------- Admin: Room -> bulut ----------------
    fun pushCourse(c: Course) {
        if (enabled) fs.collection("courses").document(c.id.toString()).set(c.toMap()).addOnFailureListener(onFail)
    }

    fun pushLesson(l: Lesson) {
        if (enabled) fs.collection("lessons").document(l.id.toString()).set(l.toMap()).addOnFailureListener(onFail)
    }

    fun pushQuestion(q: Question) {
        if (enabled) fs.collection("questions").document(q.id.toString()).set(q.toMap()).addOnFailureListener(onFail)
    }

    fun deleteLesson(id: Long) {
        if (enabled) fs.collection("lessons").document(id.toString()).delete().addOnFailureListener(onFail)
    }

    fun deleteQuestion(id: Long) {
        if (enabled) fs.collection("questions").document(id.toString()).delete().addOnFailureListener(onFail)
    }

    fun deleteCourse(courseId: Long, lessonIds: List<Long>, questionIds: List<Long>) {
        if (!enabled) return
        val refs: List<DocumentReference> =
            listOf(fs.collection("courses").document(courseId.toString())) +
            lessonIds.map { fs.collection("lessons").document(it.toString()) } +
            questionIds.map { fs.collection("questions").document(it.toString()) }
        refs.chunked(400).forEach { part ->
            val batch = fs.batch()
            part.forEach { batch.delete(it) }
            batch.commit().addOnFailureListener(onFail)
        }
    }

    /** Telefondagi barcha kurs/dars/savollarni bulutga yuklaydi (birinchi marta to'ldirish uchun). Yuklangan sonni qaytaradi. */
    suspend fun pushAll(): Int {
        if (!enabled) return 0
        val ops = ArrayList<Pair<DocumentReference, Map<String, Any>>>()
        dao.courseList().forEach { ops += fs.collection("courses").document(it.id.toString()) to it.toMap() }
        dao.lessonList().forEach { ops += fs.collection("lessons").document(it.id.toString()) to it.toMap() }
        dao.questionList().forEach { ops += fs.collection("questions").document(it.id.toString()) to it.toMap() }
        ops.chunked(400).forEach { part ->
            val batch = fs.batch()
            part.forEach { (ref, data) -> batch.set(ref, data) }
            batch.commit().await()
        }
        return ops.size
    }

    // ---------------- Foydalanuvchi ----------------
    suspend fun isAdmin(uid: String): Boolean = try {
        fs.collection("admins").document(uid).get().await().exists()
    } catch (e: Exception) { false }

    /** Admin akkauntni o'chirgan (bloklagan) bo'lsa true. */
    suspend fun isDisabled(uid: String): Boolean = try {
        fs.collection("users").document(uid).get().await().getBoolean("disabled") == true
    } catch (e: Exception) { false }

    /** Profil (ism, login). merge — admin qo'ygan "disabled" belgisini o'chirib yubormaydi. */
    fun saveProfile(uid: String, name: String, login: String) {
        if (!enabled) return
        fs.collection("users").document(uid).set(
            mapOf("name" to name, "login" to login, "createdAt" to System.currentTimeMillis()),
            SetOptions.merge()
        ).addOnFailureListener(onFail)
    }

    // ---------------- Foydalanuvchi ma'lumotlari: progress, natijalar, daftar ----------------
    private val cloudPrefs = ctx.getSharedPreferences("cloud", Context.MODE_PRIVATE)
    private val userRegs = ArrayList<ListenerRegistration>()
    private var adminReg: ListenerRegistration? = null
    private var gen = 0

    private fun myDoc(): DocumentReference? {
        val uid = if (enabled) auth.currentUser?.uid else null
        return uid?.let { fs.collection("users").document(it) }
    }

    fun pushCompleted(c: CompletedLesson) {
        myDoc()?.collection("completed")?.document(c.lessonId.toString())
            ?.set(mapOf("courseId" to c.courseId, "at" to System.currentTimeMillis()))
            ?.addOnFailureListener(onFail)
    }

    fun pushResult(r: TestResult) {
        myDoc()?.collection("results")?.document(r.date.toString())
            ?.set(mapOf("courseId" to r.courseId, "score" to r.score, "total" to r.total))
            ?.addOnFailureListener(onFail)
    }

    fun pushNote(n: Note) {
        myDoc()?.collection("notes")?.document(n.createdAt.toString())
            ?.set(n.toMap())?.addOnFailureListener(onFail)
    }

    fun deleteNote(createdAt: Long) {
        myDoc()?.collection("notes")?.document(createdAt.toString())?.delete()?.addOnFailureListener(onFail)
    }

    /** Kirgandan keyin chaqiriladi: eski lokal ma'lumotni bir marta bulutga yuklaydi, so'ng bulutni Room'ga ko'chirib turadi. */
    fun startUserSync(uid: String, localId: Long) {
        if (!enabled) return
        stopUserSync()
        val myGen = ++gen
        scope.launch {
            migrateOnce(uid, localId)
            withContext(Dispatchers.Main) { if (myGen == gen) registerUserListeners(uid, localId) }
        }
    }

    fun stopUserSync() {
        gen++
        userRegs.forEach { it.remove() }
        userRegs.clear()
        adminReg?.remove()
        adminReg = null
    }

    private suspend fun migrateOnce(uid: String, localId: Long) {
        if (cloudPrefs.getBoolean("migrated_$uid", false)) return
        val u = fs.collection("users").document(uid)
        val ops = ArrayList<Pair<DocumentReference, Map<String, Any>>>()
        dao.completedList(localId).forEach {
            ops += u.collection("completed").document(it.lessonId.toString()) to
                mapOf<String, Any>("courseId" to it.courseId, "at" to System.currentTimeMillis())
        }
        dao.resultList(localId).forEach {
            ops += u.collection("results").document(it.date.toString()) to
                mapOf<String, Any>("courseId" to it.courseId, "score" to it.score, "total" to it.total)
        }
        dao.noteList(localId).forEach {
            ops += u.collection("notes").document(it.createdAt.toString()) to it.toMap()
        }
        ops.chunked(400).forEach { part ->
            val batch = fs.batch()
            part.forEach { (ref, data) -> batch.set(ref, data) }
            batch.commit().addOnFailureListener(onFail)   // lokal keshga darhol yoziladi, internet bo'lsa yuboriladi
        }
        cloudPrefs.edit().putBoolean("migrated_$uid", true).apply()
    }

    private fun registerUserListeners(uid: String, localId: Long) {
        val u = fs.collection("users").document(uid)

        userRegs += u.collection("completed").addSnapshotListener { snap, err ->
            if (snap == null || err != null) return@addSnapshotListener
            val items = snap.documents.mapNotNull { d ->
                val lid = d.id.toLongOrNull() ?: return@mapNotNull null
                CompletedLesson(localId, lid, d.getLong("courseId") ?: 0L)
            }
            scope.launch { mutex.withLock { items.forEach { dao.markCompleted(it) } } }
        }

        userRegs += u.collection("results").addSnapshotListener { snap, err ->
            if (snap == null || err != null) return@addSnapshotListener
            val items = snap.documents.mapNotNull { d ->
                val date = d.id.toLongOrNull() ?: return@mapNotNull null
                TestResult(0, localId, d.getLong("courseId") ?: return@mapNotNull null,
                    (d.getLong("score") ?: 0L).toInt(), (d.getLong("total") ?: 0L).toInt(), date)
            }
            scope.launch {
                mutex.withLock {
                    val have = dao.resultDates(localId).toSet()
                    items.filter { it.date !in have }.forEach { dao.insertResult(it) }
                }
            }
        }

        userRegs += u.collection("notes").addSnapshotListener { snap, err ->
            if (snap == null || err != null) return@addSnapshotListener
            if (snap.isEmpty && snap.metadata.isFromCache) return@addSnapshotListener
            val items = snap.documents.mapNotNull { d ->
                val created = d.id.toLongOrNull() ?: return@mapNotNull null
                Note(0, localId, d.getString("type") ?: "text", d.getString("title") ?: "",
                    d.getString("content") ?: "", created, d.getLong("updatedAt") ?: created)
            }
            scope.launch {
                mutex.withLock {
                    val local = dao.noteList(localId)
                    val byCreated = local.associateBy { it.createdAt }
                    items.forEach { n ->
                        val ex = byCreated[n.createdAt]
                        if (ex == null) dao.upsertNote(n)
                        else if (n.updatedAt > ex.updatedAt) dao.upsertNote(n.copy(id = ex.id))
                    }
                    val keep = items.map { it.createdAt }.toSet()
                    local.filter { it.createdAt !in keep }.forEach { dao.deleteNote(it.id) }
                }
            }
        }
    }

    // ---------------- Admin: foydalanuvchilar ro'yxati va statistika ----------------
    /** Admin uchun: bulutdagi foydalanuvchilarni Room ro'yxatiga ko'chirib turadi. */
    fun startAdminSync() {
        if (!enabled || adminReg != null) return
        adminReg = fs.collection("users").addSnapshotListener { snap, err ->
            if (snap == null || err != null) return@addSnapshotListener
            val docs = snap.documents
            scope.launch {
                mutex.withLock {
                    docs.forEach { d ->
                        val login = d.getString("login") ?: return@forEach
                        val name = d.getString("name") ?: login
                        val existing = dao.findUser(login)
                        if (d.getBoolean("disabled") == true) {
                            if (existing != null && !existing.isAdmin) {
                                dao.deleteCompletedByUser(existing.id)
                                dao.deleteResultsByUser(existing.id)
                                dao.deleteNotesByUser(existing.id)
                                dao.deleteUser(existing.id)
                            }
                        } else if (existing == null) {
                            dao.insertUser(User(name = name, login = login, passwordHash = ""))
                        }
                    }
                }
            }
        }
    }

    /** Foydalanuvchini bloklaydi (Firebase akkauntini mijozdan o'chirib bo'lmaydi) va uning progress/natijalarini tozalaydi. */
    fun disableUserByLogin(login: String) {
        if (!enabled) return
        fs.collection("users").whereEqualTo("login", login).get()
            .addOnSuccessListener { q ->
                q.documents.forEach { d ->
                    d.reference.set(mapOf("disabled" to true), SetOptions.merge()).addOnFailureListener(onFail)
                    listOf("completed", "results").forEach { sub ->
                        d.reference.collection(sub).get().addOnSuccessListener { s ->
                            s.documents.chunked(400).forEach { part ->
                                val batch = fs.batch()
                                part.forEach { batch.delete(it.reference) }
                                batch.commit().addOnFailureListener(onFail)
                            }
                        }
                    }
                }
            }
            .addOnFailureListener(onFail)
    }

    /** Hamma foydalanuvchilarning topshirgan testlari soni (faqat admin). */
    suspend fun resultsCount(): Int? = try {
        fs.collectionGroup("results").count().get(AggregateSource.SERVER).await().count.toInt()
    } catch (e: Exception) { null }
}

// ---------------- Xaritalash ----------------
private fun Course.toMap(): Map<String, Any> = mapOf(
    "title" to title, "description" to description, "icon" to icon,
    "titleRu" to titleRu, "descriptionRu" to descriptionRu)

private fun Lesson.toMap(): Map<String, Any> = mapOf(
    "courseId" to courseId, "orderNo" to orderNo, "title" to title, "summary" to summary,
    "content" to content, "videoUrl" to videoUrl,
    "titleRu" to titleRu, "summaryRu" to summaryRu, "contentRu" to contentRu)

private fun Question.toMap(): Map<String, Any> = mapOf(
    "courseId" to courseId, "text" to text, "options" to options, "correctIndex" to correctIndex,
    "textRu" to textRu, "optionsRu" to optionsRu)

private fun DocumentSnapshot.toCourse(): Course? {
    val cid = id.toLongOrNull() ?: return null
    return Course(cid, getString("title") ?: "", getString("description") ?: "", getString("icon") ?: "",
        getString("titleRu") ?: "", getString("descriptionRu") ?: "")
}

private fun DocumentSnapshot.toLesson(): Lesson? {
    val lid = id.toLongOrNull() ?: return null
    return Lesson(lid, getLong("courseId") ?: return null, (getLong("orderNo") ?: 0L).toInt(),
        getString("title") ?: "", getString("summary") ?: "", getString("content") ?: "",
        getString("videoUrl") ?: "",
        getString("titleRu") ?: "", getString("summaryRu") ?: "", getString("contentRu") ?: "")
}

private fun DocumentSnapshot.toQuestion(): Question? {
    val qid = id.toLongOrNull() ?: return null
    return Question(qid, getLong("courseId") ?: return null, getString("text") ?: "",
        getString("options") ?: "", (getLong("correctIndex") ?: 0L).toInt(),
        getString("textRu") ?: "", getString("optionsRu") ?: "")
}

private fun Note.toMap(): Map<String, Any> = mapOf(
    "type" to type, "title" to title, "content" to content, "updatedAt" to updatedAt)
