package com.ofer.ideanotes

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

/**
 * סגנון "זכוכית נוזלית": משטחים שקופים למחצה עם מסגרת לבנה דקה, הברקה עליונה וצל רך מתחת.
 * באנדרואיד 12+ החלון מטשטש את מה שמאחוריו (מסך הבית / האפליקציה הקודמת) והוא נראה דרך הזכוכית.
 * אם הטשטוש כבוי במכשיר, הרקע נעשה אטום יותר כדי שהטקסט יישאר קריא.
 * רק צורות וצבעים, בלי אנימציות.
 */
object Ui {
    val INK = Color.parseColor("#2A2540")

    // תפקידי צבע. הקריאות הקיימות מעבירות אותם כ"fill", וה-box מתרגם כל אחד לזכוכית.
    val MINT = Color.parseColor("#6F5DE6")      // פעולה ראשית: סגול
    val SKY = Color.parseColor("#4FC9C8")       // פעולה משנית: טורקיז
    val CORAL = Color.parseColor("#F5877F")     // הקלטה: זכוכית בהירה
    val WHITE = Color.WHITE                     // זכוכית
    val SKY_L = Color.parseColor("#D6E9FB")     // שבב רגיל: זכוכית
    val MINT_L = Color.parseColor("#D3F4E5")    // תצוגה מקדימה: זכוכית טורקיז
    val CREAM = Color.parseColor("#E4DDEF")     // רקע מלא (מסכים רגילים / חלון בלי טשטוש)
    val SUN = Color.parseColor("#FFD45C")

    private const val BLUR_RADIUS = 36

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    private fun argb(a: Int, hex: String): Int {
        val c = Color.parseColor(hex)
        return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))
    }

    private fun tint(fill: Int): Pair<IntArray, Int> = when (fill) {
        MINT -> intArrayOf(Color.parseColor("#A594FA"), Color.parseColor("#5E4CD6")) to Color.parseColor("#5846C8")
        SKY -> intArrayOf(Color.parseColor("#9DF3E0"), Color.parseColor("#4FC9C8")) to Color.parseColor("#288C96")
        MINT_L -> intArrayOf(argb(120, "#BEFAEE"), argb(45, "#96E1D7")) to Color.parseColor("#287878")
        else -> intArrayOf(argb(95, "#FFFFFF"), argb(22, "#FFFFFF")) to Color.parseColor("#463C78")
    }

    /** זכוכית: צל רך מתחת (שכבות שקופות), מילוי בגרדיאנט אנכי ומסגרת לבנה. */
    fun box(c: Context, fill: Int, radiusDp: Int, shadowDp: Int = 0, shadowColor: Int = INK): Drawable {
        val (cols, shade) = tint(fill)
        val r = dp(c, radiusDp).toFloat()
        val sh = if (shadowDp > 0) dp(c, shadowDp * 2) else dp(c, 4)
        fun layer(color: Int) = GradientDrawable().apply { cornerRadius = r; setColor(color) }
        val front = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cols).apply {
            cornerRadius = r
            setStroke(dp(c, 1) + 1, Color.argb(215, 255, 255, 255))
        }
        val shadowAlpha = Color.argb(34, Color.red(shade), Color.green(shade), Color.blue(shade))
        val layers = arrayOf<Drawable>(layer(shadowAlpha), layer(shadowAlpha), layer(shadowAlpha), front)
        return LayerDrawable(layers).apply {
            setLayerInset(0, 0, sh / 2, 0, 0)
            setLayerInset(1, sh / 3, sh * 7 / 10, sh / 3, 0)
            setLayerInset(2, sh * 2 / 3, sh * 9 / 10, sh * 2 / 3, 0)
            setLayerInset(3, 0, 0, 0, sh)
        }
    }

    private fun base(v: TextView, onDark: Boolean = false) {
        v.setTextColor(if (onDark) Color.WHITE else INK)
        v.isAllCaps = false
        v.gravity = Gravity.CENTER
        if (v is Button) v.stateListAnimator = null
    }

    private fun padBottom(c: Context, shadowDp: Int) = if (shadowDp > 0) dp(c, shadowDp * 2) else dp(c, 4)

    /** כפתור: ראשי (סגול, טקסט לבן), משני (טורקיז) או זכוכית. */
    fun button(v: TextView, fill: Int, textSp: Float = 16f, heightDp: Int = 54, shadowDp: Int = 4) {
        val c = v.context
        base(v, fill == MINT)
        v.textSize = textSp
        v.typeface = if (fill == MINT || fill == SKY) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        v.background = box(c, fill, 40, shadowDp)
        v.maxLines = 1
        v.minHeight = dp(c, heightDp)
        v.minimumHeight = dp(c, heightDp)
        v.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4) + padBottom(c, shadowDp))
    }

    /** תג סוג הערה: נבחר = סגול, אחרת זכוכית. */
    fun chip(v: TextView, selected: Boolean, padH: Int = 8, padV: Int = 8) {
        val c = v.context
        base(v, selected)
        v.minWidth = 0
        v.minimumWidth = 0
        v.minHeight = 0
        v.minimumHeight = 0
        v.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        v.maxLines = 1
        v.background = box(c, if (selected) MINT else SKY_L, 40, 3)
        v.setPadding(dp(c, padH), dp(c, padV), dp(c, padH), dp(c, padV) + padBottom(c, 3))
    }

    /** כרטיס (שדה כתיבה, תצוגה מקדימה). */
    fun card(v: View, fill: Int, radiusDp: Int, shadowDp: Int, pad: Int = 14) {
        val c = v.context
        v.background = box(c, fill, radiusDp + 6, shadowDp)
        v.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad) + padBottom(c, shadowDp))
    }

    private fun blurOn(a: Activity): Boolean =
        Build.VERSION.SDK_INT >= 31 && try {
            a.windowManager.isCrossWindowBlurEnabled
        } catch (e: Throwable) { false }

    /** רקע החלון הקופץ: זכוכית צבעונית, עם טשטוש של מה שמאחורי החלון כשהמכשיר תומך. */
    fun glassWindow(a: Activity) {
        val w = a.window
        val blur = blurOn(a)
        val alpha = if (blur) 38 else 242
        w.setBackgroundDrawable(GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(argb(alpha, "#CFC6EE"), argb(alpha, "#F2DAD6"), argb(alpha, "#CBE8E8"))
        ).apply {
            cornerRadius = dp(a, 32).toFloat()
            setStroke(dp(a, 1) + 1, Color.argb(if (blur) 200 else 230, 255, 255, 255))
        })
        if (blur) try {
            w.setBackgroundBlurRadius(dp(a, BLUR_RADIUS))
            w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            w.attributes = w.attributes.apply { blurBehindRadius = dp(a, 14) }
        } catch (e: Throwable) { }
        w.setDimAmount(if (blur) 0f else 0.12f)
    }

    /** רקע מסך מלא (ארכיון) באותה פלטה. */
    fun pageBackground(): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#D9D2F0"), Color.parseColor("#F3E0DC"), Color.parseColor("#D3EBEA"))
    )
}
