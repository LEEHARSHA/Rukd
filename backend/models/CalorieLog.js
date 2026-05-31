const mongoose = require('mongoose');

const CalorieLogSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  date: { type: String, required: true }, // Format: YYYY-MM-DD
  mealName: { type: String },
  calories: { type: Number, required: true },
  protein: { type: Number, default: 0 },
  carbs: { type: Number, default: 0 },
  fats: { type: Number, default: 0 },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('CalorieLog', CalorieLogSchema);
