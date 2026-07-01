const Trainee = require('../models/Trainee');
const DynamicWorkout = require('../models/DynamicWorkout');
const ExerciseHistory = require('../models/ExerciseHistory');
const WorkoutPlan = require('../models/WorkoutPlan');
const Exercise = require('../models/Exercise');

// ─── Canonical exercise definitions (future-ready for videos, AI, wearables) ───
const CANONICAL_EXERCISES = {
  'Bench Press': { sets: 4, reps: '6-8', restTime: '120 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Lie flat on a bench, grip barbell slightly wider than shoulders, lower to chest, and press up.' },
  'Incline DB Press': { sets: 3, reps: '8-10', restTime: '90 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Set incline to 30 degrees, press dumbbells upward from chest.' },
  'Shoulder Press': { sets: 4, reps: '6-8', restTime: '120 sec', muscleGroup: 'Shoulders', exerciseType: 'Compound', instructions: 'Press barbell or dumbbells overhead from collarbone.' },
  'Lateral Raise': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Shoulders', exerciseType: 'Isolation', instructions: 'Raise dumbbells to sides with slight elbow bend.' },
  'Tricep Pushdown': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Push cable or band down, squeezing triceps at bottom.' },
  'Pull Ups': { sets: 4, reps: '6-8', restTime: '120 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Pull your chest to the bar with controlled movement.' },
  'Barbell Row': { sets: 4, reps: '6-8', restTime: '90 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Hinge hips, pull barbell to lower chest.' },
  'Lat Pulldown': { sets: 3, reps: '8-10', restTime: '90 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Pull lat bar down to collarbones, squeeze shoulder blades.' },
  'Face Pulls': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Shoulders', exerciseType: 'Isolation', instructions: 'Pull rope toward nose, retract scapula.' },
  'Barbell Curl': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Curl barbell upward with elbows pinned.' },
  'Squat': { sets: 4, reps: '6-8', restTime: '120 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Squat down below parallel, control the weight.' },
  'Romanian Deadlift': { sets: 4, reps: '8-10', restTime: '90 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Hinge hips back, slide weight down legs.' },
  'Leg Press': { sets: 3, reps: '10-12', restTime: '90 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Press sled out, control lowering.' },
  'Walking Lunges': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Step forward into lunges, alternate legs.' },
  'Calf Raises': { sets: 4, reps: '12-15', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Isolation', instructions: 'Rise onto toes, pause at top, lower slowly.' },
  'Barbell Rows': { sets: 4, reps: '6-8', restTime: '90 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Hinge hips, pull barbell to lower chest.' },
  'Rows': { sets: 4, reps: '8-10', restTime: '90 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Row weight to hip, squeeze shoulder blades.' },
  'Overhead Press': { sets: 3, reps: '8-10', restTime: '90 sec', muscleGroup: 'Shoulders', exerciseType: 'Compound', instructions: 'Press weight overhead from shoulders.' },
  'Leg Curl': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Isolation', instructions: 'Curl heels toward glutes on machine or band.' },
  'Leg Extension': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Isolation', instructions: 'Extend legs fully, control the negative.' },
  'Incline Press': { sets: 3, reps: '8-10', restTime: '90 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Press at 30-degree incline for upper chest.' },
  'Cable Fly': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Chest', exerciseType: 'Isolation', instructions: 'Sweep cables together in front of chest.' },
  'Hammer Curl': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Curl with neutral grip, elbows stationary.' },
  'Skull Crushers': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Lower bar to forehead, extend elbows.' },
  'Hip Thrust': { sets: 3, reps: '10-12', restTime: '90 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Drive hips up, squeeze glutes at top.' },
  'Plank': { sets: 3, reps: '45-60 sec', restTime: '60 sec', muscleGroup: 'Core', exerciseType: 'Isolation', instructions: 'Hold rigid plank position, brace core.' }
};

// Equipment substitution map: canonical name → alternative per equipment type
const EQUIPMENT_SUBSTITUTIONS = {
  'Bench Press': { 'Home Dumbbells': 'Flat DB Press', 'Resistance Bands': 'Banded Chest Press', 'Bodyweight Only': 'Push Ups' },
  'Incline DB Press': { 'Home Dumbbells': 'Incline DB Press', 'Resistance Bands': 'Banded Chest Press', 'Bodyweight Only': 'Decline Push Ups' },
  'Shoulder Press': { 'Home Dumbbells': 'DB Shoulder Press', 'Resistance Bands': 'Banded Shoulder Press', 'Bodyweight Only': 'Pike Push Ups' },
  'Lateral Raise': { 'Home Dumbbells': 'DB Lateral Raise', 'Resistance Bands': 'Banded Lateral Raise', 'Bodyweight Only': 'Pike Push Ups' },
  'Tricep Pushdown': { 'Home Dumbbells': 'DB Overhead Extension', 'Resistance Bands': 'Banded Tricep Extension', 'Bodyweight Only': 'Bench Dips' },
  'Pull Ups': { 'Home Dumbbells': 'DB Rows', 'Resistance Bands': 'Banded Row', 'Bodyweight Only': 'Pull Ups' },
  'Barbell Row': { 'Home Dumbbells': 'DB Rows', 'Resistance Bands': 'Banded Row', 'Bodyweight Only': 'Doorframe Row' },
  'Barbell Rows': { 'Home Dumbbells': 'DB Rows', 'Resistance Bands': 'Banded Row', 'Bodyweight Only': 'Doorframe Row' },
  'Rows': { 'Home Dumbbells': 'DB Rows', 'Resistance Bands': 'Banded Row', 'Bodyweight Only': 'Doorframe Row' },
  'Lat Pulldown': { 'Home Dumbbells': 'DB Pullover', 'Resistance Bands': 'Banded Row', 'Bodyweight Only': 'Doorframe Row' },
  'Face Pulls': { 'Home Dumbbells': 'DB Lateral Raise', 'Resistance Bands': 'Banded Pull-Aparts', 'Bodyweight Only': 'Superman Raises' },
  'Barbell Curl': { 'Home Dumbbells': 'DB Hammer Curl', 'Resistance Bands': 'Banded Bicep Curl', 'Bodyweight Only': 'Diamond Push Ups' },
  'Squat': { 'Home Dumbbells': 'Goblet Squat', 'Resistance Bands': 'Banded Squat', 'Bodyweight Only': 'Bodyweight Squats' },
  'Romanian Deadlift': { 'Home Dumbbells': 'DB Romanian Deadlift', 'Resistance Bands': 'Banded Glute Bridge', 'Bodyweight Only': 'Bodyweight Squats' },
  'Leg Press': { 'Home Dumbbells': 'Goblet Squat', 'Resistance Bands': 'Banded Squat', 'Bodyweight Only': 'Bodyweight Squats' },
  'Walking Lunges': { 'Home Dumbbells': 'DB Lunges', 'Resistance Bands': 'Banded Squat', 'Bodyweight Only': 'Walking Lunges' },
  'Calf Raises': { 'Home Dumbbells': 'DB Lunges', 'Resistance Bands': 'Banded Glute Bridge', 'Bodyweight Only': 'Walking Lunges' },
  'Overhead Press': { 'Home Dumbbells': 'DB Shoulder Press', 'Resistance Bands': 'Banded Shoulder Press', 'Bodyweight Only': 'Pike Push Ups' },
  'Incline Press': { 'Home Dumbbells': 'Incline DB Press', 'Resistance Bands': 'Banded Chest Press', 'Bodyweight Only': 'Decline Push Ups' },
  'Cable Fly': { 'Home Dumbbells': 'Flat DB Flyes', 'Resistance Bands': 'Banded Chest Fly', 'Bodyweight Only': 'Push Ups' },
  'Hammer Curl': { 'Home Dumbbells': 'DB Hammer Curl', 'Resistance Bands': 'Banded Bicep Curl', 'Bodyweight Only': 'Diamond Push Ups' },
  'Skull Crushers': { 'Home Dumbbells': 'DB Overhead Extension', 'Resistance Bands': 'Banded Tricep Extension', 'Bodyweight Only': 'Bench Dips' },
  'Leg Curl': { 'Home Dumbbells': 'DB Romanian Deadlift', 'Resistance Bands': 'Banded Glute Bridge', 'Bodyweight Only': 'Bodyweight Squats' },
  'Leg Extension': { 'Home Dumbbells': 'Goblet Squat', 'Resistance Bands': 'Banded Squat', 'Bodyweight Only': 'Bodyweight Squats' },
  'Hip Thrust': { 'Home Dumbbells': 'DB Romanian Deadlift', 'Resistance Bands': 'Banded Glute Bridge', 'Bodyweight Only': 'Walking Lunges' }
};

// Extended pool for substituted exercise names
const EXERCISE_POOL = {
  'Flat DB Press': { sets: 4, reps: '8-10', restTime: '90 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Press dumbbells up from chest while lying flat.' },
  'Incline DB Press': { sets: 3, reps: '10-12', restTime: '90 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Press dumbbells up at a 30-degree incline.' },
  'Flat DB Flyes': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Chest', exerciseType: 'Isolation', instructions: 'Open arms wide in a hugging motion with dumbbells.' },
  'Banded Chest Press': { sets: 4, reps: '12-15', restTime: '60 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Anchor band behind back, press forward.' },
  'Banded Chest Fly': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Chest', exerciseType: 'Isolation', instructions: 'Sweep arms together against band resistance.' },
  'Push Ups': { sets: 4, reps: '12-15', restTime: '60 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Standard pushup keeping core engaged.' },
  'Decline Push Ups': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Chest', exerciseType: 'Compound', instructions: 'Pushup with feet elevated.' },
  'DB Shoulder Press': { sets: 4, reps: '8-10', restTime: '90 sec', muscleGroup: 'Shoulders', exerciseType: 'Compound', instructions: 'Press dumbbells vertically from shoulders.' },
  'DB Lateral Raise': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Shoulders', exerciseType: 'Isolation', instructions: 'Raise dumbbells outwards to shoulder height.' },
  'Banded Shoulder Press': { sets: 4, reps: '12-15', restTime: '60 sec', muscleGroup: 'Shoulders', exerciseType: 'Compound', instructions: 'Stand on band, press handles overhead.' },
  'Banded Lateral Raise': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Shoulders', exerciseType: 'Isolation', instructions: 'Raise arms out against band.' },
  'Pike Push Ups': { sets: 4, reps: '8-12', restTime: '60 sec', muscleGroup: 'Shoulders', exerciseType: 'Compound', instructions: 'Keep hips high in V-shape, lower head down.' },
  'DB Overhead Extension': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Press dumbbell up overhead behind neck.' },
  'Banded Tricep Extension': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Anchor overhead, push band down.' },
  'Bench Dips': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Compound', instructions: 'Hands on chair behind you, lower and press up.' },
  'DB Rows': { sets: 4, reps: '8-10', restTime: '90 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Place knee/hand on bench, row dumbbell to hip.' },
  'DB Pullover': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Lie across bench, lower dumbbell behind head, pull back.' },
  'Banded Row': { sets: 4, reps: '12-15', restTime: '60 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Anchor band, pull to waist.' },
  'Banded Pull-Aparts': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Back', exerciseType: 'Isolation', instructions: 'Pull band apart to squeeze shoulder blades.' },
  'Doorframe Row': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Back', exerciseType: 'Compound', instructions: 'Hold doorframe, lean back and pull up.' },
  'Superman Raises': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Back', exerciseType: 'Isolation', instructions: 'Prone position, raise arms and legs together.' },
  'DB Hammer Curl': { sets: 3, reps: '10-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Curl dumbbells with neutral grip.' },
  'Banded Bicep Curl': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Isolation', instructions: 'Stand on band, curl handles upwards.' },
  'Diamond Push Ups': { sets: 3, reps: '8-12', restTime: '60 sec', muscleGroup: 'Arms', exerciseType: 'Compound', instructions: 'Hands close together under chest.' },
  'Goblet Squat': { sets: 4, reps: '10-12', restTime: '90 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Hold dumbbell at chest, squat deep.' },
  'DB Romanian Deadlift': { sets: 4, reps: '10-12', restTime: '90 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Hinge hips back, slide dumbbells down shins.' },
  'DB Lunges': { sets: 3, reps: '12-15', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Step forward, alternate legs.' },
  'Banded Squat': { sets: 4, reps: '15-20', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Loop band on shoulders, squat.' },
  'Banded Glute Bridge': { sets: 3, reps: '15-20', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Band around knees, drive hips upward.' },
  'Bodyweight Squats': { sets: 4, reps: '15-25', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Perform squats without weights.' },
  'Walking Lunges': { sets: 3, reps: '20 steps', restTime: '60 sec', muscleGroup: 'Legs', exerciseType: 'Compound', instructions: 'Lunge continuously.' }
};

// ─── Workout templates by split type ───
const SPLIT_TEMPLATES = {
  BULKING_PPL: {
    Monday: { workoutType: 'Push', muscleGroup: 'Chest, Shoulders, Triceps', exercises: ['Bench Press', 'Incline DB Press', 'Shoulder Press', 'Lateral Raise', 'Tricep Pushdown'] },
    Tuesday: { workoutType: 'Pull', muscleGroup: 'Back, Biceps', exercises: ['Pull Ups', 'Barbell Rows', 'Lat Pulldown', 'Face Pulls', 'Barbell Curl'] },
    Wednesday: { workoutType: 'Legs', muscleGroup: 'Quads, Hamstrings, Calves', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] },
    Thursday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Friday: { workoutType: 'Push', muscleGroup: 'Chest, Shoulders, Triceps', exercises: ['Bench Press', 'Incline DB Press', 'Shoulder Press', 'Lateral Raise', 'Tricep Pushdown'] },
    Saturday: { workoutType: 'Pull', muscleGroup: 'Back, Biceps', exercises: ['Pull Ups', 'Barbell Rows', 'Lat Pulldown', 'Face Pulls', 'Barbell Curl'] },
    Sunday: { workoutType: 'Legs', muscleGroup: 'Quads, Hamstrings, Calves', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] }
  },
  FULL_BODY: {
    Monday: { workoutType: 'Full Body', muscleGroup: 'Chest, Back, Legs', exercises: ['Squat', 'Bench Press', 'Barbell Rows', 'Shoulder Press', 'Barbell Curl'] },
    Tuesday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Wednesday: { workoutType: 'Full Body', muscleGroup: 'Shoulders, Legs, Arms', exercises: ['Romanian Deadlift', 'Incline DB Press', 'Lat Pulldown', 'Lateral Raise', 'Tricep Pushdown'] },
    Thursday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Friday: { workoutType: 'Full Body', muscleGroup: 'Chest, Back, Legs', exercises: ['Squat', 'Bench Press', 'Barbell Rows', 'Walking Lunges', 'Hammer Curl'] },
    Saturday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  },
  UPPER_LOWER: {
    Monday: { workoutType: 'Upper Strength', muscleGroup: 'Chest, Back, Shoulders', exercises: ['Bench Press', 'Barbell Rows', 'Shoulder Press', 'Lat Pulldown', 'Face Pulls'] },
    Tuesday: { workoutType: 'Lower Strength', muscleGroup: 'Quads, Hamstrings, Glutes', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] },
    Wednesday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Thursday: { workoutType: 'Upper Hypertrophy', muscleGroup: 'Chest, Back, Arms', exercises: ['Incline DB Press', 'Lat Pulldown', 'Lateral Raise', 'Barbell Curl', 'Tricep Pushdown'] },
    Friday: { workoutType: 'Lower Hypertrophy', muscleGroup: 'Quads, Hamstrings, Calves', exercises: ['Squat', 'Romanian Deadlift', 'Leg Curl', 'Leg Extension', 'Calf Raises'] },
    Saturday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  },
  BODY_RECOMP: {
    Monday: { workoutType: 'Upper Strength', muscleGroup: 'Chest, Back, Shoulders', exercises: ['Bench Press', 'Barbell Rows', 'Shoulder Press', 'Lat Pulldown', 'Face Pulls'] },
    Tuesday: { workoutType: 'Lower Strength', muscleGroup: 'Quads, Hamstrings, Glutes', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Hip Thrust', 'Calf Raises'] },
    Wednesday: { workoutType: 'LISS Cardio', muscleGroup: 'Cardio', exercises: [] },
    Thursday: { workoutType: 'Upper Hypertrophy', muscleGroup: 'Chest, Back, Arms', exercises: ['Incline DB Press', 'Lat Pulldown', 'Lateral Raise', 'Barbell Curl', 'Tricep Pushdown'] },
    Friday: { workoutType: 'Lower Hypertrophy', muscleGroup: 'Quads, Hamstrings, Calves', exercises: ['Squat', 'Romanian Deadlift', 'Leg Curl', 'Walking Lunges', 'Calf Raises'] },
    Saturday: { workoutType: 'HIIT Cardio', muscleGroup: 'Cardio', exercises: [] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  },
  FAT_LOSS: {
    Monday: { workoutType: 'Full Body', muscleGroup: 'Full Body', exercises: ['Squat', 'Bench Press', 'Barbell Rows', 'Shoulder Press'] },
    Tuesday: { workoutType: 'HIIT Cardio', muscleGroup: 'Cardio', exercises: [] },
    Wednesday: { workoutType: 'Upper Body', muscleGroup: 'Chest, Back, Shoulders', exercises: ['Incline DB Press', 'Lat Pulldown', 'Shoulder Press', 'Face Pulls', 'Barbell Curl'] },
    Thursday: { workoutType: 'LISS Cardio', muscleGroup: 'Cardio', exercises: [] },
    Friday: { workoutType: 'Lower Body', muscleGroup: 'Quads, Hamstrings, Glutes', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] },
    Saturday: { workoutType: 'Active Recovery', muscleGroup: 'Cardio', exercises: [] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  },
  PPL_5DAY: {
    Monday: { workoutType: 'Push', muscleGroup: 'Chest, Shoulders, Triceps', exercises: ['Bench Press', 'Incline DB Press', 'Shoulder Press', 'Lateral Raise', 'Tricep Pushdown'] },
    Tuesday: { workoutType: 'Pull', muscleGroup: 'Back, Biceps', exercises: ['Pull Ups', 'Barbell Rows', 'Lat Pulldown', 'Face Pulls', 'Barbell Curl'] },
    Wednesday: { workoutType: 'Legs', muscleGroup: 'Quads, Hamstrings, Calves', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] },
    Thursday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] },
    Friday: { workoutType: 'Push', muscleGroup: 'Chest, Shoulders, Triceps', exercises: ['Bench Press', 'Incline Press', 'Overhead Press', 'Cable Fly', 'Skull Crushers'] },
    Saturday: { workoutType: 'Pull', muscleGroup: 'Back, Biceps', exercises: ['Pull Ups', 'Barbell Rows', 'Lat Pulldown', 'Face Pulls', 'Hammer Curl'] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  },
  CUTTING_UPPER_LOWER: {
    Monday: { workoutType: 'Upper Strength', muscleGroup: 'Chest, Back, Shoulders', exercises: ['Bench Press', 'Barbell Rows', 'Shoulder Press', 'Lat Pulldown', 'Face Pulls'] },
    Tuesday: { workoutType: 'HIIT Cardio', muscleGroup: 'Cardio', exercises: [] },
    Wednesday: { workoutType: 'Lower Strength', muscleGroup: 'Quads, Hamstrings, Glutes', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] },
    Thursday: { workoutType: 'LISS Cardio', muscleGroup: 'Cardio', exercises: [] },
    Friday: { workoutType: 'Upper Hypertrophy', muscleGroup: 'Chest, Back, Arms', exercises: ['Incline DB Press', 'Lat Pulldown', 'Lateral Raise', 'Barbell Curl', 'Tricep Pushdown'] },
    Saturday: { workoutType: 'Active Recovery', muscleGroup: 'Cardio', exercises: [] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  },
  CUTTING_PPL: {
    Monday: { workoutType: 'Push', muscleGroup: 'Chest, Shoulders, Triceps', exercises: ['Bench Press', 'Incline DB Press', 'Shoulder Press', 'Lateral Raise', 'Tricep Pushdown'] },
    Tuesday: { workoutType: 'Pull', muscleGroup: 'Back, Biceps', exercises: ['Pull Ups', 'Barbell Rows', 'Lat Pulldown', 'Face Pulls', 'Barbell Curl'] },
    Wednesday: { workoutType: 'HIIT Cardio', muscleGroup: 'Cardio', exercises: [] },
    Thursday: { workoutType: 'Legs', muscleGroup: 'Quads, Hamstrings, Calves', exercises: ['Squat', 'Romanian Deadlift', 'Leg Press', 'Walking Lunges', 'Calf Raises'] },
    Friday: { workoutType: 'Push', muscleGroup: 'Chest, Shoulders, Triceps', exercises: ['Incline Press', 'Overhead Press', 'Cable Fly', 'Lateral Raise', 'Skull Crushers'] },
    Saturday: { workoutType: 'LISS Cardio', muscleGroup: 'Cardio', exercises: [] },
    Sunday: { workoutType: 'Rest Day', muscleGroup: 'Rest', exercises: [] }
  }
};

// ─── Cardio engine ───
const getCardioRecommendations = (goal) => {
  const map = {
    BULKING: { stepGoal: 7000, cardioType: '20 Minutes LISS', description: '7,000 Steps + 20 min LISS' },
    BODY_RECOMPOSITION: { stepGoal: 9000, cardioType: '30 Minutes LISS', description: '9,000 Steps + 30 min LISS' },
    CUTTING: { stepGoal: 11000, cardioType: '30 Minutes LISS', description: '11,000 Steps + 30 min LISS' },
    FAT_LOSS: { stepGoal: 13000, cardioType: 'HIIT + LISS', description: '13,000 Steps + HIIT + LISS' }
  };
  return map[goal] || map.FAT_LOSS;
};

// ─── Workout selection engine: goal × experience → split ───
const selectSplitTemplate = (trainee) => {
  const { fitnessGoal, experienceLevel, trainingDays } = trainee;
  const goal = fitnessGoal || 'FAT_LOSS';
  const level = experienceLevel || 'Beginner';
  const days = trainingDays || 3;

  if (goal === 'BULKING') {
    if (level === 'Beginner') return 'FULL_BODY';
    if (level === 'Intermediate') return 'UPPER_LOWER';
    return 'BULKING_PPL';
  }

  if (goal === 'FAT_LOSS') {
    if (level === 'Beginner') return 'FAT_LOSS';
    if (level === 'Intermediate') return 'FAT_LOSS';
    return 'BULKING_PPL'; // Advanced: PPL + cardio injected below
  }

  if (goal === 'BODY_RECOMPOSITION') {
    if (level === 'Beginner') return 'FULL_BODY';
    if (level === 'Intermediate') return 'UPPER_LOWER';
    return days >= 6 ? 'BULKING_PPL' : days >= 5 ? 'PPL_5DAY' : 'BODY_RECOMP';
  }

  if (goal === 'CUTTING') {
    if (level === 'Beginner') return 'CUTTING_UPPER_LOWER';
    return days >= 5 ? 'CUTTING_PPL' : 'CUTTING_UPPER_LOWER';
  }

  if (goal === 'ATHLETE_TRAINING') {
    if (level === 'Beginner') return 'FULL_BODY';
    if (level === 'Intermediate') return 'UPPER_LOWER';
    return days >= 5 ? 'BULKING_PPL' : 'PPL_5DAY';
  }

  return 'FULL_BODY';
};

// Resolve exercise name for equipment type
const resolveExerciseName = (canonicalName, equipmentType) => {
  if (equipmentType === 'Gym Access') return canonicalName;
  const subs = EQUIPMENT_SUBSTITUTIONS[canonicalName];
  if (subs && subs[equipmentType]) return subs[equipmentType];
  return canonicalName;
};

// Build exercise object with progressive overload
const buildExercise = (canonicalName, equipmentType, overloadData = {}) => {
  const resolvedName = resolveExerciseName(canonicalName, equipmentType);
  const meta = EXERCISE_POOL[resolvedName] || CANONICAL_EXERCISES[canonicalName] || CANONICAL_EXERCISES['Bench Press'];
  const overload = overloadData[resolvedName] || overloadData[canonicalName] || {};

  let baseWeight = overload.targetWeight || 0;
  if (!baseWeight) {
    if (equipmentType === 'Gym Access') baseWeight = 20;
    else if (equipmentType === 'Home Dumbbells') baseWeight = 10;
  }

  const baseReps = overload.targetReps || meta.reps;

  return {
    exerciseName: resolvedName,
    sets: meta.sets,
    reps: baseReps.toString(),
    restTime: meta.restTime,
    muscleGroup: meta.muscleGroup,
    exerciseType: meta.exerciseType,
    instructions: meta.instructions,
    weight: baseWeight,
    completed: false,
    setsLogged: Array(meta.sets).fill(null).map(() => ({ repsCompleted: 0, weightUsed: 0 }))
  };
};

// Filter exercises based on injuries
const filterInjuries = (exercises, injuries) => {
  if (!injuries || !injuries.trim()) return exercises;
  const injuryLower = injuries.toLowerCase();
  const blocked = [];
  if (injuryLower.includes('knee')) blocked.push('Squat', 'Leg Press', 'Walking Lunges', 'Goblet Squat', 'Bodyweight Squats', 'DB Lunges');
  if (injuryLower.includes('shoulder')) blocked.push('Shoulder Press', 'Overhead Press', 'DB Shoulder Press', 'Bench Press', 'Incline DB Press');
  if (injuryLower.includes('back') || injuryLower.includes('lower back')) blocked.push('Romanian Deadlift', 'Barbell Row', 'Barbell Rows', 'Squat');
  if (injuryLower.includes('wrist')) blocked.push('Barbell Curl', 'Bench Press', 'Push Ups');

  return exercises.filter(ex => {
    const name = typeof ex === 'string' ? ex : ex.exerciseName;
    return !blocked.some(b => name.includes(b) || b.includes(name));
  });
};

// Estimate workout duration in minutes
const estimateDuration = (exercises) => {
  if (!exercises || exercises.length === 0) return 0;
  let totalSec = 0;
  exercises.forEach(ex => {
    const restSec = parseInt(ex.restTime) || 90;
    totalSec += ex.sets * (restSec + 45);
  });
  return Math.round(totalSec / 60);
};

// ─── Main plan generator ───
const generateWeeklyWorkoutPlan = (trainee, overloadData = {}) => {
  const splitKey = selectSplitTemplate(trainee);
  const template = SPLIT_TEMPLATES[splitKey];
  const equipmentType = trainee.equipmentType || 'Gym Access';
  const injuries = trainee.injuries || '';

  const plan = {};
  const days = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

  days.forEach(day => {
    const dayTemplate = template[day];
    const filteredNames = filterInjuries(dayTemplate.exercises, injuries);
    const exercises = filteredNames.map(name => buildExercise(name, equipmentType, overloadData));

    plan[day] = {
      dayName: day,
      workoutType: dayTemplate.workoutType,
      muscleGroup: dayTemplate.muscleGroup,
      exercises,
      completed: false,
      estimatedDuration: estimateDuration(exercises)
    };
  });

  // Advanced fat loss: inject cardio on rest days
  if (trainee.fitnessGoal === 'FAT_LOSS' && trainee.experienceLevel === 'Advanced') {
    if (plan.Tuesday.workoutType === 'Rest Day') {
      plan.Tuesday = { ...plan.Tuesday, workoutType: 'HIIT Cardio', muscleGroup: 'Cardio' };
    }
    if (plan.Thursday.workoutType === 'Rest Day') {
      plan.Thursday = { ...plan.Thursday, workoutType: 'LISS Cardio', muscleGroup: 'Cardio' };
    }
    if (plan.Saturday.workoutType === 'Rest Day') {
      plan.Saturday = { ...plan.Saturday, workoutType: 'Active Recovery', muscleGroup: 'Cardio' };
    }
  }

  return plan;
};

// Convert Mongoose Map to plain object for overload data
const overloadMapToObject = (mapData) => {
  if (!mapData) return {};
  if (mapData instanceof Map) {
    const obj = {};
    mapData.forEach((val, key) => { obj[key] = val; });
    return obj;
  }
  return typeof mapData === 'object' ? mapData : {};
};

// Create or regenerate dynamic workout plan
const upsertDynamicWorkout = async (trainee, existingPlan = null) => {
  const plan = existingPlan || await DynamicWorkout.findOne({ userId: trainee._id });
  const overloadData = plan ? overloadMapToObject(plan.progressiveOverloadData) : {};
  const generatedPlan = generateWeeklyWorkoutPlan(trainee, overloadData);
  const cardio = getCardioRecommendations(trainee.fitnessGoal);

  const payload = {
    goal: trainee.fitnessGoal || 'FAT_LOSS',
    experienceLevel: trainee.experienceLevel,
    trainingDays: trainee.trainingDays,
    equipmentType: trainee.equipmentType,
    injuries: trainee.injuries || '',
    weeklyWorkoutPlan: generatedPlan,
    cardioRecommendations: cardio,
    lastUpdated: new Date()
  };

  if (plan) {
    Object.assign(plan, payload);
    await plan.save();
    return plan;
  }

  return DynamicWorkout.create({
    userId: trainee._id,
    ...payload,
    workoutAnalytics: {
      totalWorkouts: 0,
      completedWorkouts: 0,
      workoutAdherence: 0,
      missedWorkouts: 0,
      totalVolume: 0,
      bestWorkoutDay: '',
      dayCompletionCounts: {}
    },
    progressiveOverloadData: {}
  });
};

// Check if plan needs regeneration based on profile changes
const planNeedsRegeneration = (plan, trainee) => {
  return plan.goal !== trainee.fitnessGoal ||
    plan.experienceLevel !== trainee.experienceLevel ||
    plan.trainingDays !== trainee.trainingDays ||
    plan.equipmentType !== trainee.equipmentType ||
    (plan.injuries || '') !== (trainee.injuries || '');
};

// ─── GET /api/trainee/workout/dashboard ───
exports.getWorkoutDashboard = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee profile not found' });

    if (trainee.trainingMode === 'PERSONAL_TRAINING') {
      return res.json({
        trainingMode: 'PERSONAL_TRAINING',
        message: 'Your workout plan will be provided by your coach.'
      });
    }

    if (!trainee.isOnboarded || !trainee.experienceLevel || !trainee.trainingDays || !trainee.equipmentType) {
      return res.json({
        trainingMode: 'SELF_GUIDED',
        isOnboarded: false,
        message: 'Please complete your workout onboarding profile first.'
      });
    }

    let activePlan = await DynamicWorkout.findOne({ userId: trainee._id });

    if (!activePlan) {
      activePlan = await upsertDynamicWorkout(trainee);
    } else if (planNeedsRegeneration(activePlan, trainee)) {
      activePlan = await upsertDynamicWorkout(trainee, activePlan);
    }

    const todayName = new Date().toLocaleDateString('en-US', { weekday: 'long' });
    const todayWorkout = activePlan.weeklyWorkoutPlan[todayName];

    let exercisesCount = 0;
    let completedExercises = 0;
    let todayCompletion = 0;

    if (todayWorkout?.exercises?.length > 0) {
      exercisesCount = todayWorkout.exercises.length;
      completedExercises = todayWorkout.exercises.filter(ex => ex.completed).length;
      todayCompletion = Math.round((completedExercises / exercisesCount) * 100);
    }

    res.json({
      trainingMode: 'SELF_GUIDED',
      isOnboarded: true,
      plan: activePlan,
      todayStats: {
        dayName: todayName,
        workoutType: todayWorkout?.workoutType || 'Rest Day',
        muscleGroup: todayWorkout?.muscleGroup || 'Rest',
        exercisesCount,
        completedExercises,
        completionPercentage: todayCompletion,
        estimatedDuration: todayWorkout?.estimatedDuration || 0
      },
      analytics: activePlan.workoutAnalytics,
      cardio: activePlan.cardioRecommendations || getCardioRecommendations(trainee.fitnessGoal)
    });

  } catch (error) {
    console.error('Workout Dashboard Error:', error);
    res.status(500).json({ message: error.message });
  }
};

// ─── POST /api/trainee/workout/log-session ───
exports.logWorkoutSession = async (req, res) => {
  try {
    const { dayName, duration, caloriesBurned, exercisesLogged } = req.body;

    const activePlan = await DynamicWorkout.findOne({ userId: req.user._id });
    if (!activePlan) return res.status(404).json({ message: 'Active workout plan not found' });

    const workoutDay = activePlan.weeklyWorkoutPlan[dayName];
    if (!workoutDay) return res.status(400).json({ message: 'Invalid day of the week' });

    let calculatedVolume = 0;
    const historyLogs = [];

    exercisesLogged.forEach(log => {
      const targetEx = workoutDay.exercises.find(ex => ex.exerciseName === log.exerciseName);
      if (!targetEx) return;

      targetEx.completed = true;
      targetEx.setsLogged = log.sets;
      activePlan.markModified(`weeklyWorkoutPlan.${dayName}`);

      let exVolume = 0;
      let setsCount = log.sets.length;
      let repsTotal = 0;
      let weightSum = 0;

      log.sets.forEach(set => {
        exVolume += (set.repsCompleted * set.weightUsed);
        repsTotal += set.repsCompleted;
        weightSum += set.weightUsed;
      });

      calculatedVolume += exVolume;

      historyLogs.push({
        userId: req.user._id,
        exerciseName: log.exerciseName,
        weight: Math.round(weightSum / setsCount) || 0,
        reps: Math.round(repsTotal / setsCount) || 0,
        sets: setsCount,
        date: new Date()
      });

      // Progressive overload
      let matchedSets = 0;
      const targetRepsBound = parseInt(String(targetEx.reps).split('-')[0]) || 8;

      log.sets.forEach(set => {
        if (set.repsCompleted >= targetRepsBound) matchedSets++;
      });

      if (!activePlan.progressiveOverloadData) {
        activePlan.progressiveOverloadData = new Map();
      }

      const overloadMap = activePlan.progressiveOverloadData;
      const currentData = overloadMap.get(log.exerciseName) || {
        targetWeight: targetEx.weight,
        targetReps: targetRepsBound
      };

      if (matchedSets >= targetEx.sets) {
        if (targetEx.weight > 0) {
          const currentWeight = parseFloat(currentData.targetWeight || targetEx.weight);
          const increment = Math.max(Math.round(currentWeight * 0.025 * 2) / 2, 0.5);
          currentData.targetWeight = currentWeight + increment;
        } else {
          const currentReps = parseInt(currentData.targetReps) || targetRepsBound;
          currentData.targetReps = `${currentReps + 1}-${currentReps + 3}`;
        }
        currentData.lastProgression = new Date();
      }

      overloadMap.set(log.exerciseName, currentData);
    });

    workoutDay.completed = true;
    if (duration) workoutDay.durationMinutes = duration;
    if (caloriesBurned) workoutDay.caloriesBurned = caloriesBurned;

    // Update analytics
    const analytics = activePlan.workoutAnalytics;
    analytics.totalWorkouts = (analytics.totalWorkouts || 0) + 1;
    analytics.completedWorkouts = (analytics.completedWorkouts || 0) + 1;
    analytics.totalVolume = (analytics.totalVolume || 0) + calculatedVolume;
    analytics.workoutAdherence = Math.round(
      (analytics.completedWorkouts / analytics.totalWorkouts) * 100
    );

    // Track best workout day
    const dayCounts = analytics.dayCompletionCounts || {};
    dayCounts[dayName] = (dayCounts[dayName] || 0) + 1;
    analytics.dayCompletionCounts = dayCounts;

    let bestDay = '';
    let bestCount = 0;
    Object.entries(dayCounts).forEach(([day, count]) => {
      if (count > bestCount) {
        bestCount = count;
        bestDay = day;
      }
    });
    analytics.bestWorkoutDay = bestDay;

    activePlan.markModified('workoutAnalytics');

    if (historyLogs.length > 0) {
      await ExerciseHistory.insertMany(historyLogs);
    }

    activePlan.lastUpdated = new Date();
    await activePlan.save();

    res.json({
      message: 'Workout session logged successfully!',
      plan: activePlan,
      volumeLogged: calculatedVolume
    });

  } catch (error) {
    console.error('Log Session Error:', error);
    res.status(500).json({ message: error.message });
  }
};

// ─── POST /api/trainee/workout/exercise-history ───
exports.logExerciseHistory = async (req, res) => {
  try {
    const { exerciseName, weight, reps, sets } = req.body;
    if (!exerciseName || weight === undefined || !reps || !sets) {
      return res.status(400).json({ message: 'All exercise log fields are required.' });
    }

    const log = await ExerciseHistory.create({
      userId: req.user._id,
      exerciseName,
      weight,
      reps,
      sets,
      date: new Date()
    });

    res.status(201).json(log);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// ─── GET /api/trainee/workout/exercise-history ───
exports.getExerciseHistory = async (req, res) => {
  try {
    const { exerciseName, limit = 50 } = req.query;
    const query = { userId: req.user._id };
    if (exerciseName) query.exerciseName = exerciseName;

    const history = await ExerciseHistory.find(query)
      .sort({ date: -1 })
      .limit(parseInt(limit));

    res.json(history);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// ─── GET /api/trainee/workout/analytics ───
exports.getWorkoutAnalytics = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    if (trainee.trainingMode === 'PERSONAL_TRAINING') {
      return res.json({ message: 'Analytics available for self-guided users only.' });
    }

    const activePlan = await DynamicWorkout.findOne({ userId: trainee._id });
    if (!activePlan) {
      return res.json({
        totalWorkouts: 0,
        workoutAdherence: 0,
        bestWorkoutDay: 'N/A',
        missedWorkouts: 0,
        totalVolume: 0
      });
    }

    const analytics = activePlan.workoutAnalytics || {};
    const scheduledDays = Object.values(activePlan.weeklyWorkoutPlan)
      .filter(d => d.exercises && d.exercises.length > 0).length;
    const completedThisWeek = Object.values(activePlan.weeklyWorkoutPlan)
      .filter(d => d.completed).length;
    const missed = Math.max(scheduledDays - completedThisWeek, 0);

    res.json({
      totalWorkouts: analytics.totalWorkouts || 0,
      workoutAdherence: analytics.workoutAdherence || 0,
      bestWorkoutDay: analytics.bestWorkoutDay || 'N/A',
      missedWorkouts: missed,
      totalVolume: analytics.totalVolume || 0,
      cardio: activePlan.cardioRecommendations || getCardioRecommendations(trainee.fitnessGoal)
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// ─── POST /api/trainee/workout/regenerate ───
exports.regenerateWorkoutPlan = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    if (trainee.trainingMode === 'PERSONAL_TRAINING') {
      return res.status(403).json({ message: 'Workout generation not available in personal training mode.' });
    }

    let activePlan = await DynamicWorkout.findOne({ userId: trainee._id });
    activePlan = await upsertDynamicWorkout(trainee, activePlan);

    res.json({
      message: 'Workout plan regenerated successfully!',
      plan: activePlan
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// Export for use in traineeController
exports.generateWeeklyWorkoutPlan = generateWeeklyWorkoutPlan;
exports.upsertDynamicWorkout = upsertDynamicWorkout;

// @desc    Smart Workout Generation Engine for Trainer
exports.generateSmartWorkout = async (req, res) => {
  try {
    const { traineeId } = req.params;
    const { traineeInfo, difficulty } = req.body;

    const exercises = await Exercise.find({ difficulty });

    const generatedPlan = exercises.slice(0, 6).map(ex => ({
      name: ex.name,
      sets: 4,
      reps: '10-12',
      rest: '60s'
    }));

    const workoutPlan = await WorkoutPlan.create({
      trainee: traineeId,
      trainer: req.user._id,
      day: req.body.day || 'Monday',
      exercises: generatedPlan,
      notes: `Generated based on ${traineeInfo?.goal || 'general'} goal.`
    });

    res.status(201).json(workoutPlan);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
