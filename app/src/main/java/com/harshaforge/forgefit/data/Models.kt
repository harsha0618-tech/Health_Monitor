package com.harshaforge.forgefit.data

import androidx.room.*
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "profile")
data class Profile(@PrimaryKey val id: Int = 1, val name: String = "Harsha", val age: Int = 18, val gender: String = "Male", val heightCm: Double = 179.0, val startingWeightKg: Double = 91.0, val targetWeightKg: Double = 81.0, val stepsTarget: Int = 9000, val sleepTargetHours: Double = 8.0, val waterTargetMl: Int = 3000, val waistCm: Double? = null, val bicepsCm: Double? = null, val workoutTime: String = "Early morning", val programStartDate: String = java.time.LocalDate.now().toString())

@Entity(tableName = "daily_logs", primaryKeys = ["date"])
data class DailyLog(val date: String, val weightKg: Double? = null, val steps: Int = 0, val waterMl: Int = 0, val sleepHours: Double = 0.0, val workoutDone: Boolean = false, val note: String = "")

@Entity(tableName = "exercise_templates", indices = [Index(value = ["day", "sortOrder"], unique = true)])
data class ExerciseTemplate(@PrimaryKey(autoGenerate = true) val id: Long = 0, val day: String, val name: String, val focus: String, val sets: Int, val repMin: Int, val repMax: Int, val startingLoadKg: Double? = null, val bodyweight: Boolean = false, val sortOrder: Int = 0)

@Entity(tableName = "workout_sessions")
data class WorkoutSession(@PrimaryKey(autoGenerate = true) val id: Long = 0, val date: String, val day: String, val startedAt: Long = System.currentTimeMillis(), val completedAt: Long? = null, val note: String = "")

@Entity(tableName = "set_logs", indices = [Index(value = ["sessionId"])])
data class SetLog(@PrimaryKey(autoGenerate = true) val id: Long = 0, val sessionId: Long, val exerciseTemplateId: Long, val setNumber: Int, val weightKg: Double, val reps: Int, val rir: Int? = null, val effort: String = "Normal")

@Entity(tableName = "progress_measurements")
data class ProgressMeasurement(@PrimaryKey(autoGenerate = true) val id: Long = 0, val date: String, val weightKg: Double? = null, val waistCm: Double? = null, val chestCm: Double? = null, val bicepsCm: Double? = null, val hipsCm: Double? = null, val thighCm: Double? = null, val note: String = "")

@Entity(tableName = "daily_targets", primaryKeys = ["date"])
data class DailyTargets(val date: String, val stepsTarget: Int, val waterTargetMl: Int, val sleepTargetHours: Double)

@Dao
interface ForgeDao {
    @Query("SELECT * FROM profile WHERE id = 1") fun observeProfile(): kotlinx.coroutines.flow.Flow<Profile?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveProfile(profile: Profile)
    @Query("SELECT * FROM daily_logs WHERE date = :date") fun observeLog(date: String): kotlinx.coroutines.flow.Flow<DailyLog?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveLog(log: DailyLog)
    @Query("SELECT * FROM daily_logs ORDER BY date DESC") fun observeLogs(): kotlinx.coroutines.flow.Flow<List<DailyLog>>
    @Query("SELECT * FROM exercise_templates ORDER BY day, sortOrder") fun observeExercises(): kotlinx.coroutines.flow.Flow<List<ExerciseTemplate>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertExercises(exercises: List<ExerciseTemplate>)
    @Query("SELECT COUNT(*) FROM exercise_templates") suspend fun exerciseCount(): Int
    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC") fun observeSessions(): kotlinx.coroutines.flow.Flow<List<WorkoutSession>>
    @Insert suspend fun insertSession(session: WorkoutSession): Long
    @Update suspend fun updateSession(session: WorkoutSession)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveSet(log: SetLog)
    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId ORDER BY exerciseTemplateId, setNumber") fun observeSets(sessionId: Long): kotlinx.coroutines.flow.Flow<List<SetLog>>
    @Query("SELECT * FROM set_logs WHERE exerciseTemplateId = :exerciseId ORDER BY id DESC LIMIT 1") suspend fun previousSet(exerciseId: Long): SetLog?
    @Query("SELECT * FROM progress_measurements ORDER BY date DESC") fun observeMeasurements(): kotlinx.coroutines.flow.Flow<List<ProgressMeasurement>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveMeasurement(measurement: ProgressMeasurement)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveTargets(targets: DailyTargets)
}

@Database(entities = [Profile::class, DailyLog::class, ExerciseTemplate::class, WorkoutSession::class, SetLog::class, ProgressMeasurement::class, DailyTargets::class], version = 2, exportSchema = false)
abstract class ForgeDatabase : RoomDatabase() {
    abstract fun dao(): ForgeDao
    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE profile_new (id INTEGER NOT NULL, name TEXT NOT NULL, age INTEGER NOT NULL, gender TEXT NOT NULL, heightCm REAL NOT NULL, startingWeightKg REAL NOT NULL, targetWeightKg REAL NOT NULL, stepsTarget INTEGER NOT NULL, sleepTargetHours REAL NOT NULL, waterTargetMl INTEGER NOT NULL, waistCm REAL, bicepsCm REAL, workoutTime TEXT NOT NULL, programStartDate TEXT NOT NULL, PRIMARY KEY(id))")
                db.execSQL("INSERT INTO profile_new (id, name, age, gender, heightCm, startingWeightKg, targetWeightKg, stepsTarget, sleepTargetHours, waterTargetMl, waistCm, bicepsCm, workoutTime, programStartDate) SELECT id, name, age, gender, heightCm, startingWeightKg, targetWeightKg, stepsTarget, sleepTargetHours, waterTargetMl, waistCm, bicepsCm, workoutTime, programStartDate FROM profile")
                db.execSQL("DROP TABLE profile")
                db.execSQL("ALTER TABLE profile_new RENAME TO profile")

                db.execSQL("CREATE TABLE daily_logs_new (date TEXT NOT NULL, weightKg REAL, steps INTEGER NOT NULL, waterMl INTEGER NOT NULL, sleepHours REAL NOT NULL, workoutDone INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(date))")
                db.execSQL("INSERT INTO daily_logs_new (date, weightKg, steps, waterMl, sleepHours, workoutDone, note) SELECT date, weightKg, steps, waterMl, sleepHours, workoutDone, note FROM daily_logs")
                db.execSQL("DROP TABLE daily_logs")
                db.execSQL("ALTER TABLE daily_logs_new RENAME TO daily_logs")

                db.execSQL("CREATE TABLE daily_targets_new (date TEXT NOT NULL, stepsTarget INTEGER NOT NULL, waterTargetMl INTEGER NOT NULL, sleepTargetHours REAL NOT NULL, PRIMARY KEY(date))")
                db.execSQL("INSERT INTO daily_targets_new (date, stepsTarget, waterTargetMl, sleepTargetHours) SELECT date, stepsTarget, waterTargetMl, sleepTargetHours FROM daily_targets")
                db.execSQL("DROP TABLE daily_targets")
                db.execSQL("ALTER TABLE daily_targets_new RENAME TO daily_targets")
                db.execSQL("DROP TABLE IF EXISTS meals")
            }
        }
        @Volatile private var instance: ForgeDatabase? = null
        fun get(context: android.content.Context): ForgeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, ForgeDatabase::class.java, "forgefit.db")
                .addMigrations(MIGRATION_1_2)
                .build().also { instance = it }
        }
    }
}

object StarterProgram {
    val exercises = listOf(
        ExerciseTemplate(day="Monday", name="Lat pulldown", focus="Lats", sets=3, repMin=8, repMax=12, startingLoadKg=55.0, sortOrder=0),
        ExerciseTemplate(day="Monday", name="Barbell row", focus="Back", sets=3, repMin=8, repMax=12, startingLoadKg=25.0, sortOrder=1),
        ExerciseTemplate(day="Monday", name="Single-arm dumbbell row", focus="Back", sets=2, repMin=10, repMax=12, sortOrder=2),
        ExerciseTemplate(day="Monday", name="Reverse dumbbell fly", focus="Rear delts", sets=3, repMin=12, repMax=15, sortOrder=3),
        ExerciseTemplate(day="Monday", name="Dumbbell biceps curl", focus="Biceps", sets=2, repMin=10, repMax=12, sortOrder=4),
        ExerciseTemplate(day="Monday", name="Hammer curl", focus="Biceps", sets=2, repMin=10, repMax=12, startingLoadKg=12.5, sortOrder=5),
        ExerciseTemplate(day="Tuesday", name="Incline dumbbell press", focus="Chest", sets=3, repMin=8, repMax=12, startingLoadKg=15.0, sortOrder=0),
        ExerciseTemplate(day="Tuesday", name="Flat bench press", focus="Chest", sets=3, repMin=8, repMax=12, startingLoadKg=45.0, sortOrder=1),
        ExerciseTemplate(day="Tuesday", name="Dumbbell shoulder press", focus="Shoulders", sets=2, repMin=8, repMax=12, startingLoadKg=15.0, sortOrder=2),
        ExerciseTemplate(day="Tuesday", name="Dumbbell lateral raise", focus="Side delts", sets=3, repMin=12, repMax=20, startingLoadKg=7.5, sortOrder=3),
        ExerciseTemplate(day="Tuesday", name="Overhead triceps extension", focus="Triceps", sets=2, repMin=10, repMax=15, startingLoadKg=15.0, sortOrder=4),
        ExerciseTemplate(day="Tuesday", name="Triceps pushdown", focus="Triceps", sets=2, repMin=10, repMax=15, startingLoadKg=25.0, sortOrder=5),
        ExerciseTemplate(day="Wednesday", name="Leg press", focus="Quadriceps", sets=3, repMin=10, repMax=12, startingLoadKg=140.0, sortOrder=0),
        ExerciseTemplate(day="Wednesday", name="Leg curl", focus="Hamstrings", sets=3, repMin=10, repMax=15, startingLoadKg=70.0, sortOrder=1),
        ExerciseTemplate(day="Wednesday", name="Dumbbell reverse lunge", focus="Legs", sets=2, repMin=8, repMax=12, bodyweight=true, sortOrder=2),
        ExerciseTemplate(day="Wednesday", name="Glute bridge", focus="Glutes", sets=3, repMin=12, repMax=15, bodyweight=true, sortOrder=3),
        ExerciseTemplate(day="Wednesday", name="Standing calf raise", focus="Calves", sets=3, repMin=15, repMax=20, sortOrder=4),
        ExerciseTemplate(day="Wednesday", name="Reverse crunch", focus="Core", sets=2, repMin=10, repMax=15, bodyweight=true, sortOrder=5),
        ExerciseTemplate(day="Wednesday", name="Plank", focus="Core", sets=2, repMin=20, repMax=25, bodyweight=true, sortOrder=6),
        ExerciseTemplate(day="Friday", name="Lat pulldown", focus="Lats", sets=3, repMin=8, repMax=12, startingLoadKg=55.0, sortOrder=0),
        ExerciseTemplate(day="Friday", name="Barbell row", focus="Back", sets=3, repMin=8, repMax=12, startingLoadKg=25.0, sortOrder=1),
        ExerciseTemplate(day="Friday", name="Incline dumbbell press", focus="Chest", sets=3, repMin=8, repMax=12, startingLoadKg=15.0, sortOrder=2),
        ExerciseTemplate(day="Friday", name="Dumbbell lateral raise", focus="Side delts", sets=4, repMin=12, repMax=20, startingLoadKg=7.5, sortOrder=3),
        ExerciseTemplate(day="Friday", name="Reverse dumbbell fly", focus="Rear delts", sets=2, repMin=12, repMax=20, sortOrder=4),
        ExerciseTemplate(day="Friday", name="Hammer curl", focus="Biceps", sets=2, repMin=10, repMax=12, startingLoadKg=12.5, sortOrder=5),
        ExerciseTemplate(day="Friday", name="Triceps pushdown", focus="Triceps", sets=2, repMin=10, repMax=15, startingLoadKg=25.0, sortOrder=6),
        ExerciseTemplate(day="Saturday", name="Leg press", focus="Quadriceps", sets=3, repMin=10, repMax=15, startingLoadKg=140.0, sortOrder=0),
        ExerciseTemplate(day="Saturday", name="Leg curl", focus="Hamstrings", sets=3, repMin=10, repMax=15, startingLoadKg=70.0, sortOrder=1),
        ExerciseTemplate(day="Saturday", name="Bulgarian split squat", focus="Legs", sets=2, repMin=8, repMax=12, bodyweight=true, sortOrder=2),
        ExerciseTemplate(day="Saturday", name="Hip thrust", focus="Glutes", sets=3, repMin=10, repMax=15, sortOrder=3),
        ExerciseTemplate(day="Saturday", name="Calf raise", focus="Calves", sets=3, repMin=15, repMax=20, sortOrder=4),
        ExerciseTemplate(day="Saturday", name="Lying leg raise", focus="Core", sets=2, repMin=10, repMax=15, bodyweight=true, sortOrder=5),
        ExerciseTemplate(day="Saturday", name="Side plank", focus="Core", sets=2, repMin=20, repMax=30, bodyweight=true, sortOrder=6)
    )
}
