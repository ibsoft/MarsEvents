package org.marsevents

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import java.util.Locale

/** Resource access for callbacks, notifications and bitmap/PDF rendering outside composition.
 * Only application context is retained. The app-selected locale is resolved on every call;
 * neither an Activity nor a translated value is cached across a language change.
 */
class MarsEventsApplication : Application() {
    override fun onCreate() { super.onCreate(); AppText.initialize(this) }
}
internal object AppText {
    private lateinit var application: Context
    fun initialize(context: Context) { application = context.applicationContext }
    fun get(@StringRes id: Int, vararg args: Any?): String {
        val tag = AppLanguage.selected(application)
        val context = if(tag.isEmpty()) application else application.createConfigurationContext(
            Configuration(application.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        )
        return inContext(context,id,*args)
    }
    fun inContext(context: Context, @StringRes id: Int, vararg args: Any?): String =
        if(args.isEmpty()) context.getString(id) else context.getString(id,*args)
    fun season(value: String): String = get(when(value.lowercase(Locale.ROOT)) {
        "spring" -> R.string.ui_267; "summer" -> R.string.ui_272
        "autumn" -> R.string.ui_268; "winter" -> R.string.ui_273
        else -> return value
    })

    fun known(value: String): String = when(value) {
        "scheduled" -> get(R.string.extra_0)
        "expired" -> get(R.string.extra_1)
        "dismissed" -> get(R.string.extra_2)
        "permission denied" -> get(R.string.extra_3)
        "suppressed" -> get(R.string.extra_4)
        "delivered" -> get(R.string.extra_5)
        "calm" -> get(R.string.extra_6)
        "normal" -> get(R.string.extra_7)
        "active" -> get(R.string.extra_8)
        "high" -> get(R.string.extra_9)
        "Independent numerical search · experimental" -> get(R.string.extra_10)
        "Planetary Events · published season key date" -> get(R.string.extra_11)
        "Astronomy Engine / NASA Mars24 independent model" -> get(R.string.extra_12)
        "JPL DE421 / IAU 2015 · Planetary Events 2-hour season table" -> get(R.string.extra_13)
        "Maximum phase: phase angle 37.9°, 89% illuminated, defect 0.72″" -> get(R.string.extra_14)
        "Western quadrature (Mars 90° west of the Sun)" -> get(R.string.extra_15)
        "Ls 45° — aphelion cloud belt forming" -> get(R.string.extra_16)
        "Mars stationary: retrograde motion begins" -> get(R.string.extra_17)
        "Opposition of Mars" -> get(R.string.extra_18)
        "Closest Earth–Mars approach (0.678 au, 101.4 million km)" -> get(R.string.extra_19)
        "Mars at aphelion (Ls ≈ 71°)" -> get(R.string.extra_20)
        "Mars stationary: retrograde motion ends" -> get(R.string.extra_21)
        "Ls 90° — northern summer solstice on Mars" -> get(R.string.extra_22)
        "Eastern quadrature (Mars 90° east of the Sun)" -> get(R.string.extra_23)
        "Maximum phase: phase angle 38.4°, 89% illuminated, defect 0.75″" -> get(R.string.extra_24)
        "Original provider message" -> get(R.string.extra_25)
        else -> value
    }
}
