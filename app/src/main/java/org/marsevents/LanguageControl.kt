package org.marsevents

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.util.Locale

internal object AppLanguage {
    private const val file="language_v1"
    val tags=setOf("","en","el","es","fr")
    fun selected(context:Context):String=if(Build.VERSION.SDK_INT>=33)context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags().substringBefore(',') else context.getSharedPreferences(file,Context.MODE_PRIVATE).getString("tag","").orEmpty()
    fun wrap(base:Context):Context {
        if(Build.VERSION.SDK_INT>=33)return base
        val tag=selected(base).takeIf{it in tags}.orEmpty()
        val locale=if(tag.isEmpty())base.resources.configuration.locales[0] else Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        if(tag.isEmpty())return base
        return base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(locale)})
    }
    fun choose(context:Context,tag:String) {
        require(tag in tags)
        if(Build.VERSION.SDK_INT>=33)context.getSystemService(LocaleManager::class.java).applicationLocales=LocaleList.forLanguageTags(tag)
        else {
            check(context.getSharedPreferences(file,Context.MODE_PRIVATE).edit().putString("tag",tag).commit())
            var current=context
            while(current is ContextWrapper){if(current is Activity){current.recreate();break};current=current.baseContext}
        }
    }
}
@Composable internal fun LanguageControl() {
    val context=LocalContext.current
    var open by remember{mutableStateOf(false)}
    val names=linkedMapOf("" to stringResource(R.string.language_system),"en" to "English","el" to "Ελληνικά","es" to "Español","fr" to "Français")
    SectionHeading(R.drawable.ic_language,R.string.language_title)
    Box {
        MoreAction(names[AppLanguage.selected(context)] ?: stringResource(R.string.language_system),R.drawable.ic_language,onClick={open=true})
        DropdownMenu(open,{open=false}){names.forEach{(tag,name)->DropdownMenuItem(text={Text(name)},onClick={open=false;AppLanguage.choose(context,tag)})}}
    }
}
