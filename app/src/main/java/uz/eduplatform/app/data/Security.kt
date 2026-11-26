package uz.eduplatform.app.data

import java.security.MessageDigest

object Security {
    fun hash(password: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(("edu_salt_$password").toByteArray())
            .joinToString("") { "%02x".format(it) }
}
