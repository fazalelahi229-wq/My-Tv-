package com.example.voice

import com.example.data.model.Channel

/**
 * Matches spoken Urdu, Roman Urdu, or English voice commands directly to a Channel.
 * Example commands:
 *  - "الجزیرہ انگلش لگاؤ"
 *  - "ڈسکور پاکستان چلاؤ"
 *  - "Geo News lagao"
 *  - "Play DW News"
 *  - "Switch to TRT World"
 */
object VoiceCommandMatcher {

    private val urduFillerWords = listOf(
        "براہ کرم", "پلیز", "چینل", "لائیو", "ٹی وی", "لگا دو", "لگا دیں",
        "لگائیں", "لگاؤ", "چلا دو", "چلا دیں", "چلائیں", "چلاؤ",
        "کھول دو", "کھول دیں", "کھولیں", "کھولو", "دکھاؤ", "دکھائیں",
        "آن کرو", "آن کریں", "پلے کرو", "پلے کریں", "شروع کرو", "شروع کریں"
    )

    private val latinFillerWords = listOf(
        "please", "switch to", "turn on", "put on", "open", "play", "watch",
        "launch", "start", "show", "lagao", "lagain", "laga do", "chalao",
        "chalain", "chala do", "kholo", "kholain", "dikhao", "channel",
        "live", "stream", "karo", "tv"
    )

    private val channelAliases: Map<String, List<String>> = mapOf(
        "al_jazeera_english" to listOf(
            "الجزیرہ انگلش", "الجزیرہ انگریزی", "الجزیرہ", "al jazeera english",
            "al jazeera", "aljazeera", "aje"
        ),
        "al_jazeera_arabic" to listOf(
            "الجزیرہ عربی", "عربی الجزیرہ", "al jazeera arabic", "aljazeera arabic", "aja"
        ),
        "dw_news" to listOf(
            "ڈی ڈبلیو نیوز", "ڈی ڈبلیو", "ڈوئچے ویلے", "dw news", "dw", "deutsche welle"
        ),
        "trt_world" to listOf(
            "ٹی آر ٹی ورلڈ", "ٹی آر ٹی", "trt world", "trt"
        ),
        "france_24" to listOf(
            "فرانس 24", "فرانس چوبیس", "فرانس", "france 24", "france24", "f24"
        ),
        "sky_news" to listOf(
            "اسکائی نیوز", "اسکائی", "سکائی نیوز", "سکائی", "sky news", "sky"
        ),
        "bbc_news" to listOf(
            "بی بی سی نیوز", "بی بی سی", "bbc news", "bbc"
        ),
        "discover_pakistan" to listOf(
            "ڈسکور پاکستان", "ڈسکور", "discover pakistan", "discover", "dpk"
        ),
        "ptv_news" to listOf(
            "پی ٹی وی نیوز", "پی ٹی وی", "ptv news", "ptv"
        ),
        "ptv_home" to listOf(
            "پی ٹی وی ہوم", "ptv home"
        ),
        "ptv_sports" to listOf(
            "پی ٹی وی اسپورٹس", "پی ٹی وی سپورٹس", "ptv sports", "ptv sport"
        ),
        "a_sports" to listOf(
            "اے اسپورٹس", "اے سپورٹس", "a sports", "a sport"
        ),
        "ary_news" to listOf(
            "اے آر وائی نیوز", "اے آر وائی", "ary news", "ary"
        ),
        "ary_digital" to listOf(
            "اے آر وائی ڈیجیٹل", "ary digital"
        ),
        "geo_news" to listOf(
            "جیو نیوز", "جیو", "geo news", "geo"
        ),
        "geo_entertainment" to listOf(
            "جیو انٹرٹینمنٹ", "ہر پل جیو", "geo entertainment", "har pal geo"
        ),
        "dunya_news" to listOf(
            "دنیا نیوز", "دنیا", "dunya news", "dunya"
        ),
        "express_news" to listOf(
            "ایکسپریس نیوز", "ایکسپریس", "express news", "express"
        ),
        "samaa_tv" to listOf(
            "سماء ٹی وی", "سماء نیوز", "سماء", "سما", "samaa tv", "samaa news", "samaa", "sama"
        ),
        "hum_news" to listOf(
            "ہم نیوز", "ہم", "hum news", "hum"
        ),
        "bol_news" to listOf(
            "بول نیوز", "بول", "bol news", "bol"
        ),
        "dawn_news" to listOf(
            "ڈان نیوز", "ڈان", "dawn news", "dawn"
        ),
        "paigham_tv" to listOf(
            "پیغام ٹی وی", "پیغام", "paigham tv", "paigham"
        ),
        "madani_channel" to listOf(
            "مدنی چینل", "مدنی", "madani channel", "madani"
        ),
        "vu_tv" to listOf(
            "ورچوئل یونیورسٹی", "وی یو ٹی وی", "virtual university", "vu tv", "vutv"
        ),
        "aj_documentary" to listOf(
            "الجزیرہ ڈاکیومنٹری", "ڈاکیومنٹری", "al jazeera documentary", "documentary"
        ),
        "kids_channel_pk" to listOf(
            "کارٹون نیٹ ورک", "کارٹون", "بچوں", "cartoon network", "cartoon", "cn"
        ),
        "euronews_world" to listOf(
            "یورو نیوز", "یورو", "euronews", "euro news"
        )
    )

    private val backCommands = listOf(
        "واپس", "بند کرو", "بند کریں", "پیچھے", "back", "close", "exit", "stop"
    )

    fun isBackCommand(rawText: String): Boolean {
        val clean = normalize(rawText)
        return backCommands.any { clean == it || clean.contains(it) }
    }

    fun matchChannel(rawCandidates: List<String>, channels: List<Channel>): Channel? {
        if (rawCandidates.isEmpty() || channels.isEmpty()) return null

        var bestChannel: Channel? = null
        var bestScore = 0

        for (raw in rawCandidates) {
            val normalizedRaw = normalize(raw)
            val stripped = stripFiller(normalizedRaw)
            if (stripped.isBlank() && normalizedRaw.isBlank()) continue

            for (channel in channels) {
                val phrases = buildList {
                    add(normalize(channel.nameEn))
                    add(normalize(channel.nameUr))
                    add(normalize(channel.shortCode))
                    channelAliases[channel.id]?.forEach { add(normalize(it)) }
                }.filter { it.isNotBlank() }.distinct()

                for (phrase in phrases) {
                    val score = scoreMatch(stripped, normalizedRaw, phrase)
                    if (score > bestScore) {
                        bestScore = score
                        bestChannel = channel
                    }
                }
            }
        }

        return if (bestScore >= 55) bestChannel else null
    }

    private fun scoreMatch(stripped: String, raw: String, phrase: String): Int {
        if (phrase.isEmpty()) return 0
        // Exact match after stripping command verbs ("لگاؤ", "play", etc.)
        if (stripped == phrase) return 120 + phrase.length
        // Exact match on raw text
        if (raw == phrase) return 115 + phrase.length
        // Phrase contained as substring in stripped or raw
        if (stripped.contains(phrase) && phrase.length >= 2) return 90 + phrase.length
        if (raw.contains(phrase) && phrase.length >= 2) return 85 + phrase.length
        // Stripped command contained inside longer channel name
        if (stripped.length >= 3 && phrase.contains(stripped)) return 75 + stripped.length

        // Token overlap score
        val cmdTokens = stripped.split(" ").filter { it.length >= 2 }.toSet()
        val phraseTokens = phrase.split(" ").filter { it.length >= 2 }.toSet()
        if (cmdTokens.isNotEmpty() && phraseTokens.isNotEmpty()) {
            val overlap = cmdTokens.intersect(phraseTokens).size
            if (overlap > 0) {
                return 60 + overlap * 12
            }
        }

        // Light fuzzy similarity for minor speech recognition typos (Latin & Urdu)
        if (stripped.length >= 3 && phrase.length >= 3) {
            val dist = levenshtein(stripped, phrase)
            val maxLen = maxOf(stripped.length, phrase.length)
            val similarity = ((maxLen - dist) * 100) / maxLen
            if (similarity >= 70) return similarity
        }
        return 0
    }

    private fun stripFiller(input: String): String {
        var result = input
        // Remove multi-word Urdu fillers first
        for (word in urduFillerWords) {
            result = result.replace(word, " ")
        }
        // Remove Latin fillers
        for (word in latinFillerWords) {
            result = result.replace(Regex("\\b${Regex.escape(word)}\\b"), " ")
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }

    private fun normalize(text: String): String {
        return text
            .lowercase()
            .replace("ي", "ی")
            .replace("ك", "ک")
            .replace("ة", "ہ")
            .replace(Regex("[.,!?،۔؟'\"\\-_]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun levenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }
}
