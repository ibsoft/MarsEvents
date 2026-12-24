package org.marsevents

import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val MarsTypography=Typography(
 displaySmall=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.Light,fontSize=44.sp,lineHeight=50.sp,fontFeatureSettings="tnum",letterSpacing=(-1).sp),
 headlineLarge=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.SemiBold,fontSize=32.sp,lineHeight=38.sp,letterSpacing=(-.7).sp),
 headlineMedium=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.SemiBold,fontSize=28.sp,lineHeight=35.sp,letterSpacing=(-.5).sp),
 titleLarge=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.Medium,fontSize=22.sp,lineHeight=29.sp),
 titleMedium=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.Medium,fontSize=17.sp,lineHeight=24.sp),
 bodyLarge=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontSize=16.sp,lineHeight=24.sp),
 bodyMedium=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontSize=14.sp,lineHeight=21.sp),
 bodySmall=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontSize=12.sp,lineHeight=18.sp),
 labelLarge=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.Medium,fontSize=14.sp,lineHeight=20.sp),
 labelMedium=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.Medium,fontSize=12.sp,lineHeight=18.sp,letterSpacing=.2.sp),
 labelSmall=androidx.compose.ui.text.TextStyle(fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.Medium,fontSize=11.sp,lineHeight=16.sp,letterSpacing=.3.sp)
)
internal val MarsShapes=Shapes(extraSmall=RoundedCornerShape(8.dp),small=RoundedCornerShape(12.dp),medium=RoundedCornerShape(18.dp),large=RoundedCornerShape(24.dp),extraLarge=RoundedCornerShape(30.dp))
@Composable internal fun MarsBrandBar(red:Boolean,compact:Boolean=false,onRed:()->Unit) {
 val palette=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().background(palette.background).statusBarsPadding().padding(horizontal=20.dp,vertical=if(compact)2.dp else 8.dp),verticalAlignment=Alignment.CenterVertically){
  Image(painterResource(R.drawable.mars_brand),null,Modifier.size(if(compact)32.dp else 42.dp),colorFilter=if(red)ColorFilter.tint(Color.Red,BlendMode.Modulate)else null)
  Spacer(Modifier.width(10.dp))
  Column(Modifier.weight(1f)){Text("MarsEvents",style=MaterialTheme.typography.titleLarge.copy(fontWeight=FontWeight.SemiBold,letterSpacing=(-.5).sp));if(!compact)Text(stringResource(R.string.brand_subtitle),style=MaterialTheme.typography.labelSmall,color=palette.onSurfaceVariant)}
  IconButton(onClick=onRed,modifier=Modifier.border(1.dp,palette.outlineVariant,CircleShape).size(48.dp)){
   Icon(painterResource(if(red)R.drawable.ic_sun else R.drawable.ic_eye),stringResource(if(red)R.string.exit_red else R.string.red_mode),Modifier.size(20.dp),tint=palette.primary)
  }
 }
}
@Composable internal fun MarsLaunchView(red:Boolean=false) {
 val p=MaterialTheme.colorScheme
 val compact=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<600
 val motion=android.animation.ValueAnimator.areAnimatorsEnabled()
 val orbit:Float
 val shimmer:Float
 if(motion){
  val transition=rememberInfiniteTransition(label="Mars splash")
  val angle by transition.animateFloat(0f,360f,infiniteRepeatable(tween(16000,easing=LinearEasing)),label="Orbital accent")
  val glow by transition.animateFloat(.65f,1f,infiniteRepeatable(tween(1800,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="Starlight")
  orbit=angle;shimmer=glow
 }else{orbit=0f;shimmer=1f}
 val tint=if(red)ColorFilter.tint(Color.Red,BlendMode.Modulate)else null
 Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.background,p.surfaceContainerLow,p.background)))){
  androidx.compose.foundation.Canvas(Modifier.fillMaxSize()){
   repeat(75){i->val x=((i*73+19)%997)/997f*size.width;val y=((i*131+43)%991)/991f*size.height;drawCircle(p.onSurface.copy(alpha=(if(i%4==0).48f else .18f)*shimmer),if(i%4==0)1.5.dp.toPx()else .7.dp.toPx(),androidx.compose.ui.geometry.Offset(x,y))}
  }
  Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal=28.dp,vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)){
   Spacer(Modifier.height(if(compact)0.dp else 12.dp))
   Box(Modifier.size(if(compact)110.dp else 180.dp),contentAlignment=Alignment.Center){
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()){
     drawCircle(Brush.radialGradient(listOf(p.primary.copy(alpha=.22f),Color.Transparent)),radius=size.minDimension*.5f)
     rotate(orbit){drawOval(p.primary.copy(alpha=.28f),topLeft=androidx.compose.ui.geometry.Offset(0f,size.height*.25f),size=androidx.compose.ui.geometry.Size(size.width,size.height*.5f),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))}
    }
    Image(painterResource(R.drawable.mars_brand),null,Modifier.fillMaxSize(.88f).graphicsLayer{scaleX=1f+(shimmer-.65f)*.05f;scaleY=scaleX;translationY=if(motion)(shimmer-.825f)*12.dp.toPx()else 0f},colorFilter=tint)
   }
   Text("MarsEvents",style=MaterialTheme.typography.headlineLarge.copy(fontWeight=FontWeight.Bold,letterSpacing=(-1).sp),color=p.onSurface)
   Text(stringResource(R.string.brand_subtitle),style=MaterialTheme.typography.labelLarge,color=p.primary,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
    SplashMission(R.drawable.splash_mro,"MRO","NASA/JPL-Caltech",red,Modifier.weight(1f))
    SplashMission(R.drawable.splash_maven,"MAVEN","NASA",red,Modifier.weight(1f))
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
    SplashMission(R.drawable.splash_perseverance,"Perseverance","NASA/JPL-Caltech",red,Modifier.weight(1f))
    SplashMission(R.drawable.splash_ingenuity,"Ingenuity","NASA/JPL-Caltech",red,Modifier.weight(1f))
   }
   Text("Mars exploration · mission imagery",style=MaterialTheme.typography.labelSmall,color=p.onSurfaceVariant,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
  }
 }
}
@Composable private fun SplashMission(image:Int,name:String,credit:String,red:Boolean,modifier:Modifier){
 val p=MaterialTheme.colorScheme
 Column(modifier.clip(RoundedCornerShape(20.dp)).background(p.surfaceContainerLow).border(1.dp,p.primary.copy(alpha=.25f),RoundedCornerShape(20.dp)),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Image(painterResource(image),if(name=="Ingenuity")"Ingenuity flight model photograph"else"$name · artist concept",Modifier.fillMaxWidth().aspectRatio(1.8f),contentScale=if(name=="Ingenuity")androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop,colorFilter=if(red)ColorFilter.tint(Color.Red,BlendMode.Modulate)else null)
  Column(Modifier.padding(start=12.dp,end=12.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
   Text(name,style=MaterialTheme.typography.titleSmall,color=p.onSurface)
   Text(credit,style=MaterialTheme.typography.labelSmall,color=p.onSurfaceVariant)
  }
 }
}

@Composable internal fun MarsWelcome(red:Boolean,onAdd:()->Unit) {
 val p=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
  Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(30.dp)).background(Brush.radialGradient(listOf(p.primary.copy(alpha=.16f),p.surfaceContainerLow),radius=550f)),contentAlignment=Alignment.Center){Image(painterResource(R.drawable.mars_brand),null,Modifier.size(230.dp),colorFilter=if(red)ColorFilter.tint(Color.Red,BlendMode.Modulate)else null)}
  MarsNowCard()
  Text(stringResource(R.string.first_site),style=MaterialTheme.typography.headlineMedium)
  Text(stringResource(R.string.manual_privacy),style=MaterialTheme.typography.bodyMedium,color=p.onSurfaceVariant)
  MoreAction(stringResource(R.string.add_site),R.drawable.ic_location,onClick=onAdd)
 }
}
