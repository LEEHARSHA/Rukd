const mongoose = require('mongoose');

const SupplementSchema = new mongoose.Schema({
  name: { type: String, required: true },
  category: {
    type: String,
    enum: ['Protein Powder', 'Creatine', 'Pre-workout', 'Mass Gainers', 'Fish Oil', 'Vitamins', 'Other'],
    required: true
  },
  benefits: { type: String },
  usage: { type: String },
  description: { type: String },
  imageUrl: { type: String },
  createdAt: { type: Date, default: Date.now }
});

module.exports = mongoose.model('Supplement', SupplementSchema);
