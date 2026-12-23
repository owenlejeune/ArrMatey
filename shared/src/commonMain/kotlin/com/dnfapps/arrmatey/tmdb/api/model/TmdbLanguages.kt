package com.dnfapps.arrmatey.tmdb.api.model

data class TmdbLanguageItem(
    val code: String,
    val name: String,
)

object TmdbLanguages {
    val defaultList = listOf(
        TmdbLanguageItem("en-US", "English (US)"),
        TmdbLanguageItem("en-GB", "English (UK)"),
        TmdbLanguageItem("fr-FR", "French (France)"),
        TmdbLanguageItem("fr-CA", "French (Canada)"),
        TmdbLanguageItem("de-DE", "German (Germany)"),
        TmdbLanguageItem("es-ES", "Spanish (Spain)"),
        TmdbLanguageItem("es-MX", "Spanish (Mexico)"),
        TmdbLanguageItem("it-IT", "Italian (Italy)"),
        TmdbLanguageItem("pt-BR", "Portuguese (Brazil)"),
        TmdbLanguageItem("pt-PT", "Portuguese (Portugal)"),
        TmdbLanguageItem("nl-NL", "Dutch (Netherlands)"),
        TmdbLanguageItem("sv-SE", "Swedish (Sweden)"),
        TmdbLanguageItem("nb-NO", "Norwegian (Norway)"),
        TmdbLanguageItem("da-DK", "Danish (Denmark)"),
        TmdbLanguageItem("fi-FI", "Finnish (Finland)"),
        TmdbLanguageItem("pl-PL", "Polish (Poland)"),
        TmdbLanguageItem("ja-JP", "Japanese (Japan)"),
        TmdbLanguageItem("ko-KR", "Korean (South Korea)"),
        TmdbLanguageItem("zh-CN", "Chinese (Simplified)"),
        TmdbLanguageItem("zh-TW", "Chinese (Traditional)"),
        TmdbLanguageItem("hi-IN", "Hindi (India)"),
    )
}
