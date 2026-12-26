package com.harshaforge.forgefit.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.harshaforge.forgefit.data.*
import java.time.LocalDate
import java.time.DayOfWeek
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ForgeState(val profile: Profile? = null, val log: DailyLog? = null, val logs: List<DailyLog> = emptyList(), val exercises: List<ExerciseTemplate> = emptyList(), val sessions: List<WorkoutSession> = emptyList(), val measurements: List<ProgressMeasurement> = emptyList())

class ForgeViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = ForgeDatabase.get(app).dao()
    private val date get() = LocalDate.now().toString()
    val state: StateFlow<ForgeState> = combine(dao.observeProfile(), dao.observeLog(date), dao.observeLogs(), dao.observeExercises(), dao.observeSessions(), dao.observeMeasurements()) { values ->
        @Suppress("UNCHECKED_CAST")
        ForgeState(values[0] as Profile?, values[1] as DailyLog?, values[2] as List<DailyLog>, values[3] as List<ExerciseTemplate>, values[4] as List<WorkoutSession>, values[5] as List<ProgressMeasurement>)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ForgeState())

    init { viewModelScope.launch { if (dao.exerciseCount() == 0) dao.insertExercises(StarterProgram.exercises); if (dao.observeProfile().first() == null) dao.saveProfile(Profile()) } }

    fun saveProfile(profile: Profile) = viewModelScope.launch { dao.saveProfile(profile) }
    fun updateLog(transform: (DailyLog) -> DailyLog) = viewModelScope.launch { dao.saveLog(transform(dao.observeLog(date).first() ?: DailyLog(date))) }
    fun saveMeasurement(weight: Double?, waist: Double?, biceps: Double?, note: String) = viewModelScope.launch {
        dao.saveMeasurement(ProgressMeasurement(date=date, weightKg=weight, waistCm=waist, bicepsCm=biceps, note=note))
        if (weight != null) dao.saveLog((dao.observeLog(date).first() ?: DailyLog(date)).copy(weightKg=weight))
    }
    fun startWorkout(day: String, onCreated: (WorkoutSession) -> Unit) = viewModelScope.launch { val session = WorkoutSession(date=date, day=day); val id=dao.insertSession(session); onCreated(session.copy(id=id)) }
    fun completeWorkout(session: WorkoutSession) = viewModelScope.launch { dao.updateSession(session.copy(completedAt=System.currentTimeMillis())); updateLog { it.copy(workoutDone=true) } }
    suspend fun saveSet(sessionId: Long, exercise: ExerciseTemplate, setNumber: Int, weight: Double, reps: Int, rir: Int?, effort: String) { dao.saveSet(SetLog(sessionId=sessionId, exerciseTemplateId=exercise.id, setNumber=setNumber, weightKg=weight, reps=reps, rir=rir, effort=effort)) }
    suspend fun sessionSets(sessionId: Long) = dao.observeSets(sessionId).first()
    suspend fun previousSet(exerciseId: Long) = dao.previousSet(exerciseId)
}

fun workoutFor(day: DayOfWeek): Pair<String, String> = when(day) {
    DayOfWeek.MONDAY -> "Pull" to "Back width & biceps"
    DayOfWeek.TUESDAY -> "Push" to "Chest, shoulders & triceps"
    DayOfWeek.WEDNESDAY -> "Lower body A" to "Quads, hamstrings & core"
    DayOfWeek.THURSDAY -> "Active recovery" to "Walk, mobility & recovery"
    DayOfWeek.FRIDAY -> "Upper body" to "V-taper specialization"
    DayOfWeek.SATURDAY -> "Lower body B" to "Legs, glutes & core"
    DayOfWeek.SUNDAY -> "Rest & review" to "Recovery and weekly assessment"
}

fun progressHint(reps: Int, minimum: Int, maximum: Int, weight: Double, sets: Int, completedAtTop: Boolean): String = when {
    completedAtTop -> "You reached the top of the rep range for every set. If form felt solid and there was no pain, try the next small load increase next time."
    reps in minimum until maximum -> "Keep the load and build reps gradually within the range."
    reps < minimum -> "Reduce the load slightly or rest longer, then keep your reps controlled."
    else -> "Use the same load next session and repeat with steady form."
}
