package de.nativeisland.diag

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

internal val ink=Color(0xff0C0D16)
internal val lilac=Color(0xffC6BCFF)
internal val mist=Color(0xffB9B9D2)
internal val mint=Color(0xff79EDDA)
internal val glass=RoundedCornerShape(26.dp)
internal val glassTheme=darkColorScheme(
    background=ink,surface=ink,primary=lilac,onPrimary=Color(0xff271A53),
    primaryContainer=Color(0xff42386C),secondaryContainer=Color(0xff39355D),
    onSecondaryContainer=Color(0xffE8E3FF),onSurface=Color(0xffF6F4FF),
    onSurfaceVariant=mist,outline=Color(0xff8887A3)
)
internal fun Modifier.pane(featured:Boolean=false)=clip(glass).background(
    Brush.linearGradient(if(featured) listOf(Color(0xff38325C),Color(0xff20223A),Color(0xff1A2936))
    else listOf(Color(0xff212236),Color(0xff181925))))
    .border(1.dp,Brush.linearGradient(listOf(Color.White.copy(.19f),Color.White.copy(.04f),lilac.copy(.14f))),glass)

@Composable internal fun Symbol(id:Int,tint:Color,modifier:Modifier=Modifier) {
    Canvas(modifier.size(24.dp)) {
        scale(size.width/24f,size.height/24f,Offset.Zero) {
            val edge=Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            fun line(x:Float,y:Float,u:Float,v:Float)=drawLine(tint,Offset(x,y),Offset(u,v),1.8f,StrokeCap.Round)
            when(id) {
                0 -> {drawRoundRect(tint,Offset(2f,5f),Size(20f,14f),CornerRadius(7f),edge)
                    drawCircle(tint,2.4f,Offset(8f,12f)); line(15f,10f,15f,14f);line(18f,11f,18f,13f)}
                1 -> for(i in 0..4) {val h=floatArrayOf(2f,6f,9f,4f,6f)[i];line(4f+i*4,12-h,4f+i*4,12+h)}
                2 -> {drawCircle(tint,9f,Offset(12f,12f),style=edge);drawArc(tint,-90f,180f,true,Offset(6f,6f),Size(12f,12f))}
                3 -> {drawCircle(tint,9f,Offset(12f,12f),style=edge);line(12f,11f,12f,16f);drawCircle(tint,1.1f,Offset(12f,7.5f))}
                4 -> for(x in listOf(3f,14f)) for(y in listOf(3f,14f)) drawRoundRect(tint,Offset(x,y),Size(7f,7f),CornerRadius(2f),edge)
                5 -> {drawArc(tint,-135f,285f,false,Offset(4f,4f),Size(16f,16f),style=edge)
                    line(6.4f,2f,6.4f,6.4f);line(6.4f,6.4f,11f,6.4f)}
                6 -> {line(6f,12f,18f,12f);line(13f,7f,18f,12f);line(13f,17f,18f,12f)}
                7 -> {line(3f,8f,21f,8f);line(3f,16f,21f,16f);drawCircle(tint,2.7f,Offset(8f,8f));drawCircle(tint,2.7f,Offset(16f,16f))}
            }
        }
    }
}

@Composable internal fun Dock(tab:Int,english:Boolean,select:(Int)->Unit) {
    val items=if(english) listOf("Home","Motion","Design","About","Events") else listOf("Start","Bewegung","Design","Info","Events")
    Row(Modifier.fillMaxWidth().background(ink).navigationBarsPadding().padding(8.dp,6.dp)) {
        for(i in listOf(0,2,1,4,3)) {
            val active=i==tab
            val color=if(active) lilac else mist
            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable {select(i)}.padding(vertical=5.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Box(Modifier.size(54.dp,32.dp).background(if(active) lilac.copy(.16f) else Color.Transparent,glass),
                    contentAlignment=Alignment.Center){Symbol(i,color)}
                Text(items[i],color=color,fontSize=11.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,maxLines=1)
            }
        }
    }
}

@Composable internal fun Master(english:Boolean,live:Boolean,ready:Boolean,label:String,action:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp,10.dp).pane(true).padding(18.dp,15.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).background(Brush.linearGradient(listOf(lilac,mint)),glass),
            contentAlignment=Alignment.Center){Symbol(0,ink)}
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text("NativeIsland",fontSize=22.sp,letterSpacing=(-.65).sp,fontWeight=FontWeight.Bold)
            val color=if(live) mint else Color(0xffDBD6FF)
            Row(Modifier.background(color.copy(.11f),glass).padding(9.dp,4.dp),verticalAlignment=Alignment.CenterVertically) {
                Canvas(Modifier.size(6.dp)){drawCircle(color)}
                Spacer(Modifier.width(6.dp))
                Text(label,color=color,style=MaterialTheme.typography.labelMedium)
            }
        }
        Switch(live,modifier=Modifier.semantics { contentDescription=if(english)"NativeIsland switch" else "NativeIsland einschalten" },onCheckedChange=action,enabled=live || ready,
            colors=SwitchDefaults.colors(checkedTrackColor=mint,disabledUncheckedTrackColor=Color(0xff35394D),
                disabledUncheckedThumbColor=mist,disabledUncheckedBorderColor=Color(0xff646681)))
    }
}

// Scenery is drawn separately from the interactive contour.
internal fun DrawScope.landscape() {
    val w=size.width
    val h=size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xff171A42),Color(0xff5754A2),Color(0xffF4AEBC),Color(0xff494E93))))
    val sun=Offset(.76f*w,.54f*h)
    drawCircle(Brush.radialGradient(listOf(Color(0xffFFE6BD),Color(0x00FFAA9C)),sun,h*.52f),h*.52f,sun)
    drawCircle(Color(0xffFFF2D6),h*.105f,sun)
    for(i in 1..46) drawCircle(Color.White.copy(.28f+.14f*(i%4)),(.3f+.18f*(i%3))*density,Offset(w*((173*i)%101)/101f,h*((i*23)%49)/100f))
    for(i in 0..3) {
        val ridge=Path().apply {
            moveTo(0f,h)
            for(j in 0..100) {
                val x=j/100f
                val y=.56f+.092f*i+.088f*sin(x*7+i*2)+.052f*sin(x*13+1+i)+.023f*sin(x*31+i)+.009f*cos(x*124)
                lineTo(w*x,h*y)
            }
            lineTo(w,h);close()
        }
        drawPath(ridge,listOf(0xff8274B0,0xff54538F,0xff333365,0xff171B3B).map {Color(it)}[i])
    }
}
