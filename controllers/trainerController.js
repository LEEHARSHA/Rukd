const Trainee = require('../models/Trainee');
const AuthorizationCode = require('../models/AuthorizationCode');
const ProgressLog = require('../models/ProgressLog');
const WorkoutPlan = require('../models/WorkoutPlan');
const DietPlan = require('../models/DietPlan');
const crypto = require('crypto');

// Helper to generate RUKD-XXXX-XXXX code
const generateAuthCode = () => {
  const part1 = crypto.randomBytes(2).toString('hex').toUpperCase();
  const part2 = crypto.randomBytes(2).toString('hex').toUpperCase();
  return `RUKD-${part1}-${part2}`;
};

// @desc    Create a new trainee and generate auth code
// @route   POST /api/trainer/trainees
exports.createTrainee = async (req, res) => {
  try {
    const { name, email, dob, gender, height, weight, goal, expiryDays, authorizationCode } = req.body;

    const traineeExists = await Trainee.findOne({ email });
    if (email && traineeExists) {
      return res.status(400).json({ message: 'Trainee with this email already exists' });
    }

    const code = authorizationCode || generateAuthCode();

    // Check if code already exists
    const codeExists = await AuthorizationCode.findOne({ code });
    if (codeExists) {
      return res.status(400).json({ message: 'This authorization code is already in use. Please create a unique one.' });
    }

    // Calculate expiry date
    const expiryDate = new Date();
    expiryDate.setDate(expiryDate.getDate() + (parseInt(expiryDays) || 30));

    // Ensure goal matches enum: ['Bulk', 'Cut', 'Recomposition', 'Fat Loss']
    let validGoal = goal;
    const allowedGoals = ['Bulk', 'Cut', 'Recomposition', 'Fat Loss'];
    if (!allowedGoals.includes(goal)) {
        validGoal = 'Fat Loss'; // Default if not matched
    }

    // Ensure gender matches enum: ['Male', 'Female', 'Other']
    let validGender = gender;
    const allowedGenders = ['Male', 'Female', 'Other'];
    if (!allowedGenders.includes(gender)) {
        validGender = 'Male';
    }

    const trainee = await Trainee.create({
      name,
      email,
      dob: dob || new Date('2000-01-01'),
      gender: validGender,
      height: height || 0,
      weight: weight || 0,
      goal: validGoal,
      trainer: req.user._id,
      authorizationCode: code
    });

    try {
      await AuthorizationCode.create({
        code,
        trainer: req.user._id,
        traineeName: name,
        traineeDob: dob || new Date('2000-01-01'),
        expiryDate
      });
    } catch (authError) {
      // Clean up pre-created trainee document if code generation fails
      await Trainee.findByIdAndDelete(trainee._id);
      throw authError;
    }

    res.status(201).json({
      message: 'Trainee created successfully',
      trainee,
      code
    });
  } catch (error) {
    console.error('Create Trainee Error:', error);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Activate trainee and set password
// @route   POST /api/trainer/activate-trainee/:id
exports.activateTrainee = async (req, res) => {
  try {
    const { password } = req.body;
    const trainee = await Trainee.findById(req.params.id);

    if (!trainee || trainee.trainer.toString() !== req.user._id.toString()) {
      return res.status(404).json({ message: 'Trainee not found' });
    }

    if (!password) {
      return res.status(400).json({ message: 'Please provide a password for the trainee' });
    }

    trainee.password = password;
    trainee.status = 'Active';
    await trainee.save();

    res.json({
      message: 'Trainee account activated successfully',
      trainee: {
        _id: trainee._id,
        name: trainee.name,
        email: trainee.email,
        status: trainee.status
      }
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Get all trainees for a trainer (including pending)
// @route   GET /api/trainer/trainees
exports.getTrainees = async (req, res) => {
  try {
    const trainees = await Trainee.find({ trainer: req.user._id }).sort({ createdAt: -1 });
    res.json(trainees);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update trainee status (Deactivate/Suspend)
// @route   PATCH /api/trainer/trainees/:id
exports.updateTraineeStatus = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.params.id);
    if (!trainee || trainee.trainer.toString() !== req.user._id.toString()) {
      return res.status(404).json({ message: 'Trainee not found' });
    }

    trainee.isActive = req.body.isActive !== undefined ? req.body.isActive : trainee.isActive;
    await trainee.save();

    res.json({ message: 'Trainee status updated', trainee });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Get trainee progress logs
// @route   GET /api/trainer/trainee-progress/:traineeId
exports.getTraineeProgress = async (req, res) => {
  try {
    const { startDate, endDate } = req.query;
    let query = { trainee: req.params.traineeId };

    if (startDate && endDate) {
      query.date = {
        $gte: new Date(startDate),
        $lte: new Date(endDate)
      };
    }

    const logs = await ProgressLog.find(query).sort({ date: -1 });
    res.json(logs);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Get monthly comparison photos
// @route   GET /api/trainer/trainee-comparison/:traineeId
exports.getTraineeComparison = async (req, res) => {
  try {
    const { month1, year1, month2, year2, type } = req.query; // type: front, side, back

    const getPhotoForMonth = async (month, year) => {
      const start = new Date(year, month - 1, 1);
      const end = new Date(year, month, 0, 23, 59, 59);

      const logs = await ProgressLog.find({
        trainee: req.params.traineeId,
        date: { $gte: start, $lte: end },
        'photos.type': type
      }).sort({ date: 1 });

      if (logs.length === 0) return null;

      // Return the first photo of the month for that type
      for (const log of logs) {
        const photo = log.photos.find(p => p.type === type);
        if (photo) return { url: photo.url, date: log.date };
      }
      return null;
    };

    const photo1 = await getPhotoForMonth(month1, year1);
    const photo2 = await getPhotoForMonth(month2, year2);

    res.json({ photo1, photo2 });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update/Create workout plan for trainee
// @route   POST /api/trainer/workout
exports.updateWorkout = async (req, res) => {
  try {
    const { traineeId, workoutPlan } = req.body;

    // Remove all existing plans for this trainee to ensure a clean state
    // (Alternative: only delete the days provided in workoutPlan, but
    // replacing the whole week is often safer for this type of UI)
    await WorkoutPlan.deleteMany({ trainee: traineeId });

    if (workoutPlan && workoutPlan.length > 0) {
      const plans = workoutPlan.map(plan => ({
        ...plan,
        trainee: traineeId,
        trainer: req.user._id
      }));
      await WorkoutPlan.insertMany(plans);
    }

    res.json({ message: 'Workout plan updated successfully' });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update/Create diet plan for trainee
// @route   POST /api/trainer/diet
exports.updateDiet = async (req, res) => {
  try {
    const { traineeId, dietPlan } = req.body;

    const diet = await DietPlan.findOneAndUpdate(
      { trainee: traineeId },
      {
        ...dietPlan,
        trainer: req.user._id,
        trainee: traineeId
      },
      { upsert: true, new: true }
    );

    res.json({ message: 'Diet plan updated successfully', diet });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
