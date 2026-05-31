const mongoose = require('mongoose');

const SetLogSchema = new mongoose.Schema({
  repsCompleted: { type: Number, default: 0 },
  weightUsed: { type: Number, default: 0 }
}, { _id: false });

const ExercisePlanSchema = new mongoose.Schema({
  exerciseName: { type: String, required: true },
  sets: { type: Number, required: true },
  reps: { type: String, required: true }, // e.g. "6-8" or "10-12"
  restTime: { type: String, required: true }, // e.g. "90 sec"
  muscleGroup: { type: String, required: true },
  exerciseType: { type: String, required: true }, // e.g. "Compound" or "Isolation"
  completed: { type: Boolean, default: false },
  weight: { type: Number, default: 0 }, // Active load in kg
  instructions: { type: String, default: '' },
  setsLogged: [SetLogSchema] // To log actual performance during workout
}, { _id: false });

const WorkoutDaySchema = new mongoose.Schema({
  dayName: { type: String, required: true },
  workoutType: { type: String, required: true },
  muscleGroup: { type: String },
  exercises: [ExercisePlanSchema],
  completed: { type: Boolean, default: false },
  estimatedDuration: { type: Number, default: 0 },
  durationMinutes: { type: Number, default: 0 },
  caloriesBurned: { type: Number, default: 0 }
}, { _id: false });

const DynamicWorkoutSchema = new mongoose.Schema({
  userId: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true, unique: true },
  goal: { type: String, required: true },
  experienceLevel: { type: String, required: true },
  trainingDays: { type: Number, required: true },
  equipmentType: { type: String, required: true },
  injuries: { type: String, default: '' },

  weeklyWorkoutPlan: {
    Monday: { type: WorkoutDaySchema },
    Tuesday: { type: WorkoutDaySchema },
    Wednesday: { type: WorkoutDaySchema },
    Thursday: { type: WorkoutDaySchema },
    Friday: { type: WorkoutDaySchema },
    Saturday: { type: WorkoutDaySchema },
    Sunday: { type: WorkoutDaySchema }
  },

  cardioRecommendations: {
    stepGoal: { type: Number, default: 10000 },
    cardioType: { type: String, default: '' },
    description: { type: String, default: '' }
  },

  workoutAnalytics: {
    totalWorkouts: { type: Number, default: 0 },
    completedWorkouts: { type: Number, default: 0 },
    workoutAdherence: { type: Number, default: 0 },
    missedWorkouts: { type: Number, default: 0 },
    totalVolume: { type: Number, default: 0 },
    bestWorkoutDay: { type: String, default: '' },
    dayCompletionCounts: { type: mongoose.Schema.Types.Mixed, default: {} }
  },

  // Map tracking overload state for each exercise e.g. { "Bench Press": { targetWeight: 60, currentStreak: 1 } }
  progressiveOverloadData: {
    type: Map,
    of: mongoose.Schema.Types.Mixed,
    default: {}
  },

  lastUpdated: { type: Date, default: Date.now }
});

module.exports = mongoose.model('DynamicWorkout', DynamicWorkoutSchema);
