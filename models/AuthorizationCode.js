const mongoose = require('mongoose');

const AuthorizationCodeSchema = new mongoose.Schema({
  authorizationCode: { type: String, unique: true, sparse: true },
  code: { type: String, unique: true, sparse: true },
  trainer: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainer', required: true },
  traineeName: { type: String, required: true },
  traineeDob: { type: Date, required: true },
  expiryDate: { type: Date, required: true },
  isUsed: { type: Boolean, default: false },
  status: { type: String, enum: ['Active', 'Expired', 'Revoked'], default: 'Active' },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('AuthorizationCode', AuthorizationCodeSchema);
