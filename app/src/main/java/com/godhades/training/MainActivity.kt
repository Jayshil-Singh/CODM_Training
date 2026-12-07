package com.godhades.training

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.godhades.training.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.absoluteValue
import kotlin.random.Random

private val Ink = Color(0xFF080D16)
private val Panel = Color(0xFF111B2A)
private val Cyan = Color(0xFF36D7F2)
private val Red = Color(0xFFFF4D5A)
private val Muted = Color(0xFF9BAABD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = TrainingDatabase.get(this).sessionDao()
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary=Cyan, secondary=Red, background=Ink, surface=Panel)) { HadesApp(dao) } }
    }
}
private enum class Page { HOME, MP, BR, SENSITIVITY, STATS }
private data class Drill(val name:String,val detail:String,val mode:String,val seconds:Int=60)
private val mpDrills = listOf(
    Drill("Flick Shot","Snap your thumb to targets and stop accurately.","MP"),
    Drill("Moving Enemy Tracking","Follow a target that changes direction.","MP"),
    Drill("Close-Range Hip-Fire","Practise fast close-range target taps.","MP"),
    Drill("ADS Precision","Practise slower, controlled aimed shots.","MP"),
    Drill("Two-Thumb Coordination","Use the left movement pad while aiming with the right thumb.","MP"),
    Drill("Target Switching","Acquire targets in different positions.","MP")
)
private val brDrills = listOf(
    Drill("Long-Range Precision","Practise deliberate shots on smaller distant targets.","BR"),
    Drill("Sniper Flick","Acquire a distant target with a fast thumb movement.","BR"),
    Drill("Moving Target Lead","Follow moving targets and anticipate direction changes.","BR"),
    Drill("Recoil Pattern Control","Drag against a guided vertical and horizontal recoil path.","BR"),
    Drill("Vehicle Tracking","Follow a fast-moving target across the range.","BR"),
    Drill("Mixed-Range Switching","Switch between near and far target positions.","BR")
)

@Composable fun HadesApp(dao:SessionDao) {
    var page by remember { mutableStateOf(Page.HOME) }
    var active by remember { mutableStateOf<Drill?>(null) }
    val sessions by dao.observeAll().collectAsState(initial=emptyList())
    val scope= rememberCoroutineScope()
    if(active!=null) {
        TrainingScreen(active!!, { active=null }) { hits,shots,best ->
            scope.launch { dao.insert(TrainingSession(mode=active!!.mode,exercise=active!!.name,durationSeconds=active!!.seconds,hits=hits,shots=shots,bestReactionMs=best)); active=null }
        }
        return
    }
    Scaffold(containerColor=Ink,bottomBar={
        NavigationBar(containerColor=Panel) {
            listOf(Page.HOME to Icons.Default.Home,Page.MP to Icons.Default.SportsEsports,Page.BR to Icons.Default.Explore,Page.SENSITIVITY to Icons.Default.Tune,Page.STATS to Icons.Default.BarChart).forEach { (p,ic) ->
                NavigationBarItem(selected=page==p,onClick={page=p},icon={Icon(ic,null)},label={Text(p.name.lowercase().replaceFirstChar{it.uppercase()})})
            }
        }
    }) { pad -> Box(Modifier.padding(pad).fillMaxSize()) {
        when(page) {
            Page.HOME -> HomeScreen(sessions,{page=Page.MP},{page=Page.BR})
            Page.MP -> DrillList("MULTIPLAYER TRAINING",mpDrills){active=it}
            Page.BR -> DrillList("BATTLE ROYALE TRAINING",brDrills){active=it}
            Page.SENSITIVITY -> SensitivityScreen(dao)
            Page.STATS -> StatsScreen(sessions)
        }
    } }
}
@Composable fun ScreenColumn(title:String,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Text("GOD HADES",color=Cyan,fontSize=13.sp,fontWeight=FontWeight.Black,letterSpacing=3.sp)
        Text(title,color=Color.White,fontSize=25.sp,fontWeight=FontWeight.ExtraBold)
        content()
    }
}
@Composable fun PanelCard(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun StatTile(label:String,value:String,modifier:Modifier=Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Panel).padding(12.dp)) { Text(label,color=Muted,fontSize=10.sp); Text(value,color=Cyan,fontWeight=FontWeight.Bold,fontSize=22.sp) }
}
@Composable fun HomeScreen(sessions:List<TrainingSession>,onMP:()->Unit,onBR:()->Unit) {
    val shots=sessions.sumOf{it.shots}; val hits=sessions.sumOf{it.hits}; val acc=if(shots==0)0 else hits*100/shots
    ScreenColumn("TRAINING COMMAND CENTER") {
        PanelCard { Text("2-THUMB PLAYER PROFILE",color=Cyan,fontWeight=FontWeight.Bold); Text("GYROSCOPE OFF  •  MP + BR BALANCED",color=Color.White); Text("Offline drills, local records, sensitivity presets.",color=Muted) }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { StatTile("SESSIONS",sessions.size.toString(),Modifier.weight(1f)); StatTile("MINUTES",(sessions.sumOf{it.durationSeconds}/60).toString(),Modifier.weight(1f)); StatTile("ACCURACY","$acc%",Modifier.weight(1f)) }
        ModeCard("MULTIPLAYER RANKED","Flicks • tracking • hip-fire • ADS • thumb coordination",Cyan,onMP)
        ModeCard("BATTLE ROYALE RANKED","Long-range • sniper • moving targets • recoil path",Red,onBR)
        val tier = when { sessions.size >= 50 && acc >= 75 -> "LEGENDARY"; sessions.size >= 25 -> "MASTER"; sessions.size >= 10 -> "VETERAN"; sessions.size >= 3 -> "OPERATOR"; else -> "RECRUIT" }
        val nextTarget = when(tier) { "RECRUIT" -> 3; "OPERATOR" -> 10; "VETERAN" -> 25; "MASTER" -> 50; else -> 50 }
        PanelCard { Text("COMBAT TRAINING PROGRESSION",color=Cyan,fontWeight=FontWeight.Bold); Text("RANK: $tier",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.ExtraBold); Text("${sessions.size} completed sessions • next milestone: $nextTarget sessions",color=Muted,fontSize=12.sp); LinearProgressIndicator(progress={ (sessions.size.toFloat()/nextTarget).coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth()) }
        PanelCard { Text("DAILY 22-MINUTE ROUTINE",color=Cyan,fontWeight=FontWeight.Bold); Text("5 min MP flick + 5 min MP tracking"); Text("5 min BR precision + 5 min BR moving targets"); Text("2 min review stats and adjust one setting"); Text("Prioritise clean hits and repeatable control over speed.",color=Muted,fontSize=12.sp) }
    }
}
@Composable fun ModeCard(title:String,subtitle:String,color:Color,onClick:()->Unit) {
    PanelCard { Text(title,color=color,fontWeight=FontWeight.ExtraBold,fontSize=17.sp); Text(subtitle,color=Muted,fontSize=12.sp); Button(onClick=onClick,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=color,contentColor=Ink)){Text("ENTER TRAINING")} }
}
@Composable fun DrillList(title:String,drills:List<Drill>,onSelect:(Drill)->Unit) {
    ScreenColumn(title) { Text("Choose a drill. Sessions run on-device and save to local history.",color=Muted); drills.forEach { d ->
        PanelCard { Text(d.name,color=Color.White,fontWeight=FontWeight.Bold,fontSize=17.sp); Text(d.detail,color=Muted,fontSize=13.sp); Button(onClick={onSelect(d)},modifier=Modifier.fillMaxWidth()){Text("START ${d.secon
@Composable fun TrainingScreen(drill:Drill,onExit:()->Unit,onSave:(Int,Int,Long)->Unit) {
    var remaining by remember { mutableIntStateOf(drill.seconds) }
    var hits by remember { mutableIntStateOf(0) }
    var shots by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf(Offset(.5f,.5f)) }
    var startAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var best by remember { mutableLongStateOf(Long.MAX_VALUE) }
    var ended by remember { mutableStateOf(false) }
    var ads by remember { mutableStateOf(false) }
    var recoilProgress by remember { mutableFloatStateOf(0f) }
    var movement by remember { mutableStateOf(Offset.Zero) }
    var difficulty by remember { mutableFloatStateOf(2f) }
    var targetSpeed by remember { mutableFloatStateOf(1.2f) }
    var patternIndex by remember { mutableIntStateOf(0) }
    var weaponIndex by remember { mutableIntStateOf(0) }
    val patterns = listOf("ZIGZAG", "HORIZONTAL", "VERTICAL", "RANDOM")
    val weapons = listOf("ASSAULT RIFLE", "SMG", "LMG", "SHOTGUN", "SNIPER")
    val recoilPaths = listOf(
        listOf(Offset(.50f,.82f),Offset(.53f,.68f),Offset(.47f,.55f),Offset(.55f,.43f),Offset(.48f,.30f),Offset(.57f,.17f)),
        listOf(Offset(.50f,.82f),Offset(.58f,.70f),Offset(.43f,.58f),Offset(.59f,.45f),Offset(.42f,.31f),Offset(.62f,.17f)),
        listOf(Offset(.50f,.82f),Offset(.50f,.70f),Offset(.51f,.57f),Offset(.50f,.44f),Offset(.49f,.31f),Offset(.50f,.17f)),
        listOf(Offset(.50f,.82f),Offset(.55f,.68f),Offset(.45f,.55f),Offset(.56f,.43f),Offset(.44f,.30f),Offset(.55f,.17f)),
        listOf(Offset(.50f,.82f),Offset(.50f,.72f),Offset(.50f,.62f),Offset(.50f,.52f),Offset(.50f,.42f),Offset(.50f,.32f))
    )
    val moving = drill.name.contains("Moving") || drill.name.contains("Vehicle") || drill.name.contains("Tracking") || drill.name.contains("Flick") || drill.name.contains("Switching") || drill.name.contains("Precision")
    val recoil = drill.name.contains("Recoil")
    val coordination = drill.name.contains("Coordination")
    LaunchedEffect(Unit) { while(remaining>0){ delay(1000); remaining-- }; ended=true }
    LaunchedEffect(moving,ended,patternIndex,targetSpeed) {
        var step=0
        while(moving && !ended) {
            delay((520f / targetSpeed).toLong().coerceAtLeast(100L))
            step++
            val amp=(.12f + difficulty*.025f).coerceAtMost(.23f)
            target = when(patterns[patternIndex]) {
                "HORIZONTAL" -> Offset(if(step%2==0) .5f+amp else .5f-amp, target.y)
                "VERTICAL" -> Offset(target.x, if(step%2==0) .5f+amp else .5f-amp)
                "RANDOM" -> Offset(Random.nextFloat()*.72f+.14f,Random.nextFloat()*.64f+.18f)
                else -> Offset((.5f + if(step%2==0) amp else -amp).coerceIn(.12f,.88f),
                    (.25f + (step%4)*.16f).coerceIn(.16f,.84f))
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Ink).padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)){ Text(drill.name,color=Color.White,fontWeight=FontWeight.Bold); Text(if(ads)"ADS PRECISION" else "HIP-FIRE",color=Cyan,fontSize=10.sp) }
            Text("${remaining}s",color=Cyan,fontSize=20.sp,fontWeight=FontWeight.Bold)
            TextButton(onClick=onExit){Text("EXIT")}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("Hits $hits  •  Shots $shots",color=Muted)
            if(!recoil && !coordination) TextButton(onClick={ads=!ads}){Text(if(ads)"HIP-FIRE" else "ADS")}
        }
        if(!ended && (moving || recoil)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(horizontal=12.dp, vertical=6.dp)) {
                if(moving) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("TARGET PATTERN",color=Muted,fontSize=11.sp)
                        TextButton(onClick={patternIndex=(patternIndex+1)%patterns.size}){Text(patterns[patternIndex])}
                    }
                    Text("Target speed  ${"%.1f".format(targetSpeed)}x",color=Color.White,fontSize=11.sp)
                    Slider(value=targetSpeed,onValueChange={targetSpeed=it},valueRange=.5f..2.5f)
                }
                if(recoil) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("WEAPON RECOIL PROFILE",color=Muted,fontSize=11.sp)
                        TextButton(onClick={weaponIndex=(weaponIndex+1)%weapons.size}){Text(weapons[weaponIndex])}
                    }
                }
                Text("Difficulty  ${difficulty.toInt()}/5",color=Color.White,fontSize=11.sp)
                Slider(value=difficulty,onValueChange={difficulty=it},valueRange=1f..5f)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF14263A),Ink)))) {
            Canvas(Modifier.fillMaxSize()) {
                for(i in 1..5) {
                    drawLine(Color(0x2236D7F2),Offset(size.width*i/6,0f),Offset(size.width*i/6,size.height),1f)
                    drawLine(Color(0x2236D7F2),Offset(0f,size.height*i/6),Offset(size.width,size.height*i/6),1f)
                }
                if(!recoil && !coordination) {
                    val c=Offset(target.x*size.width,target.y*size.height)
                    val radius=(48f - difficulty*4f) * if(ads).72f else 1f
                    drawCircle(Cyan,radius,c,style=androidx.compose.ui.graphics.drawscope.Stroke(4f))
                    drawCircle(Red,5f,c)
                    drawLine(Cyan,Offset(c.x-50,c.y),Offset(c.x+50,c.y),2f)
                    drawLine(Cyan,Offset(c.x,c.y-50),Offset(c.x,c.y+50),2f)
                }
                if(recoil) {
                    val path=recoilPaths[weaponIndex]
                    for(i in 0 until path.lastIndex) drawLine(Cyan,
                        Offset(path[i].x*size.width,path[i].y*size.height),
                        Offset(path[i+1].x*size.width,path[i+1].y*size.height),5f)
                    val point=path[recoilProgress.toInt().coerceIn(0,path.lastIndex)]
                    drawCircle(Red,12f,Offset(point.x*size.width,point.y*size.height))
                }
                if(coordination) {
                    drawCircle(Cyan,38f,Offset(size.width*.78f,size.height*.35f),style=androidx.compose.ui.graphics.drawscope.Stroke(4f))
                    drawCircle(Red,7f,Offset(size.width*.78f,size.height*.35f))
                    drawCircle(Color(0x5536D7F2),75f,Offset(size.width*.20f,size.height*.78f))
                    drawCircle(Cyan,25f,Offset(size.width*.20f+movement.x,size.height*.78f+movement.y),style=androidx.compose.ui.graphics.drawscope.Stroke(3f))
                }
            }
            if(!recoil && !coordination) {
                Box(Modifier.fillMaxSize().pointerInput(ended,target,ads,difficulty) {
                    detectTapGestures { point ->
                        if(!ended) {
                            shots++
                            val dx=point.x-target.x*size.width; val dy=point.y-target.y*size.height
                            val radius=(if(ads)48f else 68f) - difficulty*3f
                            if(hypot(dx,dy)<radius) {
                                hits++
                                val interval=System.currentTimeMillis()-startAt
                                if(interval>0) best=minOf(best,interval)
                                target=Offset(Random.nextFloat()*.72f+.14f,Random.nextFloat()*.64f+.18f)
                                startAt=System.currentTimeMillis()
                            }
                        }
                    }
                })
            }
            if(recoil) {
                Box(Modifier.fillMaxSize().pointerInput(ended,recoilProgress) {
                    detectDragGestures(onDrag={change,drag ->
                        change.consume()
                        if(!ended) recoilProgress=(recoilProgress + (drag.y.absoluteValue/90f).coerceAtLeast(.04f)).coerceAtMost(5f)
                    },onDragEnd={
                        shots++
                        if(recoilProgress>=4.7f) hits++
                        recoilProgress=0f
                    })
                })
                Text("Drag along the selected weapon path. Complete the pattern without lifting too early.",
                    Modifier.align(Alignment.BottomCenter).padding(12.dp),color=Muted,fontSize=11.sp)
            }
            if(coordination) {
                Box(Modifier.align(Alignment.BottomStart).size(150.dp).padding(8.dp).pointerInput(Unit) {
                    detectDragGestures(onDrag={change,drag->change.consume();movement=Offset((movement.x+drag.x).coerceIn(-45f,45f),(movement.y+drag.y).coerceIn(-45f,45f))},onDragEnd={movement=Offset.Zero})
                })
                Box(Modifier.align(Alignment.TopEnd).fillMaxSize(.48f).pointerInput(ended) {
                    detectTapGestures { if(!ended){shots++;hits++;startAt=System.currentTimeMillis()} }
                })
                Text("LEFT THUMB: MOVE  •  RIGHT THUMB: AIM/TAP",Modifier.align(Alignment.BottomCenter).padding(8.dp),color=Muted,fontSize=10.sp)
            }
            if(ended) {
                Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(16.dp)).background(Panel).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text("DRILL COMPLETE",color=Cyan,fontWeight=FontWeight.Black)
                    Text("$hits / $shots successful actions",color=Color.White,fontSize=20.sp)
                    Text("Accuracy / completion: ${if(shots==0)0 else hits*100/shots}%",color=Muted)
                    Button(onClick={onSave(hits,shots,if(best==Long.MAX_VALUE)0 else best)}){Text("SAVE SESSION")}
                }
            }
        }
        Text(if(recoil)"Weapon-specific guide is a practice pattern, not a measured CODM weapon recoil model." else if(coordination)"Left thumb moves the pad; right thumb taps the target zone." else "Tap targets. Difficulty changes target size; speed and movement pattern are adjustable.",color=Muted,fontSize=10.sp,textAlign=TextAlign.Center)
    }
}

Align=TextAlign.Center)
    }
}

@Composable fun SensitivityScreen(dao:SessionDao) {
    var camera by remember{mutableFloatStateOf(90f)};var firing by remember{mutableFloatStateOf(85f)}
    var ads by remember{mutableFloatStateOf(95f)};var tactical by remember{mutableFloatStateOf(100f)};var sniper by remember{mutableFloatStateOf(55f)}
    var name by remember{mutableStateOf("My 2-Thumb Profile")}
    val profiles by dao.observeProfiles().collectAsState(initial=emptyList())
    val scope= rememberCoroutineScope()
    ScreenColumn("SENSITIVITY LAB") {
        PanelCard { Text("2-FINGER • GYROSCOPE OFF",color=Cyan,fontWeight=FontWeight.Bold);Text("Use these as adjustable test values only. They do not change CODM automatically. Tune one setting at a time in the game training range.",color=Muted,fontSize=12.sp) }
        SensSlider("Camera",camera){camera=it};SensSlider("Firing",firing){firing=it};SensSlider("ADS",ads){ads=it};SensSlider("Tactical scope",tactical){tactical=it};SensSlider("Sniper scope",sniper){sniper=it}
        PanelCard {
            OutlinedTextField(value=name,onValueChange={name=it},label={Text("Profile name")},singleLine=true)
            Button(onClick={scope.launch { dao.saveProfile(SensitivityProfile(name.trim().ifBlank{"My Profile"},camera.toInt(),firing.toInt(),ads.toInt(),tactical.toInt(),sniper.toInt())) }},modifier=Modifier.fillMaxWidth()){Text("SAVE PROFILE ON DEVICE")}
        }
        Text("SAVED PROFILES",color=Cyan,fontWeight=FontWeight.Bold)
        if(profiles.isEmpty())Text("No saved profiles yet.",color=Muted)
        profiles.forEach { p ->
            PanelCard {
                Text(p.name,color=Color.White,fontWeight=FontWeight.Bold)
                Text("Camera ${p.camera} • Firing ${p.firing} • ADS ${p.ads}",color=Muted,fontSize=12.sp)
                Text("Tactical ${p.tactical} • Sniper ${p.sniper}",color=Muted,fontSize=12.sp)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick={camera=p.camera.toFloat();firing=p.firing.toFloat();ads=p.ads.toFloat();tactical=p.tactical.toFloat();sniper=p.sniper.toFloat()}){Text("LOAD")}
                    OutlinedButton(onClick={scope.launch{dao.deleteProfile(p.name)}}){Text("DELETE")}
                }
            }
        }
    }
}
@Composable fun SensSlider(label:String,value:Float,onValue:(Float)->Unit) {
    PanelCard { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(label,color=Color.White,fontWeight=FontWeight.SemiBold);Text(value.toInt().toString(),color=Cyan,fontWeight=FontWeight.Bold)};Slider(value=value,onValueChange=onValue,valueRange=1f..300f) }
}
@Composable fun StatsScreen(sessions:List<TrainingSession>) {
    val shots=sessions.sumOf{it.shots};val hits=sessions.sumOf{it.hits};val acc=if(shots==0)0 else hits*100/shots
    val mp=sessions.count{it.mode=="MP"};val br=sessions.count{it.mode=="BR"}
    ScreenColumn("PERFORMANCE INTELLIGENCE") {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){StatTile("ACCURACY","$acc%",Modifier.weight(1f));StatTile("HITS",hits.toString(),Modifier.weight(1f));StatTile("SHOTS",shots.toString(),Modifier.weight(1f))}
        PanelCard { Text("MODE BALANCE",color=Cyan,fontWeight=FontWeight.Bold);Text("MP sessions: $mp");Text("BR sessions: $br");Text("Training time: ${sessions.sumOf{it.durationSeconds}/60} minutes") }
        Text("SESSION HISTORY",color=Cyan,fontWeight=FontWeight.Bold)
        if(sessions.isEmpty())Text("Complete a drill to start building your statistics.",color=Muted)
        sessions.take(60).forEach{s->PanelCard{Text("${s.mode} • ${s.exercise}",color=Color.White,fontWeight=FontWeight.Bold);Text("${s.hits}/${s.shots} • ${s.accuracy.toInt()}% • ${s.durationSeconds}s",color=Muted,fontSize=12.sp);if(s.bestReactionMs>0)Text("Best recorded hit interval: ${s.bestReactionMs} ms",color=Cyan,fontSize=11.sp)}}
    }
}
