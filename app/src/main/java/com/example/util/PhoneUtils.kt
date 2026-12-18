package com.example.util

import androidx.compose.runtime.Immutable

@Immutable
data class CountryCode(
    val iso: String,
    val name: String,
    val dialCode: String,
    val flagEmoji: String,
    val example: String
)

object PhoneUtils {

    val countries: List<CountryCode> = listOf(
        CountryCode("US", "United States", "+1", "🇺🇸", "415 555 0199"),
        CountryCode("GB", "United Kingdom", "+44", "🇬🇧", "7700 900123"),
        CountryCode("NG", "Nigeria", "+234", "🇳🇬", "803 123 4567"),
        CountryCode("CA", "Canada", "+1", "🇨🇦", "416 555 0142"),
        CountryCode("IN", "India", "+91", "🇮🇳", "98765 43210"),
        CountryCode("GH", "Ghana", "+233", "🇬🇭", "24 123 4567"),
        CountryCode("KE", "Kenya", "+254", "🇰🇪", "712 345678"),
        CountryCode("ZA", "South Africa", "+27", "🇿🇦", "82 123 4567"),
        CountryCode("DE", "Germany", "+49", "🇩🇪", "1512 3456789"),
        CountryCode("FR", "France", "+33", "🇫🇷", "6 12 34 56 78"),
        CountryCode("ES", "Spain", "+34", "🇪🇸", "612 345 678"),
        CountryCode("IT", "Italy", "+39", "🇮🇹", "312 345 6789"),
        CountryCode("NL", "Netherlands", "+31", "🇳🇱", "6 12345678"),
        CountryCode("PT", "Portugal", "+351", "🇵🇹", "912 345 678"),
        CountryCode("IE", "Ireland", "+353", "🇮🇪", "87 123 4567"),
        CountryCode("CH", "Switzerland", "+41", "🇨🇭", "78 123 45 67"),
        CountryCode("SE", "Sweden", "+46", "🇸🇪", "70 123 45 67"),
        CountryCode("NO", "Norway", "+47", "🇳🇴", "412 34 567"),
        CountryCode("PL", "Poland", "+48", "🇵🇱", "501 234 567"),
        CountryCode("AE", "United Arab Emirates", "+971", "🇦🇪", "50 123 4567"),
        CountryCode("SA", "Saudi Arabia", "+966", "🇸🇦", "50 123 4567"),
        CountryCode("EG", "Egypt", "+20", "🇪🇬", "10 1234 5678"),
        CountryCode("TR", "Turkey", "+90", "🇹🇷", "501 234 5678"),
        CountryCode("BR", "Brazil", "+55", "🇧🇷", "11 91234 5678"),
        CountryCode("MX", "Mexico", "+52", "🇲🇽", "55 1234 5678"),
        CountryCode("CO", "Colombia", "+57", "🇨🇴", "301 234 5678"),
        CountryCode("AR", "Argentina", "+54", "🇦🇷", "9 11 1234 5678"),
        CountryCode("AU", "Australia", "+61", "🇦🇺", "412 345 678"),
        CountryCode("NZ", "New Zealand", "+64", "🇳🇿", "21 123 4567"),
        CountryCode("JP", "Japan", "+81", "🇯🇵", "90 1234 5678"),
        CountryCode("KR", "South Korea", "+82", "🇰🇷", "10 1234 5678"),
        CountryCode("CN", "China", "+86", "🇨🇳", "138 0013 8000"),
        CountryCode("SG", "Singapore", "+65", "🇸🇬", "8123 4567"),
        CountryCode("PH", "Philippines", "+63", "🇵🇭", "917 123 4567"),
        CountryCode("ID", "Indonesia", "+62", "🇮🇩", "812 3456 7890"),
        CountryCode("PK", "Pakistan", "+92", "🇵🇰", "301 2345678"),
        CountryCode("BD", "Bangladesh", "+880", "🇧🇩", "1712 345678"),
        CountryCode("MY", "Malaysia", "+60", "🇲🇾", "12 345 6789"),
        CountryCode("TH", "Thailand", "+66", "🇹🇭", "81 234 5678"),
        CountryCode("VN", "Vietnam", "+84", "🇻🇳", "91 234 56 78"),
        CountryCode("UG", "Uganda", "+256", "🇺🇬", "712 345678"),
        CountryCode("TZ", "Tanzania", "+255", "🇹🇿", "712 345 678"),
        CountryCode("RW", "Rwanda", "+250", "🇷🇼", "788 123 456"),
        CountryCode("CM", "Cameroon", "+237", "🇨🇲", "6 71 23 45 67"),
        CountryCode("MA", "Morocco", "+212", "🇲🇦", "612 345678")
    )

    private val e164Regex = Regex("^\\+[1-9]\\d{6,14}$")

    fun defaultCountry(): CountryCode = countries.first()

    /**
     * Normalizes a dial code (e.g., "+234") and user-entered national number
     * (e.g., "0803 123 4567" or "803-123-4567") into strict E.164 ("+2348031234567").
     * Also handles users pasting a full "+..." number directly into the local input field.
     */
    fun normalizeE164(dialCode: String, rawNumber: String): String {
        val trimmed = rawNumber.trim()
        if (trimmed.startsWith("+")) {
            val allDigits = trimmed.filter { it.isDigit() }
            return if (allDigits.isEmpty()) "" else "+$allDigits"
        }
        val ccDigits = dialCode.filter { it.isDigit() }
        var nationalDigits = trimmed.filter { it.isDigit() }
        // Strip single leading national trunk prefix '0' when user enters e.g. +44 07700...
        if (nationalDigits.startsWith("0") && nationalDigits.length > 6) {
            nationalDigits = nationalDigits.dropWhile { it == '0' }
        }
        if (nationalDigits.isEmpty()) return ""
        return "+$ccDigits$nationalDigits"
    }

    fun isValidE164(e164: String?): Boolean {
        if (e164.isNullOrBlank()) return false
        return e164Regex.matches(e164)
    }

    /**
     * Deterministic Firestore document ID for O(1) exact phone lookup.
     * Matches rules regex ^[a-zA-Z0-9_\-]+$.
     */
    fun phoneDocId(e164: String): String {
        val digits = e164.filter { it.isDigit() }
        return "p_$digits"
    }

    /**
     * Splits an existing E.164 phone number into the best matching CountryCode and local digits.
     */
    fun splitE164(e164: String?): Pair<CountryCode, String> {
        if (e164.isNullOrBlank() || !e164.startsWith("+")) {
            return defaultCountry() to ""
        }
        // Match longest dial code first (e.g., +234 before +20 or +1)
        val matched = countries
            .sortedByDescending { it.dialCode.length }
            .firstOrNull { e164.startsWith(it.dialCode) }
        return if (matched != null) {
            matched to e164.removePrefix(matched.dialCode)
        } else {
            defaultCountry() to e164.removePrefix("+")
        }
    }

    /**
     * Formats an E.164 number for human-friendly display (e.g., "+234 803 123 4567").
     */
    fun formatPretty(e164: String?): String {
        if (e164.isNullOrBlank()) return ""
        if (!e164.startsWith("+")) return e164
        val (country, local) = splitE164(e164)
        if (!e164.startsWith(country.dialCode) || local.isEmpty()) return e164
        val grouped = when {
            local.length == 10 && country.dialCode == "+1" ->
                "(${local.substring(0, 3)}) ${local.substring(3, 6)}-${local.substring(6)}"
            local.length == 10 ->
                "${local.substring(0, 3)} ${local.substring(3, 6)} ${local.substring(6)}"
            local.length == 9 ->
                "${local.substring(0, 3)} ${local.substring(3, 6)} ${local.substring(6)}"
            local.length == 8 ->
                "${local.substring(0, 4)} ${local.substring(4)}"
            local.length > 6 ->
                local.chunked(3).joinToString(" ")
            else -> local
        }
        return "${country.dialCode} $grouped"
    }

    fun filterCountries(query: String): List<CountryCode> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return countries
        return countries.filter {
            it.name.lowercase().contains(q) ||
                it.iso.lowercase().contains(q) ||
                it.dialCode.contains(q)
        }
    }
}
