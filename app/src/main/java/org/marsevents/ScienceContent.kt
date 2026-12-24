package org.marsevents

import android.content.Context

/** Resolve bundled reference text using the same effective locale as Android resources. */
internal fun scienceLanguage(context:Context):String = context.resources.configuration.locales[0].language.takeIf{it in setOf("el","es","fr")} ?: "en"
internal fun scienceAsset(context:Context,path:String):String {
 val language=scienceLanguage(context)
 return context.assets.open(if(language=="en")path else "i18n/$language/$path").bufferedReader(Charsets.UTF_8).use{it.readText()}
}
internal fun chapterSourcesLabel(language:String)=when(language){"el"->"Επιστημονικές πηγές";"es"->"Fuentes científicas";"fr"->"Sources scientifiques";else->"Sources"}
