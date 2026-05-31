const mongoose = require('mongoose');

const SleepLogSchema = new mongoose.Schema({
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true },
  date: { type: String, required: true }, // YYYY-MM-DD
  hours: { type: Number, required: true },
  message: { type: String },
  status: { type: String },
  color: { type: String },
  icon: { type: String },
  createdAt: { type: Date, default: Date.now }
});

// Ensure unique log per trainee per day
SleepLogSchema.index({ trainee: 1, date: 1 }, { unique: true });

module.exports = mongoose.model('SleepLog', SleepLogSchema);
