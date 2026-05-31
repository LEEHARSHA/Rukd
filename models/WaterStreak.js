const mongoose = require('mongoose');

const WaterStreakSchema = new mongoose.Schema({
  userId: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true, unique: true },
  currentStreak: { type: Number, default: 0 },
  longestStreak: { type: Number, default: 0 },
  lastGoalMetDate: { type: String, default: null },
  achievements: { type: [String], default: [] },
  totalGoalDays: { type: Number, default: 0 }
});

module.exports = mongoose.model('WaterStreak', WaterStreakSchema);
