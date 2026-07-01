const mongoose = require('mongoose');

const RecipeSchema = new mongoose.Schema({
  name: { type: String, required: true },
  type: { type: String, enum: ['Breakfast', 'Lunch', 'Dinner', 'Snack'], required: true },
  calories: { type: Number, required: true },
  protein: { type: Number, required: true },
  carbs: { type: Number, required: true },
  fats: { type: Number, required: true },
  ingredients: [{ type: String }],
  steps: [{ type: String }],
  prepTime: { type: String }, // e.g. '15 mins'
  goal: { type: String, enum: ['BULKING', 'CUTTING', 'FAT_LOSS', 'BODY_RECOMPOSITION', 'ANY'], default: 'ANY' },
  dietType: { type: String, enum: ['Vegetarian', 'Non Vegetarian', 'Eggitarian', 'Vegan', 'ANY'], default: 'ANY' },
  imageUrl: { type: String },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('Recipe', RecipeSchema);
