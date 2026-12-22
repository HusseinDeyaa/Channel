package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Locale

data class CategoryVisual(
    val arabicName: String,
    val englishName: String,
    val icon: ImageVector,
    val accent: Color,
)

object CategoryLocalization {
    const val UNCATEGORIZED_KEY = "uncategorized"
    const val ADULT_KEY = "xxx"

    private val map: Map<String, CategoryVisual> = mapOf(
        "general" to CategoryVisual("عامة", "General", Icons.Rounded.Tv, Color(0xFF38BDF8)),
        "sports" to CategoryVisual("رياضة", "Sports", Icons.Rounded.SportsSoccer, Color(0xFF10B981)),
        "entertainment" to CategoryVisual("ترفيه", "Entertainment", Icons.Rounded.Weekend, Color(0xFFA855F7)),
        "news" to CategoryVisual("أخبار", "News", Icons.Rounded.Newspaper, Color(0xFFEF4444)),
        "religious" to CategoryVisual("دينية", "Religious", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF14B8A6)),
        "music" to CategoryVisual("موسيقى", "Music", Icons.Rounded.MusicNote, Color(0xFFEC4899)),
        "movies" to CategoryVisual("أفلام", "Movies", Icons.Rounded.Movie, Color(0xFFF59E0B)),
        "kids" to CategoryVisual("أطفال", "Kids", Icons.Rounded.ChildCare, Color(0xFFFB923C)),
        "series" to CategoryVisual("مسلسلات", "Series", Icons.Rounded.LiveTv, Color(0xFF6366F1)),
        "education" to CategoryVisual("تعليم", "Education", Icons.Rounded.School, Color(0xFF0EA5E9)),
        "legislative" to CategoryVisual("برلمانية وتشريعية", "Legislative", Icons.Rounded.Gavel, Color(0xFF64748B)),
        "culture" to CategoryVisual("ثقافة", "Culture", Icons.Rounded.HistoryEdu, Color(0xFFD97706)),
        "documentary" to CategoryVisual("وثائقية", "Documentary", Icons.Rounded.Videocam, Color(0xFF22C55E)),
        "lifestyle" to CategoryVisual("أسلوب حياة", "Lifestyle", Icons.Rounded.Style, Color(0xFFF43F5E)),
        "shop" to CategoryVisual("تسوق", "Shop", Icons.Rounded.ShoppingBag, Color(0xFFEAB308)),
        "animation" to CategoryVisual("أنيميشن وكرتون", "Animation", Icons.Rounded.Animation, Color(0xFF34D399)),
        "comedy" to CategoryVisual("كوميديا", "Comedy", Icons.Rounded.SentimentVerySatisfied, Color(0xFFFACC15)),
        "business" to CategoryVisual("أعمال واقتصاد", "Business", Icons.Rounded.BusinessCenter, Color(0xFF0284C7)),
        "travel" to CategoryVisual("سفر وسياحة", "Travel", Icons.Rounded.Flight, Color(0xFF06B6D4)),
        "classic" to CategoryVisual("كلاسيكية", "Classic", Icons.Rounded.TheaterComedy, Color(0xFFC084FC)),
        "outdoor" to CategoryVisual("طبيعة ومغامرات", "Outdoor", Icons.Rounded.Explore, Color(0xFF4ADE80)),
        "family" to CategoryVisual("عائلية", "Family", Icons.Rounded.FamilyRestroom, Color(0xFF3B82F6)),
        "cooking" to CategoryVisual("طبخ ومأكولات", "Cooking", Icons.Rounded.Restaurant, Color(0xFFFB7185)),
        "science" to CategoryVisual("علوم", "Science", Icons.Rounded.Science, Color(0xFF818CF8)),
        "auto" to CategoryVisual("سيارات", "Auto", Icons.Rounded.DirectionsCar, Color(0xFF94A3B8)),
        "public" to CategoryVisual("حكومية وعامة", "Public", Icons.Rounded.AccountBalance, Color(0xFF60A5FA)),
        "relax" to CategoryVisual("استرخاء", "Relax", Icons.Rounded.Spa, Color(0xFF2DD4BF)),
        "weather" to CategoryVisual("طقس", "Weather", Icons.Rounded.WbSunny, Color(0xFFFBBF24)),
        "interactive" to CategoryVisual("تفاعلية", "Interactive", Icons.Rounded.TouchApp, Color(0xFF22D3EE)),
        "xxx" to CategoryVisual("للكبار (+18)", "Adult (+18)", Icons.Rounded.Lock, Color(0xFFE11D48)),
        UNCATEGORIZED_KEY to CategoryVisual("غير مصنفة", "Uncategorized", Icons.Rounded.Category, Color(0xFF7C8AA5)),
    )

    fun getVisual(key: String): CategoryVisual {
        val normalized = key.lowercase(Locale.ROOT)
        return map[normalized] ?: CategoryVisual(
            arabicName = key,
            englishName = key,
            icon = Icons.Rounded.Public,
            accent = Color(0xFF38BDF8),
        )
    }

    fun getArabicName(key: String): String = getVisual(key).arabicName
    fun getEnglishName(key: String): String = getVisual(key).englishName
}

object CountryLocalization {
    val arabCountryCodes: Set<String> = setOf(
        "SA", "EG", "AE", "IQ", "JO", "LB", "SY", "PS",
        "KW", "QA", "BH", "OM", "YE", "MA", "DZ", "TN",
        "LY", "SD", "MR", "SO", "DJ", "KM",
    )

    private val arabicOverrides: Map<String, String> = mapOf(
        "XX" to "دولي / غير محدد",
        "UK" to "المملكة المتحدة",
        "US" to "الولايات المتحدة",
        "AE" to "الإمارات العربية المتحدة",
        "SA" to "المملكة العربية السعودية",
        "PS" to "فلسطين",
        "XK" to "كوسوفو",
        "TW" to "تايوان",
        "HK" to "هونغ كونغ",
        "MO" to "ماكاو",
        "RU" to "روسيا",
        "KR" to "كوريا الجنوبية",
        "KP" to "كوريا الشمالية",
        "TR" to "تركيا",
        "SY" to "سوريا",
        "IQ" to "العراق",
        "EG" to "مصر",
        "JO" to "الأردن",
        "LB" to "لبنان",
        "KW" to "الكويت",
        "QA" to "قطر",
        "BH" to "البحرين",
        "OM" to "عُمان",
        "YE" to "اليمن",
        "MA" to "المغرب",
        "DZ" to "الجزائر",
        "TN" to "تونس",
        "LY" to "ليبيا",
        "SD" to "السودان",
        "MR" to "موريتانيا",
        "SO" to "الصومال",
        "DJ" to "جيبوتي",
        "KM" to "جزر القمر",
    )

    private val englishOverrides: Map<String, String> = mapOf(
        "UK" to "United Kingdom",
        "XK" to "Kosovo",
    )

    private val arLocale = Locale.forLanguageTag("ar")
    private val enLocale = Locale.ENGLISH

    fun normalizeIsoForLocale(code: String): String = when (code.uppercase(Locale.ROOT)) {
        "UK" -> "GB"
        else -> code.uppercase(Locale.ROOT)
    }

    fun getArabicName(code: String): String {
        val upper = code.uppercase(Locale.ROOT)
        arabicOverrides[upper]?.let { return it }
        val normalized = normalizeIsoForLocale(upper)
        val display = Locale.Builder().setRegion(normalized).build().getDisplayCountry(arLocale)
        return if (display.isNullOrBlank() || display.equals(normalized, ignoreCase = true)) upper else display
    }

    fun getEnglishName(code: String): String {
        val upper = code.uppercase(Locale.ROOT)
        englishOverrides[upper]?.let { return it }
        val normalized = normalizeIsoForLocale(upper)
        val display = Locale.Builder().setRegion(normalized).build().getDisplayCountry(enLocale)
        return if (display.isNullOrBlank() || display.equals(normalized, ignoreCase = true)) upper else display
    }

    fun getFlagEmoji(code: String): String {
        val iso = normalizeIsoForLocale(code)
        if (iso.length != 2 || !iso[0].isLetter() || !iso[1].isLetter()) return "🌍"
        val first = Character.codePointAt(iso, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(iso, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun isArab(code: String): Boolean = code.uppercase(Locale.ROOT) in arabCountryCodes
}
