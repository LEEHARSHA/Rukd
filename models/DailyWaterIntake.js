const mongoose = require('mongoose');

const DailyWaterIntakeSchema = new mongoose.Schema({
  userId: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  currentWaterIntake: { type: Number, default: 0 }, // ml
  dailyWaterGoal: { type: Number, required: true }, // ml (weight × 40)
  date: { type: String, required: true }, // YYYY-MM-DD
  goalMet: { type: Boolean, default: false },
  updatedAt: { type: Date, default: Date.now }
});

DailyWaterIntakeSchema.index({ userId: 1, date: 1 }, { unique: true });

module.exports = mongoose.model('DailyWaterIntake', DailyWaterIntakeSchema);
