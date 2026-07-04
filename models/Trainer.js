const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');

const TrainerSchema = new mongoose.Schema({
  name: { type: String, required: true },
  email: { type: String, required: true, unique: true },
  password: { type: String, required: true },
  phone: { type: String, required: true },
  gymName: { type: String, required: true },
  gymAddress: { type: String, required: true },
  gstNumber: { type: String },
  govtIdUrl: { type: String }, // Placeholder for file upload URL
  profilePhoto: { type: String },
  googleUid: { type: String, sparse: true, index: true },
  experience: { type: Number, required: true },
  specialization: { type: String, default: '' },
  status: {
    type: String,
    enum: ['Pending', 'Approved', 'Rejected'],
    default: 'Pending'
  },
  role: { type: String, default: 'trainer' },
  createdAt: { type: Date, default: Date.now }
});

TrainerSchema.pre('save', async function(next) {
  if (!this.isModified('password')) return next();
  this.password = await bcrypt.hash(this.password, 10);
  next();
});

TrainerSchema.methods.comparePassword = async function(candidatePassword) {
  return await bcrypt.compare(candidatePassword, this.password);
};

module.exports = mongoose.model('Trainer', TrainerSchema);
