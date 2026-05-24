const WorkoutPlan = require('../models/WorkoutPlan');
const Exercise = require('../models/Exercise');

// @desc    Smart Workout Generation Engine
// @route   POST /api/trainer/generate-workout/:traineeId
exports.generateSmartWorkout = async (req, res) => {
  try {
    const { traineeId } = req.params;
    const { traineeInfo, difficulty, availableDays } = req.body;

    // Logic for workout generation based on:
    // Age, Gender, Weight, Height, Goal, Level

    const exercises = await Exercise.find({ difficulty });

    // Simple mock logic for production-ready structure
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
      notes: `Generated based on ${traineeInfo.goal} goal.`
    });

    res.status(201).json(workoutPlan);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
