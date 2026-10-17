package com.tay.taysecurity.android.ui.scan

object MacVendorLookup {
    private val ouiMap = mapOf(
        // Apple
        "AC:DE:48" to "Apple",
        "CC:2D:E0" to "Apple",
        "E4:58:E7" to "Samsung",
        "28:6D:CD" to "Apple",
        "00:1C:B3" to "Apple",
        "3C:07:54" to "Apple",
        "60:33:4B" to "Apple",
        // Samsung
        "38:00:25" to "Samsung",
        "50:01:BB" to "Samsung",
        "88:36:6C" to "Samsung",
        "CC:F8:93" to "Samsung",
        "00:12:FB" to "Samsung",
        // Xiaomi / Redmi
        "64:09:80" to "Xiaomi",
        "00:EC:0A" to "Xiaomi",
        "28:6C:07" to "Xiaomi",
        "7C:1D:D9" to "Xiaomi",
        "F4:F5:D8" to "Xiaomi",
        "34:80:B3" to "Xiaomi",
        // Motorola / Lenovo
        "00:04:56" to "Motorola",
        "38:2C:4A" to "Motorola",
        "68:A8:6D" to "Motorola",
        // Huawei
        "00:E0:FC" to "Huawei",
        "48:6F:95" to "Huawei",
        "88:83:22" to "Huawei",
        "00:18:82" to "Huawei",
        // Google / Pixel
        "F8:8F:CA" to "Google",
        "3C:5A:B4" to "Google",
        "D8:6C:6E" to "Google",
        // TP-Link
        "50:C7:BF" to "TP-Link",
        "68:FF:7B" to "TP-Link",
        "AC:84:C6" to "TP-Link",
        // Intel
        "00:1B:21" to "Intel",
        "34:13:E8" to "Intel",
        // Realtek
        "00:E0:4C" to "Realtek"
    )

    fun getBrandFromNameOrType(hostName: String, deviceType: String): String? {
        val text = "$hostName $deviceType".lowercase()
        return when {
            text.contains("iphone") || text.contains("ipad") || text.contains("apple") || text.contains("macbook") -> "Apple"
            text.contains("galaxy") || text.contains("samsung") -> "Samsung"
            text.contains("xiaomi") || text.contains("redmi") || text.contains("poco") -> "Xiaomi"
            text.contains("moto") || text.contains("motorola") -> "Motorola"
            text.contains("huawei") || text.contains("honor") -> "Huawei"
            text.contains("pixel") -> "Google Pixel"
            text.contains("lg") -> "LG"
            text.contains("sony") -> "Sony"
            text.contains("oneplus") -> "OnePlus"
            text.contains("oppo") -> "OPPO"
            text.contains("vivo") -> "Vivo"
            text.contains("realme") -> "Realme"
            else -> null
        }
    }
}
