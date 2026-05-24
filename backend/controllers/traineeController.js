const WorkoutPlan = require('../models/WorkoutPlan');
const DietPlan = require('../models/DietPlan');
const ProgressLog = require('../models/ProgressLog');

// @desc    Get trainee's dashboard data
// @route   GET /api/trainee/dashboard
exports.getDashboard = async (req, res) => {
  try {
    const workout = await WorkoutPlan.find({ trainee: req.user._id });
    const diet = await DietPlan.findOne({ trainee: req.user._id });
    const progress = await ProgressLog.findOne({ trainee: req.user._id }).sort({ date: -1 });

    res.json({
      workout,
      diet,
      progress,
      trainee: req.user
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Log progress
// @route   POST /api/trainee/progress
exports.logProgress = async (req, res) => {
  try {
    const { weight, steps, caloriesBurned, waterIntake } = req.body;
    const log = await ProgressLog.create({
      trainee: req.user._id,
      weight,
      steps,
      caloriesBurned,
      waterIntake
    });
    res.status(201).json(log);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Upload progress photo
// @route   POST /api/trainee/upload-photo
exports.uploadProgressPhoto = async (req, res) => {
  try {
    if (!req.file) {
      return res.status(400).json({ message: 'Please upload a photo' });
    }

    const { type } = req.body; // front, side, back
    const photoUrl = `/uploads/${req.file.filename}`;

    // Find today's log or create a new one
    const startOfDay = new Date();
    startOfDay.setHours(0, 0, 0, 0);
    const endOfDay = new Date();
    endOfDay.setHours(23, 59, 59, 999);

    let log = await ProgressLog.findOne({
      trainee: req.user._id,
      date: { $gte: startOfDay, $lte: endOfDay }
    });

    if (!log) {
      log = await ProgressLog.create({
        trainee: req.user._id,
        photos: [{ url: photoUrl, type }]
      });
    } else {
      log.photos.push({ url: photoUrl, type });
      await log.save();
    }

    res.status(200).json({
      message: 'Photo uploaded successfully',
      photoUrl,
      log
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
