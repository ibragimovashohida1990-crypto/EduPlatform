# EduPlatform (Android, Kotlin + Jetpack Compose + Room)

## Ishga tushirish
1. Android Studio da `EduPlatform` papkasini oching (File > Open), Gradle sync tugashini kuting.
2. Run ▶ bosing.

## Funksiyalar
Kurslar (5 ta, UZ/RU), darslar, testlar, profil, Daftar (chiziqli varaq), AI ustoz (Groq), Admin panel.
Admin: login `admin`, parol `admin123` (SeedData.kt da o'zgartiring).

## Firebase
Batafsil: `FIREBASE_SETUP.md` (Auth + Firestore). `google-services.json` bo'lmasa ilova lokal rejimda ishlaydi.

## AI ustoz (Groq, tekin)
1. https://console.groq.com/keys da ro'yxatdan o'ting va "Create API Key" bosing (gsk_... kalit).
2. `local.properties` (EduPlatform ildizida) oxiriga qo'shing:
   GROQ_API_KEY=gsk_sizning_kalitingiz
   Model: standart openai/gpt-oss-20b (ishlamasa openai/gpt-oss-120b, llama-3.1-8b-instant avtomatik sinab ko'riladi).
   Boshqa model xohlasangiz: GROQ_MODEL=<Groq dagi model nomi>
3. File > Sync Project with Gradle Files, so'ng Run.
Kalit local.properties da bo'lmasa, AI ustoz > 🔑 tugmasi orqali ilovada ham kiritish mumkin.

## Video va qidiruv
- Video HECH QACHON YouTube/brauzerga o'tkazmaydi — hammasi ilova ichida ijro etiladi.
- Ilovaga 15 ta darsning videosi o'rnatilgan (`app/src/main/res/raw/lesson_<darsId>.mp4`, rus tili uchun `lesson_<darsId>_ru.mp4`). Internet kerak emas.
- O'z videongizni qo'shish: Admin panel > Kurslar > kurs > dars (✎) > "📁 Telefondan video tanlash".
  Video ilovaning ichki xotirasiga ko'chiriladi va offline ishlaydi.
- Video ostida ➖ ➕ (o'lchamni kichraytirish/kattalashtirish) va ⛶ To'liq ekran tugmalari bor; to'liq ekranda telefon gorizontal bo'ladi, ✕ bilan yopiladi.
- Qo'shimcha: https .mp4 havola yoki YouTube havolasi ham ishlaydi (ilova ichidagi pleyerda).
- Qidiruv: Kurslar bo'limida 🔍 tugmasi — kurs va darslarni nomi/matni bo'yicha qidiradi (UZ va RU).
