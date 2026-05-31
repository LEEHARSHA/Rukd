const mongoose = require('mongoose');

const MealSchema = new mongoose.Schema({
  foodName: { type: String, required: true },
  quantity: { type: String, required: true },
  calories: { type: Number, required: true },
  protein: { type: Number, required: true },
  carbs: { type: Number, required: true },
  fats: { type: Number, required: true },
  status: { type: String, enum: ['Pending', 'Completed', 'Skipped'], default: 'Pending' }
}, { _id: false });

const DynamicNutritionSchema = new mongoose.Schema({
  userId: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true, unique: true },
  age: { type: Number, required: true },
  gender: { type: String, required: true },
  height: { type: Number, required: true },
  weight: { type: Number, required: true },
  activityLevel: { type: String, required: true },
  fitnessGoal: { type: String, required: true },
  dietType: { type: String, required: true },
  budgetType: { type: String, required: true },

  dailyCalories: { type: Number, required: true },
  proteinTarget: { type: Number, required: true },
  carbTarget: { type: Number, required: true },
  fatTarget: { type: Number, required: true },

  waterTarget: { type: Number, required: true }, // minimum in liters (e.g. 2.8)
  stepGoal: { type: Number, required: true },

  mealPlan: {
    Breakfast: { type: MealSchema, required: true },
    MorningSnack: { type: MealSchema, required: true },
    Lunch: { type: MealSchema, required: true },
    PreWorkout: { type: MealSchema, required: true },
    PostWorkout: { type: MealSchema, required: true },
    Dinner: { type: MealSchema, required: true },
    BeforeBed: { type: MealSchema, required: true }
  },

  supplements: [{ type: String }],
  lastUpdated: { type: Date, default: Date.now }
});

module.exports = mongoose.model('DynamicNutrition', DynamicNutritionSchema);
