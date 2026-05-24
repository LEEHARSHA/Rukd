const mongoose = require('mongoose');

const DietPlanSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  trainer: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainer', required: true },
  bmr: { type: Number },
  tdee: { type: Number },
  targetCalories: { type: Number },
  macros: {
    protein: { type: Number },
    carbs: { type: Number },
    fat: { type: Number }
  },
  meals: [{
    time: { type: String },
    type: { type: String, enum: ['Veg', 'Non-Veg'] },
    description: { type: String }
  }],
  supplements: [{ type: String }],
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('DietPlan', DietPlanSchema);
