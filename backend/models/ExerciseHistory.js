const mongoose = require('mongoose');

const ExerciseHistorySchema = new mongoose.Schema({
  userId: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  exerciseName: { type: String, required: true },
  weight: { type: Number, required: true }, // in kg
  reps: { type: Number, required: true },
  sets: { type: Number, required: true },
  date: { type: Date, default: Date.now }
});

module.exports = mongoose.model('ExerciseHistory', ExerciseHistorySchema);
