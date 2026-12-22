package com.example.data

import java.util.Locale

data class ImportedClassification(
    val isAdult: Boolean,
    val categoryKey: String,
    val countryCode: String,
)

object IptvClassifier {

    private val adultKeywords = listOf(
        "xxx", "adult", "18+", "+18", "for adults", "adults only", "nsfw",
        "porn", "erotic", "erotica", "hentai", "playboy", "hustler", "brazzers",
        "bangbros", "pornhub", "xhamster", "xnxx", "redlight", "penthouse",
        "dorcel", "sex ", " sex", "sexy", "fetish", "milf", "strip", "camgirl",
        "للكبار", "كبار فقط", "إباحي", "اباحي", "إباحية", "اباحية", "سكس", "أفلام للكبار", "افلام للكبار",
    )

    private val adultWordRegex = Regex("""\b(xxx|sex|porn|nsfw|18\+|adult|adults|erotic|hentai)\b""", RegexOption.IGNORE_CASE)

    private val categoryRules: List<Pair<String, List<String>>> = listOf(
        "sports" to listOf("sport", "sports", "soccer", "football", "bein", "espn", "رياضة", "رياضي", "مباريات", "كورة", "سبورت"),
        "news" to listOf("news", "cnn", "bbc news", "aljazeera", "alarabiya", "أخبار", "اخبار", "إخباري", "اخباري", "نيوز"),
        "movies" to listOf("movie", "movies", "cinema", "film", "films", "hbo", "أفلام", "افلام", "سينما"),
        "series" to listOf("series", "drama", "مسلسلات", "مسلسل", "دراما"),
        "kids" to listOf("kid", "kids", "children", "baby", "junior", "أطفال", "اطفال", "طفل"),
        "animation" to listOf("animation", "anime", "cartoon", "أنمي", "انمي", "كرتون", "أنيميشن", "انيميشن"),
        "music" to listOf("music", "mtv", "song", "songs", "concert", "موسيقى", "أغاني", "اغاني", "طرب", "ميوزك"),
        "religious" to listOf("religious", "religion", "quran", "islam", "islamic", "christian", "church", "ديني", "دينية", "قرآن", "قران", "إسلام", "اسلام"),
        "documentary" to listOf("documentary", "docu", "history", "nat geo", "discovery", "وثائقي", "وثائقية"),
        "entertainment" to listOf("entertainment", "variety", "show", "ترفيه", "ترفيهي", "منوعات"),
        "comedy" to listOf("comedy", "funny", "كوميديا", "كوميدي", "ضحك"),
        "education" to listOf("education", "educational", "learn", "school", "تعليم", "تعليمي", "تعليمية"),
        "business" to listOf("business", "finance", "economy", "cnbc", "bloomberg", "أعمال", "اقتصاد", "مال"),
        "cooking" to listOf("cooking", "food", "kitchen", "chef", "طبخ", "مطبخ", "طعام", "مأكولات"),
        "travel" to listOf("travel", "tourism", "سفر", "سياحة"),
        "auto" to listOf("auto", "car", "cars", "motor", "سيارات", "محركات"),
        "science" to listOf("science", "tech", "technology", "علوم", "تقنية"),
        "weather" to listOf("weather", "طقس"),
        "lifestyle" to listOf("lifestyle", "fashion", "style", "أسلوب حياة", "موضة", "لايف ستايل"),
        "shop" to listOf("shop", "shopping", "store", "تسوق"),
        "culture" to listOf("culture", "cultural", "arts", "ثقافة", "ثقافي", "فنون"),
        "family" to listOf("family", "عائل", "عائلية", "أسرة"),
        "classic" to listOf("classic", "retro", "oldies", "كلاسيك", "قديم", "زمان"),
        "outdoor" to listOf("outdoor", "nature", "hunting", "fishing", "طبيعة", "صيد", "مغامرات"),
        "legislative" to listOf("legislative", "parliament", "برلمان", "تشريع", "مجلس"),
        "public" to listOf("public", "gov", "government", "حكومي", "رسمي"),
        "relax" to listOf("relax", "ambient", "lounge", "استرخاء", "هدوء"),
        "general" to listOf("general", "mixed", "عام", "عامة"),
    )

    fun classify(stream: StreamSource, existingChannel: Channel? = null): ImportedClassification {
        val groupLower = stream.group.orEmpty().lowercase(Locale.ROOT)
        val titleLower = stream.title.lowercase(Locale.ROOT)
        val idLower = stream.channelId.orEmpty().lowercase(Locale.ROOT)
        val combined = "$groupLower $titleLower $idLower"

        val isAdult = (existingChannel?.isAdult == true) ||
            adultWordRegex.containsMatchIn(combined) ||
            adultKeywords.any { kw -> combined.contains(kw) }

        val categoryKey = when {
            isAdult -> {
                // Keep adult sub-category if group matches one, otherwise xxx
                val sub = matchRegularCategory(groupLower)
                if (sub != null && sub != "general") sub else CategoryLocalization.ADULT_KEY
            }
            existingChannel != null && existingChannel.categories.isNotEmpty() -> {
                existingChannel.categories.first()
            }
            else -> {
                matchRegularCategory(groupLower)
                    ?: matchRegularCategory(titleLower)
                    ?: CategoryLocalization.UNCATEGORIZED_KEY
            }
        }

        val countryCode = when {
            !existingChannel?.country.isNullOrBlank() -> existingChannel!!.country
            !stream.countryCode.isNullOrBlank() -> stream.countryCode.uppercase(Locale.ROOT)
            else -> extractCountryFromId(stream.channelId) ?: "XX"
        }

        return ImportedClassification(
            isAdult = isAdult,
            categoryKey = categoryKey,
            countryCode = countryCode,
        )
    }

    private fun matchRegularCategory(text: String): String? {
        if (text.isBlank()) return null
        for ((key, keywords) in categoryRules) {
            if (keywords.any { kw -> text.contains(kw) }) {
                return key
            }
        }
        return null
    }

    private fun extractCountryFromId(channelId: String?): String? {
        if (channelId.isNullOrBlank()) return null
        val suffix = channelId.substringAfterLast('.', "").uppercase(Locale.ROOT)
        return if (suffix.length == 2 && suffix.all(Char::isLetter)) suffix else null
    }
}
