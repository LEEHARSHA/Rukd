const mongoose = require('mongoose');

const UserSettingsSchema = new mongoose.Schema({
  userId: { type: mongoose.Schema.Types.ObjectId, required: true, unique: true },
  role: { type: String, enum: ['trainer', 'trainee'], required: true },
  notifications: {
    workoutReminders: { type: Boolean, default: true },
    mealReminders: { type: Boolean, default: true },
    waterReminders: { type: Boolean, default: true },
    progressCheckReminders: { type: Boolean, default: true },
    coachMessages: { type: Boolean, default: true }
  },
  subscriptionTier: {
    type: String,
    enum: ['Free', 'Pro', 'Elite'],
    default: 'Free'
  },
  connectedGoogle: { type: Boolean, default: false },
  updatedAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('UserSettings', UserSettingsSchema);
