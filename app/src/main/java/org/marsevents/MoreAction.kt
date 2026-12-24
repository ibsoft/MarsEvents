package org.marsevents
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Shared, accessible large action rows throughout the app; labels and actions retain their original semantics. */
@Composable internal fun MoreAction(label:String,icon:Int,onClick:()->Unit,enabled:Boolean=true,highlight:Boolean=false,red:Boolean=false){
 val height=80.dp*LocalDensity.current.fontScale.coerceAtLeast(1f)
 val fill=if(highlight)if(red)Color(0xFF330000)else Color(0xFFFFC69B)else MaterialTheme.colorScheme.surfaceContainerLow
 val ink=if(highlight)if(red)Color(0xFFFF0000)else Color(0xFF512B17)else MaterialTheme.colorScheme.onSurface
 val accent=if(highlight)ink else MaterialTheme.colorScheme.primary
 OutlinedButton(onClick=onClick,enabled=enabled,modifier=Modifier.fillMaxWidth().height(height).testTag("more-action"),shape=RoundedCornerShape(20.dp),contentPadding=PaddingValues(horizontal=16.dp,vertical=10.dp),border=BorderStroke(1.dp,accent.copy(alpha=if(highlight).55f else .24f)),colors=ButtonDefaults.outlinedButtonColors(containerColor=fill,contentColor=ink,disabledContainerColor=MaterialTheme.colorScheme.surfaceContainerLow,disabledContentColor=MaterialTheme.colorScheme.onSurface.copy(alpha=.38f))){
  Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha=if(enabled).12f else .04f)),contentAlignment=Alignment.Center){Icon(painterResource(icon),null,Modifier.size(22.dp),tint=if(enabled)accent else MaterialTheme.colorScheme.onSurface.copy(alpha=.38f))}
  Spacer(Modifier.width(14.dp));Text(label,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall,maxLines=3,overflow=TextOverflow.Ellipsis);Spacer(Modifier.width(10.dp));Icon(painterResource(R.drawable.ic_arrow),null,Modifier.size(18.dp))
 }
}
