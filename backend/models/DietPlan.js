const mongoose = require('mongoose');

const DietPlanSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  trainer: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainer' },
  day: { type: String, required: true }, // 'Monday', 'Tuesday', etc.
  bmr: { type: Number },
  tdee: { type: Number },
  targetCalories: { type: Number },
  macros: {
    protein: { type: Number },
    carbs: { type: Number },
    fat: { type: Number }
  },
  mealPlan: [{
    type: { type: String }, // Breakfast, Snack, etc.
    foodName: { type: String },
    quantity: { type: String },
    calories: { type: Number },
    protein: { type: Number },
    carbs: { type: Number },
    fats: { type: Number },
    status: { type: String, default: 'Pending' }
  }],
  supplements: [{
    name: { type: String },
    dosage: { type: String },
    timing: { type: String }
  }],
  waterTarget: { type: Number },
  notes: { type: String },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('DietPlan', DietPlanSchema);
