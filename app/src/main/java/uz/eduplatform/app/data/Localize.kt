package uz.eduplatform.app.data

private fun pick(lang: String, uz: String, ru: String) =
    if (lang == "ru" && ru.isNotBlank()) ru else uz

fun Course.nameL(lang: String) = pick(lang, title, titleRu)
fun Course.descL(lang: String) = pick(lang, description, descriptionRu)
fun Lesson.nameL(lang: String) = pick(lang, title, titleRu)
fun Lesson.sumL(lang: String) = pick(lang, summary, summaryRu)
fun Lesson.bodyL(lang: String) = pick(lang, content, contentRu)
fun Question.textL(lang: String) = pick(lang, text, textRu)
fun Question.optsL(lang: String): List<String> = pick(lang, options, optionsRu).split("|")
