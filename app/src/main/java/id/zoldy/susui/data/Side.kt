package id.zoldy.susui.data

enum class Side(val label: String, val shortLabel: String, val badge: String) {
    LEFT("Sisi kiri", "Kiri", "K"),
    RIGHT("Sisi kanan", "Kanan", "R"),
    BOTH("Kedua sisi", "Keduanya", "K2");

    companion object {
        fun fromKey(key: String?): Side? = entries.firstOrNull { it.name == key }
    }
}
