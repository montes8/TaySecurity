package com.tay.taysecurity.android.utils

/**
 * Traduce el tipo de cifrado de una red Wi-Fi a una valoración sencilla
 * (Buena / Media / Mala) con una descripción entendible por cualquiera.
 */
enum class WifiSecurityRating(val label: String, val colorHex: Long) {
    GOOD("Buena", 0xFF00E676),
    MEDIUM("Media", 0xFFFFC107),
    BAD("Mala", 0xFFD32F2F),
    UNKNOWN("Desconocida", 0xFF9E9E9E)
}

data class WifiSecurityVerdict(
    val rating: WifiSecurityRating,
    val description: String
)

object WifiSecurity {

    fun rate(securityType: String): WifiSecurityVerdict {
        return when (securityType.uppercase()) {
            "WPA3" -> WifiSecurityVerdict(
                WifiSecurityRating.GOOD,
                "Es el cifrado más seguro que existe hoy. Tu conexión está muy bien protegida."
            )
            "WPA2", "WPA2/WPA3" -> WifiSecurityVerdict(
                WifiSecurityRating.GOOD,
                "Cifrado seguro y estándar actual. Adecuado para el uso diario."
            )
            "WPA" -> WifiSecurityVerdict(
                WifiSecurityRating.MEDIUM,
                "Cifrado antiguo con debilidades conocidas. Conviene actualizar el router a WPA2 o WPA3."
            )
            "WEP" -> WifiSecurityVerdict(
                WifiSecurityRating.BAD,
                "Cifrado obsoleto: se puede romper en pocos minutos. No deberías usar esta red."
            )
            "RED ABIERTA" -> WifiSecurityVerdict(
                WifiSecurityRating.BAD,
                "Red sin contraseña: cualquiera cerca puede ver lo que haces. Evítala o usa una VPN."
            )
            else -> WifiSecurityVerdict(
                WifiSecurityRating.UNKNOWN,
                "No se ha podido determinar el nivel de cifrado de esta red."
            )
        }
    }
}
