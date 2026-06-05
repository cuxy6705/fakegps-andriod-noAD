package com.example.myapplication.domain

object SharedLocationText {
    private val urlRegex = Regex("""https?://\S+""")

    fun from(title: CharSequence?, text: CharSequence?): String {
        return listOfNotNull(title?.toString(), text?.toString())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(separator = "\n")
    }

    fun firstUrl(text: String): String? {
        return urlRegex.find(text)?.value?.trimEnd('.', ',', ')', ']', '}')
    }

    fun firstAddressQuery(text: String): String? {
        return text
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("http://") && !it.startsWith("https://") }
    }
}
