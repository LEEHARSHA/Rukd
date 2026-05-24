const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');

const TraineeSchema = new mongoose.Schema({
  name: { type: String, required: true },
  email: { type: String, unique: true, sparse: true },
  password: { type: String },
  dob: { type: Date, required: true },
  gender: { type: String, enum: ['Male', 'Female', 'Other'], required: true },
  height: { type: Number, required: true }, // in cm
  weight: { type: Number, required: true }, // in kg
  goal: {
    type: String,
    enum: ['Bulk', 'Cut', 'Recomposition', 'Fat Loss'],
    required: true
  },
  trainer: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainer', required: true },
  authorizationCode: { type: String, required: true, unique: true },
  status: {
    type: String,
    enum: ['Pending', 'Active'],
    default: 'Pending'
  },
  isActive: { type: Boolean, default: true },
  role: { type: String, default: 'trainee' },
  createdAt: { type: Date, default: Date.now }
});

TraineeSchema.pre('save', async function(next) {
  if (!this.isModified('password') || !this.password) return next();
  this.password = await bcrypt.hash(this.password, 10);
  next();
});

TraineeSchema.methods.comparePassword = async function(candidatePassword) {
  if (!this.password) return false;
  return await bcrypt.compare(candidatePassword, this.password);
};

module.exports = mongoose.model('Trainee', TraineeSchema);
