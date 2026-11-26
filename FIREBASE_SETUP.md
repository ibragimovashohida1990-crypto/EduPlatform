# Firebase ulash (Auth + Firestore, Storage kerak emas)

Ilova `app/google-services.json` bo'lmasa ham ishlaydi (avvalgidek faqat telefon ichida). Fayl qo'yilganda Firebase avtomatik yoqiladi.

## 1. Loyiha va ilova
1. https://console.firebase.google.com → **Add project** (Analytics shart emas).
2. Loyiha bosh sahifasida **Android** belgisi → paket nomi: `uz.eduplatform.app` → **Register app**.
3. `google-services.json` ni yuklab, `EduPlatform/app/` papkasiga qo'ying (`app/build.gradle.kts` bilan bir joy).
4. Android Studio: **File → Sync Project with Gradle Files**.

## 2. Authentication
**Build → Authentication → Get started → Sign-in method → Email/Password → Enable.**
(Telefon raqami bilan ro'yxatdan o'tganlar uchun ilova ichkarida `998...@phone.eduplatform.app` ko'rinishidagi email yaratadi, SMS kerak emas.)

## 3. Firestore
1. **Build → Firestore Database → Create database** (joylashuv: eng yaqini, masalan `eur3`; **Production mode**).
2. **Rules** tabiga `firestore.rules` faylining mazmunini qo'yib **Publish** bosing.

## 4. O'zingizni admin qiling
1. Ilovada **Ro'yxatdan o'tish** orqali oddiy akkaunt yarating (eski `admin / admin123` Firebase yoqilganda ishlamaydi).
2. Konsolda **Authentication → Users** dan o'z **User UID** ingizni nusxalang.
3. **Firestore Database → Start collection** → ID: `admins` → Document ID: *sizning UID* → istalgan bitta maydon (masalan `role` = `admin`) → Save.
4. Ilovada chiqib qayta kiring → Profil → **Admin panel**.

## 5. Bulutni to'ldirish
Admin panel bosh ekranida **☁ Ma'lumotlarni Firebase'ga yuklash** tugmasini bosing — telefondagi barcha kurs/dars/savollar Firestore'ga ketadi. Shundan keyin:
- admin tahrirlagan har narsa hamma telefonda yangilanadi (offline bo'lsa ham oxirgi nusxa saqlanadi);
- yangi o'rnatilgan ilova ham kontentni bulutdan oladi.

## Videolar
Storage ishlatilmaydi. Dars oynasida video maydoniga `https://...mp4` yoki YouTube havolasini qo'ying — ilova ichida ijro etiladi.
Eslatma: "📁 Telefondan video tanlash" faqat shu telefonda saqlanadi, boshqa qurilmalarga bormaydi. Hamma uchun video kerak bo'lsa, havola ishlating.

## Nima bulutda saqlanadi
| Ma'lumot | Firestore joyi |
|---|---|
| Kurslar, darslar, savollar | `courses`, `lessons`, `questions` |
| Foydalanuvchi profili | `users/{uid}` |
| Tugatilgan darslar | `users/{uid}/completed` |
| Test natijalari | `users/{uid}/results` |
| Daftar yozuvlari | `users/{uid}/notes` (faqat egasi o'qiy oladi) |
| Adminlar | `admins/{uid}` (faqat konsoldan qo'lda) |

Ilova hamma narsani telefon ichida ham saqlaydi (offline ishlaydi) va internet bo'lganda bulut bilan tenglashtiradi.
Eski (Firebase'dan oldingi) telefon ma'lumotlari akkauntga birinchi kirishda bir marta bulutga yuklanadi.

## Admin: foydalanuvchini o'chirish
Firebase akkauntini ilovadan o'chirib bo'lmaydi (buning uchun server/Cloud Functions kerak). Shuning uchun admin "o'chirsa" akkaunt **bloklanadi**
(`users/{uid}.disabled = true`): u endi kira olmaydi, progress va natijalari tozalanadi, ro'yxatdan yo'qoladi.
To'liq o'chirish kerak bo'lsa — Firebase konsoli → Authentication → Users.
