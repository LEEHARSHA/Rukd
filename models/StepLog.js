const mongoose = require('mongoose');

const StepLogSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  date: { type: String, required: true }, // Format: YYYY-MM-DD
  steps: { type: Number, required: true },
  stepGoal: { type: Number },
  source: { type: String, enum: ['HealthConnect', 'Sensor', 'Manual'], default: 'Manual' },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('StepLog', StepLogSchema);
