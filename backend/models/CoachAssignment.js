const mongoose = require('mongoose');

const SupplementAssignmentSchema = new mongoose.Schema({
  name: { type: String, required: true },
  dosage: { type: String, default: '' },
  timing: { type: String, default: '' },
  instructions: { type: String, default: '' }
}, { _id: false });

const CoachAssignmentSchema = new mongoose.Schema({
  coach: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainer', required: true },
  trainee: { type: mongoose.Schema.Types.ObjectId, ref: 'Trainee', required: true, unique: true },
  goal: {
    type: String,
    enum: ['BULKING', 'CUTTING', 'FAT_LOSS', 'BODY_RECOMPOSITION'],
    default: 'FAT_LOSS'
  },
  workoutPlan: [{
    day: { type: String },
    exercises: [{
      name: { type: String },
      sets: { type: Number },
      reps: { type: String },
      rest: { type: String },
      notes: { type: String }
    }],
    notes: { type: String }
  }],
  diet: {
    day: { type: String, default: 'Monday' },
    calories: { type: Number, default: 0 },
    protein: { type: Number, default: 0 },
    carbs: { type: Number, default: 0 },
    fats: { type: Number, default: 0 },
    coachNotes: { type: String, default: '' },
    notes: { type: String, default: '' },
    mealPlan: [{
      type: { type: String },
      foodName: { type: String },
      quantity: { type: String },
      calories: { type: Number },
      protein: { type: Number },
      carbs: { type: Number },
      fats: { type: Number },
      status: { type: String, default: 'Pending' }
    }],
    lastUpdated: { type: Date }
  },
  supplements: [SupplementAssignmentSchema],
  createdAt: { type: Date, default: Date.now },
  updatedAt: { type: Date, default: Date.now }
});

CoachAssignmentSchema.pre('save', function (next) {
  this.updatedAt = new Date();
  next();
});

module.exports = mongoose.model('CoachAssignment', CoachAssignmentSchema);
