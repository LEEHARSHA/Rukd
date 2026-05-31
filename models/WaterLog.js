const mongoose = require('mongoose');

const WaterLogSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  date: { type: String, required: true }, // Format: YYYY-MM-DD
  amount: { type: Number, required: true }, // in ml
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('WaterLog', WaterLogSchema);
