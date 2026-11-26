package uz.eduplatform.app.data

object SeedData {

    const val ADMIN_LOGIN = "admin"
    const val ADMIN_PASSWORD = "admin123"   // Demo uchun. Real loyihada o'zgartiring!

    suspend fun seedIfEmpty(dao: AppDao) {
        dao.clearSearchLinks()   // eski YouTube qidiruv havolalarini tozalaydi
        // Ilovaga o'rnatilgan videolarni (res/raw/lesson_<id>.mp4) bo'sh darslarga ulaydi —
        // eski o'rnatilgan nusxalarda ham ishlaydi. Admin qo'ygan havolalarga tegmaydi.
        BUNDLED_LESSON_IDS.forEach { dao.setVideoIfBlank(it, "raw:lesson_$it") }
        if (dao.findUser(ADMIN_LOGIN) == null) {
            dao.insertUser(User(name = "Administrator", login = ADMIN_LOGIN,
                passwordHash = Security.hash(ADMIN_PASSWORD), isAdmin = true))
        }
        if (dao.courseCount() > 0) return
        dao.insertCourses(courses)
        dao.insertLessons(lessons)
        dao.insertQuestions(questions)
    }

    /** res/raw ichida lesson_<id>.mp4 (UZ) va lesson_<id>_ru.mp4 (RU) fayli bor darslar. */
    private val BUNDLED_LESSON_IDS = listOf(11L, 12L, 13L, 21L, 22L, 23L, 31L, 32L, 33L, 41L, 42L, 43L, 51L, 52L, 53L)

    private fun c(id: Long, t: String, d: String, icon: String, tRu: String, dRu: String) =
        Course(id, t, d, icon, tRu, dRu)

    private val courses = listOf(
        c(1, "Matematika asoslari", "Sonlar, kasrlar va oddiy tenglamalar bo'yicha boshlang'ich kurs.", "∑",
            "Основы математики", "Начальный курс: числа, дроби и простые уравнения."),
        c(2, "Kotlin dasturlash", "Android uchun asosiy til — Kotlin sintaksisi bilan tanishuv.", "</>",
            "Программирование на Kotlin", "Знакомство с синтаксисом Kotlin — основного языка для Android."),
        c(3, "Ingliz tili (boshlang'ich)", "Salomlashish, oddiy grammatika va kundalik so'zlar.", "Aa",
            "Английский язык (начальный)", "Приветствия, простая грамматика и повседневные слова."),
        c(4, "Fizika asoslari", "Harakat, kuch va energiya haqida boshlang'ich tushunchalar.", "⚛",
            "Основы физики", "Начальные понятия о движении, силе и энергии."),
        c(5, "Kimyo asoslari", "Atom, moddalar va kimyoviy reaksiyalar bilan tanishuv.", "⚗",
            "Основы химии", "Знакомство с атомом, веществами и химическими реакциями.")
    )

    private fun l(
        id: Long, course: Long, n: Int, video: String,
        t: String, s: String, body: String,
        tRu: String, sRu: String, bodyRu: String
    ) = Lesson(id, course, n, t, s, body, video.ifBlank { "raw:lesson_$id" }, tRu, sRu, bodyRu)

    // Video endi ilovaning o'zida (res/raw). Qidiruv/YouTube havolasi kerak emas, shuning uchun bo'sh.
    // O'zingizning videongizni Admin panel > Kurs > Dars orqali telefondan tanlab qo'shing.
    @Suppress("UNUSED_PARAMETER")
    private fun yt(q: String) = ""

    private val lessons = listOf(
        // ---------- 1. Matematika ----------
        l(11, 1, 1, yt("natural+sonlar"),
            "Natural sonlar", "Sanash uchun ishlatiladigan sonlar.",
            "Natural sonlar 1, 2, 3, ... ko'rinishida davom etadi. Ular bilan qo'shish, ayirish, ko'paytirish va bo'lish amallarini bajaramiz.\n\nTub son — faqat 1 ga va o'ziga bo'linadigan son. Eng kichik tub son 2 ga teng.",
            "Натуральные числа", "Числа, которые используются для счёта.",
            "Натуральные числа: 1, 2, 3, ... С ними выполняют сложение, вычитание, умножение и деление.\n\nПростое число делится только на 1 и на само себя. Наименьшее простое число — 2."),
        l(12, 1, 2, yt("oddiy+kasrlar"),
            "Oddiy kasrlar", "Butunning qismlarini ifodalash.",
            "Kasr suratdan va maxrajdan iborat. Maxrajlari bir xil kasrlar qo'shilganda suratlar qo'shiladi.\n\nMasalan: 1/4 + 1/4 = 2/4 = 1/2. Maxrajlar har xil bo'lsa, avval umumiy maxrajga keltiriladi.",
            "Обыкновенные дроби", "Части целого.",
            "Дробь состоит из числителя и знаменателя. При сложении дробей с одинаковым знаменателем числители складываются.\n\nНапример: 1/4 + 1/4 = 2/4 = 1/2. Если знаменатели разные, дроби сначала приводят к общему знаменателю."),
        l(13, 1, 3, yt("tenglamalar+yechish"),
            "Oddiy tenglamalar", "Noma'lum sonni topish.",
            "Tenglamada noma'lumni topish uchun ikkala tomonga bir xil amal qo'llanadi.\n\nx + 5 = 12 bo'lsa, ikkala tomondan 5 ayiramiz: x = 7. 3x = 18 bo'lsa, ikkala tomonni 3 ga bo'lamiz: x = 6.",
            "Простые уравнения", "Нахождение неизвестного числа.",
            "Чтобы найти неизвестное, к обеим частям уравнения применяют одно и то же действие.\n\nЕсли x + 5 = 12, вычитаем 5 из обеих частей: x = 7. Если 3x = 18, делим обе части на 3: x = 6."),

        // ---------- 2. Kotlin ----------
        l(21, 2, 1, yt("kotlin+variables"),
            "O'zgaruvchilar", "val va var kalit so'zlari.",
            "Kotlin'da o'zgarmas qiymat val bilan, o'zgaruvchan qiymat var bilan e'lon qilinadi.\n\nval name = \"Ali\"\nvar age = 20\nage = 21  // mumkin\n// name = \"Vali\"  // xato: val o'zgarmaydi",
            "Переменные", "Ключевые слова val и var.",
            "В Kotlin неизменяемое значение объявляется через val, изменяемое — через var.\n\nval name = \"Ali\"\nvar age = 20\nage = 21  // можно\n// name = \"Vali\"  // ошибка: val не меняется"),
        l(22, 2, 2, yt("kotlin+functions"),
            "Funksiyalar", "fun kalit so'zi bilan funksiya yozish.",
            "Funksiya fun kalit so'zi bilan e'lon qilinadi.\n\nfun sum(a: Int, b: Int): Int {\n    return a + b\n}\n\nQisqa shakli: fun sum(a: Int, b: Int) = a + b",
            "Функции", "Объявление функций с помощью fun.",
            "Функция объявляется с помощью ключевого слова fun.\n\nfun sum(a: Int, b: Int): Int {\n    return a + b\n}\n\nКороткая запись: fun sum(a: Int, b: Int) = a + b"),
        l(23, 2, 3, yt("kotlin+classes"),
            "Sinflar", "class va obyektlar.",
            "Sinf class kalit so'zi bilan e'lon qilinadi.\n\nclass Student(val name: String, var score: Int)\n\nval s = Student(\"Ali\", 90)\nprintln(s.name)",
            "Классы", "class и объекты.",
            "Класс объявляется с помощью class.\n\nclass Student(val name: String, var score: Int)\n\nval s = Student(\"Ali\", 90)\nprintln(s.name)"),

        // ---------- 3. Ingliz tili ----------
        l(31, 3, 1, yt("english+greetings"),
            "Salomlashish", "Hello, Hi va Good morning.",
            "Asosiy salomlashish iboralari: Hello — Salom, Good morning — Xayrli tong, Good evening — Xayrli kech, Goodbye — Xayr.\n\nTanishish: My name is Ali. Nice to meet you!",
            "Приветствия", "Hello, Hi и Good morning.",
            "Основные фразы приветствия: Hello — Привет, Good morning — Доброе утро, Good evening — Добрый вечер, Goodbye — До свидания.\n\nЗнакомство: My name is Ali. Nice to meet you!"),
        l(32, 3, 2, yt("present+simple"),
            "Present Simple", "Doimiy va takrorlanuvchi harakatlar.",
            "I, you, we, they bilan fe'l o'zgarmaydi: I work. He, she, it bilan fe'lga -s/-es qo'shiladi: She works, He goes.\n\nTo be fe'li: I am, you are, he/she/it is.",
            "Present Simple", "Постоянные и повторяющиеся действия.",
            "С I, you, we, they глагол не меняется: I work. С he, she, it к глаголу добавляется -s/-es: She works, He goes.\n\nГлагол to be: I am, you are, he/she/it is."),
        l(33, 3, 3, yt("english+basic+vocabulary"),
            "Kundalik so'zlar", "Eng ko'p ishlatiladigan so'zlar.",
            "book — kitob, water — suv, house — uy, friend — do'st, school — maktab, thank you — rahmat, please — iltimos.",
            "Повседневные слова", "Самые употребительные слова.",
            "book — книга, water — вода, house — дом, friend — друг, school — школа, thank you — спасибо, please — пожалуйста."),

        // ---------- 4. Fizika ----------
        l(41, 4, 1, yt("tezlik+fizika"),
            "Harakat va tezlik", "Tezlik formulasi.",
            "Tezlik jism bosib o'tgan yo'lning shu yo'lga ketgan vaqtga nisbatiga teng: v = s / t.\n\nMasalan, 100 m ni 10 s da bosib o'tgan odamning o'rtacha tezligi 10 m/s.",
            "Движение и скорость", "Формула скорости.",
            "Скорость равна отношению пройденного пути ко времени: v = s / t.\n\nНапример, человек, пробежавший 100 м за 10 с, имеет среднюю скорость 10 м/с."),
        l(42, 4, 2, yt("nyuton+qonunlari"),
            "Nyuton qonunlari", "Kuch va harakat.",
            "Birinchi qonun (inersiya): kuch ta'sir qilmasa, jism tinch turadi yoki to'g'ri chiziqli tekis harakat qiladi.\n\nIkkinchi qonun: F = m · a.\n\nUchinchi qonun: ta'sir kuchi aks ta'sir kuchiga teng va qarama-qarshi yo'nalgan. Kuch birligi — nyuton (N).",
            "Законы Ньютона", "Сила и движение.",
            "Первый закон (инерции): если силы не действуют, тело покоится или движется равномерно и прямолинейно.\n\nВторой закон: F = m · a.\n\nТретий закон: сила действия равна силе противодействия и направлена в противоположную сторону. Единица силы — ньютон (Н)."),
        l(43, 4, 3, yt("energiya+fizika"),
            "Energiya", "Kinetik va potensial energiya.",
            "Harakatlanayotgan jism kinetik energiyaga ega: E = m·v²/2. Balandda turgan jism potensial energiyaga ega: E = m·g·h.\n\nEnergiya yo'qolmaydi, faqat bir turdan boshqasiga o'tadi.",
            "Энергия", "Кинетическая и потенциальная энергия.",
            "Движущееся тело обладает кинетической энергией: E = m·v²/2. Тело, поднятое на высоту, обладает потенциальной энергией: E = m·g·h.\n\nЭнергия не исчезает, а лишь переходит из одного вида в другой."),

        // ---------- 5. Kimyo ----------
        l(51, 5, 1, yt("atom+tuzilishi"),
            "Atom tuzilishi", "Proton, neytron va elektron.",
            "Atom yadro va elektronlardan iborat. Yadroda protonlar (musbat zaryadli) va neytronlar (zaryadsiz) bor, elektronlar esa yadro atrofida harakatlanadi (manfiy zaryadli).",
            "Строение атома", "Протон, нейтрон и электрон.",
            "Атом состоит из ядра и электронов. В ядре находятся протоны (положительный заряд) и нейтроны (без заряда), а электроны (отрицательный заряд) движутся вокруг ядра."),
        l(52, 5, 2, yt("moddalar+aralashmalar"),
            "Moddalar va aralashmalar", "Sof modda va aralashma.",
            "Sof modda bir xil tarkibga ega (masalan, suv H₂O, osh tuzi NaCl). Aralashma esa bir nechta moddadan iborat (masalan, havo, tuzli suv).\n\nHavoning taxminan 78% ini azot tashkil qiladi.",
            "Вещества и смеси", "Чистое вещество и смесь.",
            "Чистое вещество имеет постоянный состав (например, вода H₂O, поваренная соль NaCl). Смесь состоит из нескольких веществ (например, воздух, солёная вода).\n\nОколо 78% воздуха составляет азот."),
        l(53, 5, 3, yt("kimyoviy+reaksiyalar"),
            "Kimyoviy reaksiyalar", "Moddalarning o'zgarishi.",
            "Kimyoviy reaksiyada bir moddalar boshqa moddalarga aylanadi. Masalan, vodorod kislorod bilan birikib suv hosil qiladi:\n\n2H₂ + O₂ → 2H₂O\n\nReaksiyada atomlar soni saqlanadi.",
            "Химические реакции", "Превращения веществ.",
            "В химической реакции одни вещества превращаются в другие. Например, водород соединяется с кислородом, образуя воду:\n\n2H₂ + O₂ → 2H₂O\n\nЧисло атомов в реакции сохраняется.")
    )

    /** uzOpts / ruOpts — "|" bilan ajratilgan variantlar. */
    private fun q(
        id: Long, course: Long, correct: Int,
        text: String, opts: String, textRu: String, optsRu: String
    ) = Question(id, course, text, opts, correct, textRu, optsRu)

    private val questions = listOf(
        // Matematika
        q(101, 1, 1, "12 + 15 nechaga teng?", "25|27|29|30", "Сколько будет 12 + 15?", "25|27|29|30"),
        q(102, 1, 1, "Eng kichik tub son qaysi?", "1|2|3|5", "Какое наименьшее простое число?", "1|2|3|5"),
        q(103, 1, 2, "1/2 + 1/4 nechaga teng?", "2/6|1/6|3/4|1", "Сколько будет 1/2 + 1/4?", "2/6|1/6|3/4|1"),
        q(104, 1, 1, "x + 5 = 12 tenglamada x nechaga teng?", "6|7|8|17", "Чему равен x в уравнении x + 5 = 12?", "6|7|8|17"),
        q(105, 1, 2, "3x = 18 tenglamada x nechaga teng?", "3|5|6|15", "Чему равен x в уравнении 3x = 18?", "3|5|6|15"),
        // Kotlin
        q(201, 2, 0, "Kotlin'da o'zgarmas qiymat qaysi kalit so'z bilan e'lon qilinadi?", "val|var|let|const var",
            "Каким ключевым словом в Kotlin объявляется неизменяемое значение?", "val|var|let|const var"),
        q(202, 2, 1, "Funksiya qaysi kalit so'z bilan e'lon qilinadi?", "func|fun|def|function",
            "Каким ключевым словом объявляется функция?", "func|fun|def|function"),
        q(203, 2, 2, "Qiymati keyin o'zgarishi mumkin bo'lgan o'zgaruvchi qaysi?", "val|final|var|static",
            "Какая переменная может менять значение позже?", "val|final|var|static"),
        q(204, 2, 3, "Kotlin tilini qaysi kompaniya yaratgan?", "Google|Oracle|Microsoft|JetBrains",
            "Какая компания создала язык Kotlin?", "Google|Oracle|Microsoft|JetBrains"),
        q(205, 2, 0, "Sinf qaysi kalit so'z bilan e'lon qilinadi?", "class|object|struct|type",
            "Каким ключевым словом объявляется класс?", "class|object|struct|type"),
        // Ingliz tili
        q(301, 3, 0, "\"Salom\" inglizcha qanday?", "Hello|Goodbye|Thanks|Please",
            "Как по-английски «Привет»?", "Hello|Goodbye|Thanks|Please"),
        q(302, 3, 2, "She ___ to school every day.", "go|going|goes|am go",
            "She ___ to school every day.", "go|going|goes|am go"),
        q(303, 3, 1, "\"Thank you\" nima degani?", "Kechirasiz|Rahmat|Xayr|Salom",
            "Что означает «Thank you»?", "Извините|Спасибо|До свидания|Привет"),
        q(304, 3, 3, "\"Book\" so'zining tarjimasi?", "Qalam|Daftar|Stol|Kitob",
            "Как переводится «Book»?", "Карандаш|Тетрадь|Стол|Книга"),
        q(305, 3, 1, "I ___ a student.", "is|am|are|be", "I ___ a student.", "is|am|are|be"),
        // Fizika
        q(401, 4, 1, "Tezlik formulasi qaysi?", "v = s · t|v = s / t|v = t / s|v = s + t",
            "Какая формула скорости?", "v = s · t|v = s / t|v = t / s|v = s + t"),
        q(402, 4, 2, "Kuchning SI birligi nima?", "Joul|Vatt|Nyuton|Paskal",
            "Какова единица силы в СИ?", "Джоуль|Ватт|Ньютон|Паскаль"),
        q(403, 4, 0, "Inersiya qonuni Nyutonning nechanchi qonuni?", "Birinchi|Ikkinchi|Uchinchi|To'rtinchi",
            "Каким по счёту законом Ньютона является закон инерции?", "Первый|Второй|Третий|Четвёртый"),
        q(404, 4, 1, "100 m ni 10 s da bosib o'tgan odamning o'rtacha tezligi qancha?", "5 m/s|10 m/s|20 m/s|100 m/s",
            "Какова средняя скорость человека, пробежавшего 100 м за 10 с?", "5 м/с|10 м/с|20 м/с|100 м/с"),
        q(405, 4, 1, "Yer yuzida erkin tushish tezlanishi taxminan qancha?", "1,6 m/s²|9,8 m/s²|20 m/s²|3,0 m/s²",
            "Чему примерно равно ускорение свободного падения на Земле?", "1,6 м/с²|9,8 м/с²|20 м/с²|3,0 м/с²"),
        // Kimyo
        q(501, 5, 1, "Suvning kimyoviy formulasi qaysi?", "CO₂|H₂O|NaCl|O₂",
            "Какова химическая формула воды?", "CO₂|H₂O|NaCl|O₂"),
        q(502, 5, 1, "Atom yadrosi qanday zarralardan iborat?", "Elektron va proton|Proton va neytron|Faqat neytron|Elektron va neytron",
            "Из каких частиц состоит ядро атома?", "Электрон и протон|Протон и нейтрон|Только нейтроны|Электрон и нейтрон"),
        q(503, 5, 2, "Osh tuzining formulasi qaysi?", "KCl|NaOH|NaCl|CaCO₃",
            "Какова формула поваренной соли?", "KCl|NaOH|NaCl|CaCO₃"),
        q(504, 5, 1, "Elektron qanday zaryadga ega?", "Musbat|Manfiy|Zaryadsiz|O'zgaruvchan",
            "Какой заряд имеет электрон?", "Положительный|Отрицательный|Нет заряда|Переменный"),
        q(505, 5, 1, "Havoning asosiy qismini qaysi gaz tashkil qiladi?", "Kislorod|Azot|Karbonat angidrid|Vodorod",
            "Какой газ составляет основную часть воздуха?", "Кислород|Азот|Углекислый газ|Водород")
    )
}
