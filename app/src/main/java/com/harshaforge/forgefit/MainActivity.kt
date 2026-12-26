package com.harshaforge.forgefit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.harshaforge.forgefit.data.*
import com.harshaforge.forgefit.ui.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ForgeFitApp() } }
}

private val bg = Color(0xFFF5F5F1)
private val ink = Color(0xFF20251F)
private val muted = Color(0xFF74796F)
private val green = Color(0xFF376B46)
private val lime = Color(0xFFD5EF88)
private val cardShape = RoundedCornerShape(22.dp)

@Composable fun ForgeFitApp(vm: ForgeViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    var tab by remember { mutableStateOf("Home") }
    var activeSession by remember { mutableStateOf<WorkoutSession?>(null) }
    MaterialTheme(colorScheme = lightColorScheme(primary=green, secondary=Color(0xFF91AB6E), background=bg, surface=Color.White, onSurface=ink)) {
        Surface(Modifier.fillMaxSize(), color=bg) {
            if (s.profile == null) LoadingScreen() else if (activeSession != null) WorkoutRunner(s, activeSession!!, vm, onDone={ activeSession=null }, onBack={ activeSession=null })
            else Scaffold(containerColor=bg, bottomBar={ NavigationBar(containerColor=Color.White) {
                listOf("Home" to Icons.Default.Home, "Workout" to Icons.Default.FitnessCenter, "Progress" to Icons.Default.Insights, "Profile" to Icons.Default.Person).forEach { (label,icon) ->
                    NavigationBarItem(selected=tab==label, onClick={tab=label}, icon={ Icon(icon,null) }, label={Text(label)}, colors=NavigationBarItemDefaults.colors(selectedIconColor=green, selectedTextColor=green, indicatorColor=lime.copy(alpha=.42f)))
                }
            } }) { pad -> Box(Modifier.fillMaxSize().padding(pad)) { when(tab) {
                "Home" -> HomeScreen(s, vm, onWorkout={ tab="Workout" })
                "Workout" -> WorkoutScreen(s, vm, onStart={activeSession=it})
                "Progress" -> ProgressScreen(s, vm)
                else -> ProfileScreen(s.profile!!, vm)
            } } }
        }
    }
}

@Composable private fun LoadingScreen() { Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color=green) } }

@Composable private fun HomeScreen(s: ForgeState, vm: ForgeViewModel, onWorkout:()->Unit) {
    val profile=s.profile!!; val log=s.log ?: DailyLog(LocalDate.now().toString()); val day=LocalDate.now().dayOfWeek
    val (title, focus)=workoutFor(day); val exercises=s.exercises.filter{it.day==day.name.lowercase().replaceFirstChar{c->c.uppercase()}}
    LazyColumn(contentPadding=PaddingValues(20.dp), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.Top) {
            Column { Text("FORGEFIT", color=green, style=MaterialTheme.typography.labelLarge, fontWeight=FontWeight.ExtraBold, letterSpacing=2.sp); Text("${LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE -- MMM d"))}", color=muted, style=MaterialTheme.typography.bodyMedium) }
            Text("DAY ${programDay(profile)} / 182", color=muted, style=MaterialTheme.typography.labelMedium)
        } }
        item { Column(Modifier.fillMaxWidth().background(ink, cardShape).padding(22.dp)) {
            Text("GOOD MORNING, ${profile.name.uppercase()}.", color=lime, style=MaterialTheme.typography.labelMedium, fontWeight=FontWeight.Bold)
            Text("Make today count.", color=Color.White, style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.Bold, modifier=Modifier.padding(top=5.dp))
            Text("Today's focus -- $focus", color=Color.White.copy(alpha=.72f), modifier=Modifier.padding(top=7.dp))
            Row(Modifier.padding(top=20.dp), horizontalArrangement=Arrangement.spacedBy(22.dp)) {
                Column { Text("CURRENT WEIGHT", color=Color.White.copy(alpha=.58f), style=MaterialTheme.typography.labelSmall); Text("${(log.weightKg ?: profile.startingWeightKg).fmt()} kg", color=Color.White, style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold) }
                Column { Text("PROGRAM", color=Color.White.copy(alpha=.58f), style=MaterialTheme.typography.labelSmall); Text("${(s.logs.count{it.workoutDone}/182.0*100).toInt()}%", color=Color.White, style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold) }
            }
        } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { MetricCard("STEPS", "${log.steps}", "${profile.stepsTarget}", log.steps.toFloat()/profile.stepsTarget.coerceAtLeast(1), Modifier.weight(1f)); MetricCard("WATER", "${(log.waterMl/1000.0).fmt()}", "${(profile.waterTargetMl/1000.0).fmt()} L", log.waterMl.toFloat()/profile.waterTargetMl.coerceAtLeast(1), Modifier.weight(1f)) } }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) { Text("Today's workout", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold); TextButton(onClick=onWorkout){Text("View plan ->", color=green)} } }
        item { Column(Modifier.fillMaxWidth().background(Color.White, cardShape).clickable{onWorkout()}.padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) { Column { Text("$title day", style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.Bold); Text(if(exercises.isEmpty()) "Recovery and a gentle walk" else "${exercises.size} exercises -- about 60 min", color=muted, modifier=Modifier.padding(top=4.dp)) }; Icon(Icons.Default.ArrowForward, null, tint=green) }
            Button(onClick=onWorkout, modifier=Modifier.fillMaxWidth().padding(top=14.dp), colors=ButtonDefaults.buttonColors(containerColor=green), shape=RoundedCornerShape(14.dp)) { Text(if(exercises.isEmpty()) "Open today's plan" else "Start workout") }
        } }
        item { Text("DAILY CHECK-IN", color=muted, style=MaterialTheme.typography.labelLarge, fontWeight=FontWeight.Bold, letterSpacing=1.sp) }
        item { Column(Modifier.fillMaxWidth().background(Color.White, cardShape).padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            QuickNumber("Steps", log.steps.toString(), "steps") { vm.updateLog{it.copy(steps=it.steps+1000)} }
            QuickNumber("Water", "${log.waterMl}", "ml") { vm.updateLog{it.copy(waterMl=(it.waterMl+250).coerceAtMost(profile.waterTargetMl*2))} }
            QuickNumber("Sleep", "${log.sleepHours.fmt()}", "hours") { vm.updateLog{it.copy(sleepHours=(it.sleepHours+0.5).coerceAtMost(14.0))} }
        } }
        item { Text("Tap + to add 1,000 steps, 250 ml water or 30 minutes sleep.", color=muted, style=MaterialTheme.typography.bodySmall) }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable private fun MetricCard(label:String, value:String, target:String, progress:Float, modifier:Modifier=Modifier) {
    Column(modifier.background(Color.White, cardShape).padding(15.dp)) { Text(label, color=muted, style=MaterialTheme.typography.labelSmall, fontWeight=FontWeight.Bold); Text(value, style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold, modifier=Modifier.padding(top=4.dp)); Text("/ $target", color=muted, style=MaterialTheme.typography.bodySmall); LinearProgressIndicator(progress={progress.coerceIn(0f,1f)}, modifier=Modifier.fillMaxWidth().padding(top=12.dp), color=green, trackColor=green.copy(alpha=.12f)) }
}

@Composable private fun QuickNumber(label:String,value:String,unit:String,onAdd:()->Unit) { Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) { Text(label,Modifier.weight(1f), fontWeight=FontWeight.Medium); Text("$value $unit",color=muted); IconButton(onClick=onAdd){Icon(Icons.Default.AddCircle,null,tint=green)} } }

@Composable private fun WorkoutScreen(s: ForgeState, vm: ForgeViewModel, onStart:(WorkoutSession)->Unit) {
    val day=LocalDate.now().dayOfWeek; val dayName=day.name.lowercase().replaceFirstChar{it.uppercase()}; val (title,focus)=workoutFor(day); val exercises=s.exercises.filter{it.day==dayName}
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { Column(Modifier.fillMaxWidth().background(ink,cardShape).padding(20.dp)) { Text("TODAY - $dayName",color=lime,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold); Text(title, color=Color.White,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=5.dp)); Text(focus,color=Color.White.copy(alpha=.75f),modifier=Modifier.padding(top=4.dp)); if(exercises.isNotEmpty()) Button(onClick={ vm.startWorkout(dayName){ onStart(it) } }, modifier=Modifier.fillMaxWidth().padding(top=16.dp), colors=ButtonDefaults.buttonColors(containerColor=lime), shape=RoundedCornerShape(14.dp)){Text("Start workout",color=ink,fontWeight=FontWeight.Bold)} else Text("Recovery day - aim for an easy walk and comfortable mobility",color=Color.White.copy(alpha=.8f),modifier=Modifier.padding(top=16.dp)) } }
        item{ Text("THIS WEEK",color=muted,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,letterSpacing=1.sp) }
        items(listOf("Monday" to "Pull -- Back width & biceps", "Tuesday" to "Push -- Chest, shoulders & triceps", "Wednesday" to "Lower A -- Legs & core", "Thursday" to "Active recovery -- Walk & mobility", "Friday" to "Upper -- V-taper focus", "Saturday" to "Lower B -- Legs, glutes & core", "Sunday" to "Rest -- Weekly assessment")) { (d,desc)->
            val count=s.exercises.count{it.day==d}; Column(Modifier.fillMaxWidth().background(Color.White,cardShape).padding(16.dp)) { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(d,fontWeight=FontWeight.Bold);Text(if(d==dayName) "TODAY" else if(count==0) "RECOVERY" else "$count EXERCISES",color=green,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold)}; Text(desc,color=muted,modifier=Modifier.padding(top=4.dp)) }
        }
        if(exercises.isNotEmpty()) { item{ Text("TODAY'S EXERCISES",color=muted,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,letterSpacing=1.sp) }; items(exercises){ExerciseCard(it)} }
        item{ Text("First two weeks: use fewer working sets if needed while you rebuild training tolerance. Any pain is a stop signal.",color=muted,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(vertical=8.dp)) }
    }
}

@Composable private fun ExerciseCard(e:ExerciseTemplate) { Row(Modifier.fillMaxWidth().background(Color.White,cardShape).padding(15.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(e.name,fontWeight=FontWeight.SemiBold);Text("${e.focus} -- ${e.sets} -- ${e.repMin}-${e.repMax} reps",color=muted,style=MaterialTheme.typography.bodySmall)};Text(if(e.bodyweight) "Bodyweight" else e.startingLoadKg?.let{"${it.fmt()} kg"}?:"Calibrate",color=green,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold)} }

@Composable private fun WorkoutRunner(s:ForgeState,session:WorkoutSession,vm:ForgeViewModel,onDone:()->Unit,onBack:()->Unit){
    val exercises=s.exercises.filter{it.day==session.day}; var exIndex by remember{mutableIntStateOf(0)}; var setNumber by remember{mutableIntStateOf(1)}; var reps by remember{mutableStateOf("")}; var weight by remember{mutableStateOf("")}; var rir by remember{mutableIntStateOf(2)}; var effort by remember{mutableStateOf("Normal")}; var message by remember{mutableStateOf<String?>(null)}; val scope= rememberCoroutineScope(); val ex=exercises.getOrNull(exIndex)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(15.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){TextButton(onClick=onBack){Text("- Workout")};Text("${session.day.uppercase()} -- EXERCISE ${exIndex+1} OF ${exercises.size}",color=muted,style=MaterialTheme.typography.labelSmall,modifier=Modifier.align(Alignment.CenterVertically))}
        if(ex==null){Text("Workout complete",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold); Button(onClick={vm.completeWorkout(session);onDone()},Modifier.fillMaxWidth()){Text("Finish session")}} else {
            Text("${ex.day} day",color=green,fontWeight=FontWeight.Bold);Text(ex.name,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold);Text("${ex.focus} -- ${ex.sets} sets -- ${ex.repMin}-${ex.repMax} reps",color=muted)
            Card(colors=CardDefaults.cardColors(containerColor=Color.White),shape=cardShape){Column(Modifier.padding(17.dp)){Text("PREVIOUS SESSION",color=muted,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold);Text(if(ex.startingLoadKg!=null) "Starting load: ${ex.startingLoadKg.fmt()} kg -- adjust to a controlled, comfortable load." else "Calibration exercise -- start light and choose a load with clean, controlled reps.",modifier=Modifier.padding(top=6.dp))}}
            Text("SET $setNumber OF ${ex.sets}",color=green,fontWeight=FontWeight.Bold)
            Field("Weight (kg)",weight,{weight=it},KeyboardType.Decimal);Field("Actual reps",reps,{reps=it},KeyboardType.Number)
            Text("Reps in reserve (RIR)",fontWeight=FontWeight.SemiBold);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(0,1,2,3).forEach{n->FilterChip(selected=rir==n,onClick={rir=n},label={Text(if(n==3)"3+" else "$n")})}}
            Text("How did it feel?",fontWeight=FontWeight.SemiBold);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Easy","Normal","Hard","Pain").forEach{v->FilterChip(selected=effort==v,onClick={effort=v},label={Text(v)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=if(v=="Pain")Color(0xFFFFD8D3) else lime.copy(alpha=.7f)))} }
            if(effort=="Pain") Text("Stop this exercise. Do not push through pain.",color=Color(0xFFB3261E),fontWeight=FontWeight.Bold)
            message?.let{Text(it,color=green,style=MaterialTheme.typography.bodySmall)}
            Button(onClick={val w=weight.toDoubleOrNull()?:0.0;val r=reps.toIntOrNull()?:0;if(r<=0)return@Button;scope.launch{vm.saveSet(session.id,ex,setNumber,w,r,rir,effort);if(setNumber<ex.sets){setNumber++;weight="";reps=""}else{val sets=vm.sessionSets(session.id).filter{it.exerciseTemplateId==ex.id};message=progressHint(sets.minOfOrNull{it.reps}?:r,ex.repMin,ex.repMax,w,ex.sets,sets.size>=ex.sets&&sets.all{it.reps>=ex.repMax});if(exIndex+1<exercises.size){exIndex++;setNumber=1;weight="";reps="";effort="Normal"}else exIndex=exercises.size}}}, enabled=effort!="Pain",modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp)){Text(if(setNumber<ex.sets) "Save set $setNumber" else if(exIndex+1==exercises.size) "Complete exercise" else "Next exercise")}
            TextButton(onClick={if(exIndex+1<exercises.size){exIndex++;setNumber=1;weight="";reps="";message=null}else exIndex=exercises.size},modifier=Modifier.fillMaxWidth()){Text("Skip exercise")}
            Text("Exercise progression is guidance, not a requirement. Keep form comfortable and stop if anything hurts.",color=muted,style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable private fun ProgressScreen(s:ForgeState,vm:ForgeViewModel){var weight by remember{mutableStateOf("")};var waist by remember{mutableStateOf("")};var biceps by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};val profile=s.profile!!;val latest=s.measurements.firstOrNull{it.weightKg!=null};val start=profile.startingWeightKg;val current=latest?.weightKg?:profile.startingWeightKg
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){item{ScreenHeading("Progress","Measure trends, not single days")};item{Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){InfoCard("START", "${start.fmt()} kg",Modifier.weight(1f));InfoCard("LATEST", "${current.fmt()} kg",Modifier.weight(1f));InfoCard("CHANGE", "${(current-start).fmt()} kg",Modifier.weight(1f))}};item{Column(Modifier.fillMaxWidth().background(Color.White,cardShape).padding(17.dp)){Text("182 DAY JOURNEY",color=muted,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold);Text("Day ${programDay(profile)} -- target range ${profile.targetWeightKg.fmt()} kg (provisional)",fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=5.dp));Text("Your six month weight range is a guide, not a deadline. Track weekly averages and how you feel.",color=muted,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(top=7.dp))}};item{Text("WEEKLY CHECK-IN",color=muted,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,letterSpacing=1.sp)};item{Column(Modifier.fillMaxWidth().background(Color.White,cardShape).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Field("Weight (kg)",weight,{weight=it},KeyboardType.Decimal);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Field("Waist (cm)",waist,{waist=it},KeyboardType.Decimal,Modifier.weight(1f));Field("Biceps (cm)",biceps,{biceps=it},KeyboardType.Decimal,Modifier.weight(1f))};Field("Notes",note,{note=it});Button(onClick={vm.saveMeasurement(weight.toDoubleOrNull(),waist.toDoubleOrNull(),biceps.toDoubleOrNull(),note);weight="";waist="";biceps="";note=""},modifier=Modifier.fillMaxWidth()){Text("Save check-in")}}};item{Text("HISTORY",color=muted,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,letterSpacing=1.sp)};items(s.measurements){m->Row(Modifier.fillMaxWidth().background(Color.White,cardShape).padding(15.dp),horizontalArrangement=Arrangement.SpaceBetween){Column{Text(m.date,fontWeight=FontWeight.SemiBold);Text(listOfNotNull(m.waistCm?.let{"Waist ${it.fmt()} cm"},m.bicepsCm?.let{"Biceps ${it.fmt()} cm"},m.note.takeIf{it.isNotBlank()}).joinToString(" -- "),color=muted,style=MaterialTheme.typography.bodySmall)};Text(m.weightKg?.let{"${it.fmt()} kg"}?:"-",color=green,fontWeight=FontWeight.Bold)}}} }

@Composable private fun ProfileScreen(profile:Profile,vm:ForgeViewModel){var name by remember(profile){mutableStateOf(profile.name)};var age by remember(profile){mutableStateOf(profile.age.toString())};var height by remember(profile){mutableStateOf(profile.heightCm.fmt())};var startWeight by remember(profile){mutableStateOf(profile.startingWeightKg.fmt())};var target by remember(profile){mutableStateOf(profile.targetWeightKg.fmt())};var steps by remember(profile){mutableStateOf(profile.stepsTarget.toString())};var water by remember(profile){mutableStateOf(profile.waterTargetMl.toString())};var sleep by remember(profile){mutableStateOf(profile.sleepTargetHours.fmt())};var workout by remember(profile){mutableStateOf(profile.workoutTime)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){ScreenHeading("Profile","Your plan, tuned to you");Text("PERSONAL DETAILS",color=muted,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,letterSpacing=1.sp);Field("Name",name,{name=it});Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Field("Age",age,{age=it},KeyboardType.Number,Modifier.weight(1f));Field("Height (cm)",height,{height=it},KeyboardType.Decimal,Modifier.weight(1f))};Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Field("Starting weight (kg)",startWeight,{startWeight=it},KeyboardType.Decimal,Modifier.weight(1f));Field("Target guide (kg)",target,{target=it},KeyboardType.Decimal,Modifier.weight(1f))};Field("Workout time",workout,{workout=it});Text("DAILY TARGETS",color=muted,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,letterSpacing=1.sp,modifier=Modifier.padding(top=8.dp));Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Field("Steps",steps,{steps=it},KeyboardType.Number,Modifier.weight(1f));Field("Water (ml)",water,{water=it},KeyboardType.Number,Modifier.weight(1f))};Field("Sleep (hours)",sleep,{sleep=it},KeyboardType.Decimal);Button(onClick={vm.saveProfile(profile.copy(name=name.ifBlank{"Harsha"},age=age.toIntOrNull()?:profile.age,heightCm=height.toDoubleOrNull()?:profile.heightCm,startingWeightKg=startWeight.toDoubleOrNull()?:profile.startingWeightKg,targetWeightKg=target.toDoubleOrNull()?:profile.targetWeightKg,stepsTarget=steps.toIntOrNull()?:profile.stepsTarget,waterTargetMl=water.toIntOrNull()?:profile.waterTargetMl,sleepTargetHours=sleep.toDoubleOrNull()?:profile.sleepTargetHours,workoutTime=workout))},modifier=Modifier.fillMaxWidth()){Text("Save profile")};Text("Offline storage -- data stays on this device",color=muted,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(bottom=10.dp))}
}

@Composable private fun ScreenHeading(title:String,subtitle:String){Column{Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold);Text(subtitle,color=muted,style=MaterialTheme.typography.bodyMedium,modifier=Modifier.padding(top=3.dp))}}
@Composable private fun InfoCard(title:String,value:String,modifier:Modifier=Modifier){Column(modifier.background(Color.White,cardShape).padding(13.dp)){Text(title,color=muted,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold);Text(value,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=5.dp))}}
@Composable private fun Field(label:String,value:String,onValueChange:(String)->Unit,type:KeyboardType=KeyboardType.Text,modifier:Modifier=Modifier.fillMaxWidth()){OutlinedTextField(value=value,onValueChange=onValueChange,label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=type),modifier=modifier,shape=RoundedCornerShape(14.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=green,focusedLabelColor=green))}
private fun Double.fmt():String=if(this%1.0==0.0) this.toInt().toString() else String.format(java.util.Locale.US,"%.1f",this)
private fun programDay(profile:Profile):Int = ((java.time.temporal.ChronoUnit.DAYS.between(runCatching{LocalDate.parse(profile.programStartDate)}.getOrDefault(LocalDate.now()),LocalDate.now()).toInt()).coerceAtLeast(0)%182)+1
