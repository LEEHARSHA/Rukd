const mongoose = require('mongoose');

const AIRecommendationSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  weekEnding: { type: String, required: true },
  summary: { type: String },
  suggestions: [{ type: String }],
  adjustments: {
    calories: { type: Number },
    protein: { type: Number },
    intensity: { type: String }
  },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('AIRecommendation', AIRecommendationSchema);
