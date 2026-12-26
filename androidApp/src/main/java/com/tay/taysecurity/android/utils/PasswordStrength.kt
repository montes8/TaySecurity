package com.tay.taysecurity.android.utils

import kotlin.math.ln
import kotlin.math.pow

/**
 * Evaluador de fuerza de contraseñas basado en entropía (bits) y una estimación
 * del tiempo de crackeo offline por fuerza bruta.
 *
 * Es una heurística educativa para la app TaySecurity: NO almacena ni envía la
 * contraseña a ningún sitio, todo el cálculo es local.
 */
enum class PasswordStrengthLevel(val label: String) {
    VERY_WEAK("Muy débil"),
    WEAK("Débil"),
    FAIR("Aceptable"),
    STRONG("Fuerte"),
    VERY_STRONG("Muy fuerte")
}

data class PasswordStrengthResult(
    val level: PasswordStrengthLevel,
    val score: Int,            // 0..100 para la barra de progreso
    val entropyBits: Double,   // entropía estimada en bits
    val crackTimeText: String, // tiempo estimado de crackeo offline
    val description: String,   // explicación en lenguaje sencillo
    val suggestions: List<String>
)

object PasswordStrength {

    // Contraseñas más comunes (lista corta; en producción se cargaría un diccionario mayor).
    private val COMMON = setOf(
        "123456", "password", "123456789", "12345678", "12345", "qwerty",
        "111111", "123123", "abc123", "1234567", "contrasena", "contraseña",
        "admin", "iloveyou", "000000", "1234567890", "qwerty123", "1q2w3e",
        "password1", "123321", "654321", "666666", "123", "888888"
    )

    // Velocidad de ataque offline asumida (GPU moderna sobre hash rápido): 10.000 millones/seg.
    private const val GUESSES_PER_SECOND = 1e10

    fun evaluate(password: String): PasswordStrengthResult {
        if (password.isEmpty()) {
            return PasswordStrengthResult(
                level = PasswordStrengthLevel.VERY_WEAK,
                score = 0,
                entropyBits = 0.0,
                crackTimeText = "Instantáneo",
                description = "Escribe una contraseña arriba para analizarla.",
                suggestions = listOf("Introduce una contraseña para analizarla.")
            )
        }

        val hasLower = password.any { it in 'a'..'z' }
        val hasUpper = password.any { it in 'A'..'Z' }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        var pool = 0
        if (hasLower) pool += 26
        if (hasUpper) pool += 26
        if (hasDigit) pool += 10
        if (hasSymbol) pool += 33
        if (pool == 0) pool = 1

        val isCommon = password.lowercase() in COMMON

        // Entropía = longitud * log2(tamaño del alfabeto). Si es común, se penaliza a ~1 bit.
        val entropyBits = if (isCommon) 1.0 else password.length * (ln(pool.toDouble()) / ln(2.0))

        val crackTimeText = if (isCommon) {
            "Instantáneo (está en listas de contraseñas comunes)"
        } else {
            estimateCrackTime(entropyBits)
        }

        val level = when {
            isCommon || entropyBits < 28 -> PasswordStrengthLevel.VERY_WEAK
            entropyBits < 36 -> PasswordStrengthLevel.WEAK
            entropyBits < 60 -> PasswordStrengthLevel.FAIR
            entropyBits < 128 -> PasswordStrengthLevel.STRONG
            else -> PasswordStrengthLevel.VERY_STRONG
        }

        val score = (entropyBits / 128.0 * 100).toInt().coerceIn(if (password.isNotEmpty()) 3 else 0, 100)

        val description = when (level) {
            PasswordStrengthLevel.VERY_WEAK ->
                "Muy insegura. Un atacante la descifraría casi al instante. No la uses para nada importante."
            PasswordStrengthLevel.WEAK ->
                "Débil. Se puede adivinar con relativa facilidad. Mejórala antes de usarla."
            PasswordStrengthLevel.FAIR ->
                "Aceptable. Sirve para cuentas poco importantes, pero no para el banco o el correo."
            PasswordStrengthLevel.STRONG ->
                "Fuerte. Es difícil de descifrar. Buena opción para la mayoría de tus cuentas."
            PasswordStrengthLevel.VERY_STRONG ->
                "Excelente. Prácticamente imposible de adivinar. Ideal para cuentas importantes."
        }

        val suggestions = buildList {
            if (isCommon) add("Esta contraseña aparece en listas públicas: cámbiala ya.")
            if (password.length < 12) add("Usa al menos 12 caracteres (cuanto más larga, mejor).")
            if (!hasUpper) add("Añade letras mayúsculas.")
            if (!hasLower) add("Añade letras minúsculas.")
            if (!hasDigit) add("Añade números.")
            if (!hasSymbol) add("Añade símbolos (!, @, #, %, …).")
            if (isEmpty()) add("¡Buena contraseña! Considera un gestor de contraseñas para no reutilizarla.")
        }

        return PasswordStrengthResult(level, score, entropyBits, crackTimeText, description, suggestions)
    }

    private fun estimateCrackTime(entropyBits: Double): String {
        // En promedio se prueba la mitad del espacio de claves.
        val guesses = 2.0.pow(entropyBits) / 2.0
        val seconds = guesses / GUESSES_PER_SECOND
        return humanizeSeconds(seconds)
    }

    private fun humanizeSeconds(seconds: Double): String {
        if (seconds < 1) return "Instantáneo"
        val minute = 60.0
        val hour = minute * 60
        val day = hour * 24
        val year = day * 365.0
        val century = year * 100

        return when {
            seconds < minute -> "${seconds.toInt()} segundos"
            seconds < hour -> "${(seconds / minute).toInt()} minutos"
            seconds < day -> "${(seconds / hour).toInt()} horas"
            seconds < year -> "${(seconds / day).toInt()} días"
            seconds < century -> "${(seconds / year).toInt()} años"
            seconds < century * 1000 -> "Siglos"
            else -> "Prácticamente inviable"
        }
    }
}
