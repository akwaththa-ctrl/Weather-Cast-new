package com.example.localization

enum class AppLanguage(val code: String, val nativeName: String) {
    ENGLISH("en", "English"),
    SINHALA("si", "සිංහල"),
    TAMIL("ta", "தமிழ்");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}
