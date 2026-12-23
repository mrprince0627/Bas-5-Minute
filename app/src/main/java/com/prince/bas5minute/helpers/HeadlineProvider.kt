package com.prince.bas5minute.helpers

import java.util.Calendar
import kotlin.random.Random

object HeadlineProvider {

    private val EnglishHeadlines = listOf(
        "What do you want to do for 5 minutes?",
        "Just 300 seconds. Start now.",
        "Beat procrastination in 5 minutes.",
        "Small start, unstoppable momentum.",
        "Pick one task and give it 5 minutes.",
        "Starting is the hardest part. Begin.",
        "Five minutes today changes tomorrow.",
        "No overthinking. Just 5 minutes.",
        "One tiny 5-minute win right now.",
        "Focus for 5 minutes, flow for hours."
    )

    private val HinglishHeadlines = listOf(
        "Aaj 5 minute kya karna chahte ho?",
        "Bas 5 minute shuru toh karo!",
        "Kal par mat talo, abhi 5 minute do.",
        "Shuru karna hi sabse mushkil hai.",
        "Sirf 300 second ka focus, phir dekho.",
        "Chhoti shuruat, bada result. Chalo!",
        "Ek task chuno aur bas 5 minute lagao.",
        "Zyada mat socho, bas 5 minute karo.",
        "Abhi ke 5 minute, aage ka sukoon.",
        "Bas 5 minute ka rule lagao aur jeeto!"
    )

    private fun getMonthlyWeatherQuote(month: Int, isHinglish: Boolean): String {
        return if (isHinglish) {
            when (month) {
                Calendar.JANUARY -> "January ki thand mein bas 5 minute kaam karke focus garam karo!"
                Calendar.FEBRUARY -> "February ka suhana mausam hai, chalo 5 minute shuru karte hain."
                Calendar.MARCH -> "March ki nayi energy ke saath bas 5 minute ka target poora karo."
                Calendar.APRIL -> "Garmi shuru ho rahi hai, fatafat 5 minute ka kaam nipta lo!"
                Calendar.MAY -> "May ki tez garmi mein bas 5 minute thande dimaag se focus karo."
                Calendar.JUNE -> "Bahar June ki garmi hai, andar bas 5 minute ka focus lagao."
                Calendar.JULY -> "July ki baarish ke saath bas 5 minute ka ek task poora karo."
                Calendar.AUGUST -> "August ke badalon ke beech bas 5 minute ka focus banao."
                Calendar.SEPTEMBER -> "September ka fresh mausam hai, bas 5 minute se routine set karo."
                Calendar.OCTOBER -> "October ki halki thandak mein aaj ke 5 minute kaam mein lagao."
                Calendar.NOVEMBER -> "November ki thandi subah mein bas 5 minute se din ki shuruat karo."
                else -> "December ki sardi mein razai se niklo, bas 5 minute kaam karo!"
            }
        } else {
            when (month) {
                Calendar.JANUARY -> "Chilly January? Warm up your focus with just 5 minutes."
                Calendar.FEBRUARY -> "Crisp February breeze — perfect weather for a 5-minute start."
                Calendar.MARCH -> "Fresh March energy — turn 5 minutes into real progress."
                Calendar.APRIL -> "Sun's heating up — knock out a quick 5-minute task early."
                Calendar.MAY -> "Beat the May heat — stay cool and finish just 5 minutes."
                Calendar.JUNE -> "June heat outside, cool focus inside — just 5 minutes."
                Calendar.JULY -> "Rainy July vibes — cozy up and conquer a 5-minute task."
                Calendar.AUGUST -> "Cloudy August skies — clear your mind with 5 minutes of action."
                Calendar.SEPTEMBER -> "Fresh September air — reset your routine in just 5 minutes."
                Calendar.OCTOBER -> "Pleasant October evenings — make 5 minutes count today."
                Calendar.NOVEMBER -> "Cool November mornings — build momentum in 5 minutes."
                else -> "Cozy December chill — don't hibernate, just do 5 minutes!"
            }
        }
    }

    private fun buildQuotePool(isHinglish: Boolean): List<String> {
        val month = Calendar.getInstance().get(Calendar.MONTH)
        val base = if (isHinglish) HinglishHeadlines else EnglishHeadlines
        return base + getMonthlyWeatherQuote(month, isHinglish)
    }

    // Pool size is always 11 (10 general + 1 current-month weather quote).
    // Initialized once per app process (cold start); stays stable across back navigation.
    val sessionHeadlineIndex: Int by lazy { Random.nextInt(11) }

    fun getSessionHeadline(isHinglish: Boolean): String {
        val pool = buildQuotePool(isHinglish)
        return pool[sessionHeadlineIndex.mod(pool.size)]
    }
}
