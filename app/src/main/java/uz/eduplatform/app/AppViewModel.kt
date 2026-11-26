package uz.eduplatform.app

import android.app.Application
import android.content.Context
import android.util.Patterns
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.eduplatform.app.data.*
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val dao = db.dao()
    private val cloud = CloudSync(app, dao)
    private val prefs = app.getSharedPreferences("session", Context.MODE_PRIVATE)
    private val settings = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // ---------------- Sessiya ----------------
    private val _userId = MutableStateFlow(prefs.getLong("userId", -1L))
    val userId: StateFlow<Long> = _userId.asStateFlow()

    // ---------------- Til ----------------
    private val _lang = MutableStateFlow(settings.getString("lang", "uz") ?: "uz")
    val lang: StateFlow<String> = _lang.asStateFlow()
    fun setLang(code: String) {
        settings.edit().putString("lang", code).apply()
        _lang.value = code
    }
    private fun m(uz: String, ru: String) = if (_lang.value == "ru") ru else uz

    init {
        viewModelScope.launch {
            runCatching { SeedData.seedIfEmpty(dao) }
            cloud.start()
            if (cloud.enabled && cloud.auth.currentUser != null && _userId.value >= 0) onSessionReady()
        }
        // Firebase yoqilgan bo'lsa, Firebase sessiyasi bo'lmagan eski lokal sessiya bekor qilinadi
        if (cloud.enabled && cloud.auth.currentUser == null && _userId.value >= 0) setSession(-1L)
    }

    /** Firebase ulanganmi (google-services.json bor)? */
    val cloudEnabled: Boolean get() = cloud.enabled

    private fun <T> Flow<T>.keep(initial: T) =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val courses = dao.courses().keep(emptyList())
    val allLessons = dao.allLessons().keep(emptyList())
    val user = _userId.flatMapLatest { if (it < 0) flowOf(null) else dao.observeUser(it) }.keep(null)
    val completed = _userId.flatMapLatest { dao.completedIds(it) }.keep(emptyList())
    val results = _userId.flatMapLatest { dao.results(it) }.keep(emptyList())
    val notes = _userId.flatMapLatest { dao.notes(it) }.keep(emptyList())

    fun lessons(courseId: Long) = dao.lessons(courseId)
    suspend fun course(id: Long) = dao.course(id)
    suspend fun lesson(id: Long) = dao.lesson(id)
    suspend fun questions(courseId: Long) = dao.questions(courseId)

    private fun setSession(id: Long) {
        prefs.edit().putLong("userId", id).apply()
        _userId.value = id
    }

    private fun normalizeLogin(raw: String): String {
        val t = raw.trim().lowercase()
        return if (t.contains("@")) t else t.replace(" ", "").replace("-", "")
    }

    /** Xato bo'lsa xabar matnini, muvaffaqiyatli bo'lsa null qaytaradi. */
    suspend fun login(loginRaw: String, password: String): String? {
        val login = normalizeLogin(loginRaw)
        if (login.isEmpty() || password.isEmpty())
            return m("Barcha maydonlarni to'ldiring.", "Заполните все поля.")
        if (cloud.enabled) return firebaseLogin(login, password)
        return try {
            val u = dao.findUser(login) ?: return m("Bunday foydalanuvchi topilmadi.", "Пользователь не найден.")
            if (u.passwordHash != Security.hash(password)) return m("Parol noto'g'ri.", "Неверный пароль.")
            setSession(u.id)
            null
        } catch (e: Exception) {
            m("Kutilmagan xatolik yuz berdi. Qayta urinib ko'ring.", "Произошла непредвиденная ошибка. Попробуйте ещё раз.")
        }
    }

    suspend fun register(name: String, loginRaw: String, password: String): String? {
        val login = normalizeLogin(loginRaw)
        if (name.trim().length < 2)
            return m("Ism kamida 2 ta belgidan iborat bo'lsin.", "Имя должно содержать не менее 2 символов.")
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(login).matches()
        val isPhone = Regex("^\\+?[0-9]{9,13}$").matches(login)
        if (!isEmail && !isPhone)
            return m("To'g'ri elektron pochta yoki telefon raqamini kiriting.", "Введите корректный email или номер телефона.")
        if (password.length < 6)
            return m("Parol kamida 6 ta belgidan iborat bo'lsin.", "Пароль должен содержать не менее 6 символов.")
        if (cloud.enabled) return firebaseRegister(name.trim(), login, password)
        return try {
            val id = dao.insertUser(User(name = name.trim(), login = login, passwordHash = Security.hash(password)))
            if (id == -1L) return m("Bu pochta/telefon allaqachon ro'yxatdan o'tgan.", "Этот email/телефон уже зарегистрирован.")
            setSession(id)
            null
        } catch (e: Exception) {
            m("Ro'yxatdan o'tishda xatolik yuz berdi.", "Ошибка при регистрации.")
        }
    }

    // ---------------- Firebase Auth ----------------
    /** Telefon raqamlari ham Firebase email/parol bilan ishlashi uchun soxta email: 998901234567@phone.eduplatform.app */
    private fun toEmail(login: String) =
        if (login.contains("@")) login else login.trimStart('+') + "@phone.eduplatform.app"

    /** Kirgandan keyin: progress/natija/daftarni bulut bilan ulaydi; adminlik belgisini yangilaydi; admin bo'lsa foydalanuvchilar ro'yxatini ulaydi. */
    private fun onSessionReady() {
        val fu = cloud.auth.currentUser ?: return
        val localId = _userId.value
        if (localId < 0) return
        cloud.startUserSync(fu.uid, localId)
        viewModelScope.launch {
            val isAdm = cloud.isAdmin(fu.uid)
            runCatching { dao.setAdmin(localId, isAdm) }
            if (isAdm) cloud.startAdminSync()
        }
    }

    private fun firebaseError(e: Exception, register: Boolean): String = when (e) {
        is FirebaseNetworkException -> m("Internetga ulanib bo'lmadi. Tarmoqni tekshiring.", "Нет подключения к интернету. Проверьте сеть.")
        is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException ->
            if (register) m("To'g'ri elektron pochta yoki telefon raqamini kiriting.", "Введите корректный email или номер телефона.")
            else m("Login yoki parol noto'g'ri.", "Неверный логин или пароль.")
        is FirebaseAuthUserCollisionException -> m("Bu pochta/telefon allaqachon ro'yxatdan o'tgan.", "Этот email/телефон уже зарегистрирован.")
        is FirebaseAuthWeakPasswordException -> m("Parol juda oddiy. Kuchliroq parol tanlang.", "Слишком простой пароль.")
        else -> m("Xatolik: ${e.message ?: ""}".take(200), "Ошибка: ${e.message ?: ""}".take(200))
    }

    private suspend fun firebaseLogin(login: String, password: String): String? { return  try {
        val fu = cloud.auth.signInWithEmailAndPassword(toEmail(login), password).await().user
            ?: return m("Kirib bo'lmadi.", "Не удалось войти.")
        if (cloud.isDisabled(fu.uid)) {
            cloud.auth.signOut()
            return m("Bu akkaunt administrator tomonidan o'chirilgan.", "Этот аккаунт удалён администратором.")
        }
        val isAdm = cloud.isAdmin(fu.uid)
        cloud.saveProfile(fu.uid, fu.displayName?.takeIf { it.isNotBlank() } ?: login, login)
        val existing = dao.findUser(login)
        val localId: Long = if (existing == null) {
            dao.insertUser(User(name = fu.displayName?.takeIf { it.isNotBlank() } ?: login,
                login = login, passwordHash = "", isAdmin = isAdm))
        } else {
            if (existing.isAdmin != isAdm) dao.setAdmin(existing.id, isAdm)
            existing.id
        }
        setSession(localId)
        onSessionReady()
        null
    } catch (e: Exception) { firebaseError(e, false) } }

    private suspend fun firebaseRegister(name: String, login: String, password: String): String? = try {
        val fu = cloud.auth.createUserWithEmailAndPassword(toEmail(login), password).await().user
            ?: return m("Ro'yxatdan o'tishda xatolik yuz berdi.", "Ошибка при регистрации.")
        fu.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
        cloud.saveProfile(fu.uid, name, login)
        val existing = dao.findUser(login)
        val localId: Long = existing?.id ?: dao.insertUser(User(name = name, login = login, passwordHash = ""))
        setSession(localId)
        onSessionReady()
        null
    } catch (e: Exception) { firebaseError(e, true) }

    fun logout() {
        if (cloud.enabled) { cloud.stopUserSync(); cloud.auth.signOut() }
        prefs.edit().remove("userId").apply()
        _userId.value = -1L
        _chat.value = emptyList()
    }

    fun completeLesson(lesson: Lesson) = viewModelScope.launch {
        val uid = _userId.value
        if (uid >= 0) {
            val c = CompletedLesson(uid, lesson.id, lesson.courseId)
            dao.markCompleted(c)
            cloud.pushCompleted(c)
        }
    }

    fun saveResult(courseId: Long, score: Int, total: Int) = viewModelScope.launch {
        val uid = _userId.value
        if (uid >= 0) {
            val r = TestResult(userId = uid, courseId = courseId,
                score = score, total = total, date = System.currentTimeMillis())
            dao.insertResult(r)
            cloud.pushResult(r)
        }
    }

    // ---------------- Daftar ----------------
    suspend fun note(id: Long) = dao.note(id)

    fun saveNote(note: Note) = viewModelScope.launch {
        val uid = _userId.value
        if (uid >= 0) {
            val n = note.copy(userId = uid)
            dao.upsertNote(n)
            cloud.pushNote(n)
        }
    }

    fun quickNote(type: String, title: String, content: String) {
        val now = System.currentTimeMillis()
        saveNote(Note(userId = _userId.value, type = type, title = title.take(60),
            content = content, createdAt = now, updatedAt = now))
    }

    fun deleteNote(id: Long) = viewModelScope.launch {
        val n = dao.note(id)
        dao.deleteNote(id)
        n?.let { cloud.deleteNote(it.createdAt) }
    }

    // ---------------- AI ustoz ----------------
    private val _chat = MutableStateFlow<List<ChatMsg>>(emptyList())
    val chat: StateFlow<List<ChatMsg>> = _chat.asStateFlow()
    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    /** local.properties dagi kalit: avval Gemini (tekin), keyin Anthropic. */
    private fun builtInKey(): String = BuildConfig.GROQ_API_KEY

    private val _apiKey = MutableStateFlow(
        (settings.getString("apiKey", "") ?: "").ifBlank { builtInKey() })
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    /** Server (proxy) yoki o'rnatilgan kalit bo'lsa, foydalanuvchidan hech narsa so'ralmaydi. */
    val aiBuiltIn: Boolean =
        builtInKey().isNotBlank()

    fun setApiKey(key: String) {
        val k = key.trim()
        settings.edit().putString("apiKey", k).apply()
        _apiKey.value = k.ifBlank { builtInKey() }
    }

    fun clearChat() { _chat.value = emptyList() }

    private fun systemPrompt(): String {
        val ru = _lang.value == "ru"
        val titles = courses.value.joinToString(", ") { it.nameL(_lang.value) }
        val name = user.value?.name ?: ""
        return if (ru)
            "Ты — дружелюбный ИИ-репетитор в мобильном приложении EduPlatform. Ученика зовут $name. " +
            "Отвечай на русском языке, кратко и понятно, объясняй по шагам, приводи простые примеры и в конце иногда задавай проверочный вопрос. " +
            "Доступные курсы: $titles. Если вопрос не относится к учёбе, мягко верни разговор к обучению. " +
            "Не используй Markdown-разметку (звёздочки, решётки), пиши обычным текстом."
        else
            "Sen EduPlatform mobil ilovasidagi samimiy AI ustozsan. O'quvchining ismi: $name. " +
            "O'zbek tilida, qisqa va tushunarli javob ber, bosqichma-bosqich tushuntir, oddiy misollar keltir va ba'zan oxirida tekshiruvchi savol ber. " +
            "Mavjud kurslar: $titles. Savol o'qishga aloqador bo'lmasa, suhbatni muloyimlik bilan o'qishga qaytar. " +
            "Markdown belgilarini (yulduzcha, panjara) ishlatma, oddiy matn bilan yoz."
    }

    fun sendToAi(text: String) {
        val t = text.trim()
        if (t.isEmpty() || _aiLoading.value) return
        _chat.value = _chat.value + ChatMsg("user", t)
        val key = _apiKey.value
        if (key.isBlank()) {
            _chat.value = _chat.value + ChatMsg("assistant",
                m("API kalit kiritilmagan. Yuqoridagi 🔑 tugmasi orqali kalitni kiriting.",
                    "API-ключ не указан. Введите ключ через кнопку 🔑 вверху."), true)
            return
        }
        _aiLoading.value = true
        viewModelScope.launch {
            try {
                val reply = AiTutor.ask(key, systemPrompt(), _chat.value)
                _chat.value = _chat.value + ChatMsg("assistant",
                    reply.ifBlank { m("Javob bo'sh keldi. Qayta urinib ko'ring.", "Пустой ответ. Попробуйте ещё раз.") })
            } catch (e: AiException) {
                val msg = when (e.code) {
                    401 -> m("API kalit noto'g'ri yoki eskirgan.", "API-ключ недействителен.")
                    403 -> m("Bu kalit uchun ruxsat yo'q yoki hudud qo'llab-quvvatlanmaydi.", "Нет доступа для этого ключа или регион не поддерживается.")
                    -1 -> m("AI serverlariga ulanib bo'lmadi. Internet yoki tarmoq (provayder) bu saytlarni to'sayotgan bo'lishi mumkin.",
                        "Не удалось подключиться к серверам ИИ. Проверьте интернет: возможно, сеть блокирует эти сайты.")
                    404 -> m("AI modeli topilmadi. local.properties dagi GROQ_MODEL nomini tekshiring.", "Модель ИИ не найдена. Проверьте GROQ_MODEL в local.properties.")
                    429 -> m("So'rovlar juda ko'p. Birozdan keyin urinib ko'ring.", "Слишком много запросов. Попробуйте позже.")
                    529, 500, 502, 503, 504 -> m("AI serveri band. Bir necha soniyadan keyin qayta yozing.",
                        "Сервер ИИ перегружен. Повторите через несколько секунд.")
                    else -> m("Xatolik (${e.code}): ${e.message}", "Ошибка (${e.code}): ${e.message}")
                }
                _chat.value = _chat.value + ChatMsg("assistant", msg + "\n\n" + (e.message ?: "").take(300), true)
            } catch (e: IOException) {
                _chat.value = _chat.value + ChatMsg("assistant",
                    m("Internetga ulanib bo'lmadi. Tarmoqni tekshiring.", "Нет подключения к интернету. Проверьте сеть.") + "\n\n" + (e.message ?: "").take(200), true)
            } catch (e: Exception) {
                _chat.value = _chat.value + ChatMsg("assistant",
                    m("Kutilmagan xatolik yuz berdi.", "Произошла непредвиденная ошибка."), true)
            } finally {
                _aiLoading.value = false
            }
        }
    }

    // ---------------- Admin ----------------
    val allUsers = dao.allUsers().keep(emptyList())
    val statUsers = dao.userCount().keep(0)
    val statCourses = dao.courseCountFlow().keep(0)
    val statLessons = dao.lessonCount().keep(0)
    val statQuestions = dao.questionCount().keep(0)
    private val _cloudResults = MutableStateFlow<Int?>(null)
    val statResults = combine(dao.resultCount(), _cloudResults) { local, cloudCount -> cloudCount ?: local }.keep(0)

    /** Admin uchun: hamma foydalanuvchilarning test natijalari sonini bulutdan oladi. */
    fun refreshCloudStats() {
        if (!cloud.enabled || user.value?.isAdmin != true) return
        viewModelScope.launch { _cloudResults.value = cloud.resultsCount() }
    }

    fun adminQuestions(courseId: Long) = dao.observeQuestions(courseId)

    private fun admin(block: suspend () -> Unit) {
        if (user.value?.isAdmin != true) return
        viewModelScope.launch { block() }
    }

    fun adminSaveCourse(c: Course) = admin { dao.upsertCourse(c); cloud.pushCourse(c) }
    fun adminSaveLesson(l: Lesson) = admin { dao.upsertLesson(l); cloud.pushLesson(l) }
    fun adminSaveQuestion(q: Question) = admin { dao.upsertQuestion(q); cloud.pushQuestion(q) }
    fun adminDeleteQuestion(id: Long) = admin { dao.deleteQuestion(id); cloud.deleteQuestion(id) }

    fun adminDeleteLesson(id: Long) = admin {
        db.withTransaction {
            dao.deleteCompletedByLesson(id)
            dao.deleteLesson(id)
        }
        cloud.deleteLesson(id)
    }

    /** Telefondagi barcha kurs/dars/savollarni Firebase'ga yuklaydi. onDone(xabar). */
    fun adminPushAllToCloud(onDone: (String) -> Unit) = admin {
        val msg = try {
            if (!cloud.enabled) m("Firebase ulanmagan (google-services.json yo'q).", "Firebase не подключён (нет google-services.json).")
            else { val n = cloud.pushAll(); m("Firebase'ga yuklandi: $n ta yozuv.", "Загружено в Firebase: $n записей.") }
        } catch (e: Exception) {
            m("Yuklab bo'lmadi: ${e.message ?: ""}", "Не удалось загрузить: ${e.message ?: ""}")
        }
        onDone(msg)
    }

    fun adminDeleteCourse(id: Long) = admin {
        val lessonIds = dao.lessonIdsOfCourse(id)
        val questionIds = dao.questionIdsOfCourse(id)
        cloud.deleteCourse(id, lessonIds, questionIds)
        db.withTransaction {
            dao.deleteQuestionsByCourse(id)
            dao.deleteLessonsByCourse(id)
            dao.deleteCompletedByCourse(id)
            dao.deleteResultsByCourse(id)
            dao.deleteCourse(id)
        }
    }

    fun adminDeleteUser(u: User) = admin {
        if (u.isAdmin) return@admin
        db.withTransaction {
            dao.deleteCompletedByUser(u.id)
            dao.deleteResultsByUser(u.id)
            dao.deleteNotesByUser(u.id)
            dao.deleteUser(u.id)
        }
        cloud.disableUserByLogin(u.login)
    }
}
