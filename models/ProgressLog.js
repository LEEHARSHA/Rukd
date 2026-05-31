const mongoose = require('mongoose');

const ProgressLogSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  weight: { type: Number },
  bodyFat: { type: Number },
  photos: [{
    url: { type: String },
    type: { type: String, enum: ['front', 'side', 'back'] },
    uploadedAt: { type: Date, default: Date.now }
  }],
  steps: { type: Number },
  caloriesBurned: { type: Number },
  waterIntake: { type: Number }, // in liters or glasses
  date: { type: Date, default: Date.now }
});

module.exports = mongoose.model('ProgressLog', ProgressLogSchema);
