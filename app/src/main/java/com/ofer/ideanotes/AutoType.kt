package com.ofer.ideanotes

/**
 * סיווג אוטומטי לפי המילה הראשונה בטקסט, למשל "אירוע, מחר יומולדת לניסים".
 * המילה (עם הפסיק/נקודתיים שאחריה) מוסרת, ומה שנשאר הוא תוכן ההערה.
 */
object AutoType {

    /** חיפוש בגוגל: לא סוג שנשמר, רק קיצור שפותח את הדפדפן. */
    const val TYPE_SEARCH = "search"

    /** הודעה בווטסאפ לאיש קשר: גם לא נשמרת כהערה. */
    const val TYPE_MESSAGE = "message"

    /** ניווט בוויז: גם לא נשמר, רק פותח את ויז על היעד. */
    const val TYPE_NAVIGATE = "navigate"

    /** שיר בספוטיפיי: גם לא נשמר, רק מחפש ומפעיל. */
    const val TYPE_SONG = "song"

    data class Detected(val type: String, val rest: String)

    private val saveCmd = Regex("^(.*?)(?:^|[\\s,.\\-])(?:שמור|תשמור|לשמור|save)[\\s.!]*$", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    /** אם ההכתבה מסתיימת במילה "שמור": מחזיר את הטקסט בלעדיה (אפשר ריק). אחרת null. */
    fun stripSaveCommand(spoken: String): String? {
        val m = saveCmd.find(spoken.trim()) ?: return null
        return m.groupValues[1].trim().trimEnd(',', '.', '-', ' ')
    }

    private val words = mapOf(
        "שיפור" to Store.TYPE_FEEDBACK,
        "הערה" to Store.TYPE_NOTE,
        "הוצאה" to Store.TYPE_EXPENSE,
        "אירוע" to Store.TYPE_EVENT,
        "התראה" to Store.TYPE_ALARM,
        "חיפוש" to TYPE_SEARCH,
        "הודעה" to TYPE_MESSAGE,
        "ניווט" to TYPE_NAVIGATE,
        "נווט" to TYPE_NAVIGATE,
        "שיר" to TYPE_SONG,
        "נגן" to TYPE_SONG,
        "ספוטיפיי" to TYPE_SONG
    )

    // אחרי המילה חייב לבוא מפריד (פסיק, נקודתיים, מקף, רווח) או סוף הטקסט
    private val sep = Regex("^[\\s,:;.\\-–—]+")

    fun detect(raw: String): Detected? {
        val t = raw.trim()
        val m = Regex("^\\p{L}+").find(t) ?: return null
        val type = words[m.value] ?: return null
        val after = t.substring(m.value.length)
        if (after.isNotEmpty() && !sep.containsMatchIn(after)) return null
        return Detected(type, after.replace(sep, "").trim())
    }
}
