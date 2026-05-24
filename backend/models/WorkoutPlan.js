const mongoose = require('mongoose');

const WorkoutPlanSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  trainer: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainer', required: true },
  day: { type: String, required: true }, // e.g., 'Monday'
  exercises: [{
    name: { type: String, required: true },
    sets: { type: Number, required: true },
    reps: { type: String, required: true }, // e.g., '12' or '10-12'
    rest: { type: String }, // e.g., '60s'
    notes: { type: String }
  }],
  notes: { type: String },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('WorkoutPlan', WorkoutPlanSchema);
