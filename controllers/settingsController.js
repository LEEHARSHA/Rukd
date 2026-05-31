const UserSettings = require('../models/UserSettings');
const Trainee = require('../models/Trainee');
const Trainer = require('../models/Trainer');

const defaultNotifications = () => ({
  workoutReminders: true,
  mealReminders: true,
  waterReminders: true,
  progressCheckReminders: true,
  coachMessages: true
});

async function getOrCreateSettings(userId, role) {
  let settings = await UserSettings.findOne({ userId });
  if (!settings) {
    settings = await UserSettings.create({
      userId,
      role,
      notifications: defaultNotifications()
    });
  }
  return settings;
}

// @route GET /api/trainee/settings
exports.getTraineeSettings = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    const settings = await getOrCreateSettings(trainee._id, 'trainee');
    const connectedGoogle = !!trainee.email && trainee.email.includes('@');

    res.json({
      profile: trainee,
      settings,
      appVersion: '1.0.0',
      connectedGoogle
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @route PUT /api/trainee/settings
exports.updateTraineeSettings = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    const {
      name, phone, notifications, subscriptionTier,
      fitnessGoal, activityLevel, dietType, budgetType,
      weight, height, age, trainingMode,
      dailyCalories, dailyProtein, dailyWater, dailySteps
    } = req.body;

    if (name) trainee.name = name;
    if (phone !== undefined) trainee.phone = phone;
    if (fitnessGoal) trainee.fitnessGoal = fitnessGoal.toUpperCase().replace(/ /g, '_');
    if (activityLevel) trainee.activityLevel = activityLevel;
    if (dietType) trainee.dietType = dietType;
    if (budgetType) trainee.budgetType = budgetType;
    if (weight) trainee.weight = parseFloat(weight);
    if (height) trainee.height = parseFloat(height);
    if (age) trainee.age = parseInt(age);
    if (trainingMode) trainee.trainingMode = trainingMode;
    if (dailyCalories) trainee.dailyCalories = dailyCalories;
    if (dailyProtein) trainee.dailyProtein = dailyProtein;
    if (dailyWater) trainee.dailyWater = dailyWater;
    if (dailySteps) trainee.dailySteps = dailySteps;

    await trainee.save();

    const settings = await getOrCreateSettings(trainee._id, 'trainee');
    if (notifications) {
      Object.assign(settings.notifications, notifications);
    }
    if (subscriptionTier) settings.subscriptionTier = subscriptionTier;
    settings.updatedAt = new Date();
    await settings.save();

    res.json({
      message: 'Settings updated',
      profile: trainee,
      settings
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @route GET /api/trainer/profile
exports.getTrainerProfile = async (req, res) => {
  try {
    const trainer = await Trainer.findById(req.user._id).select('-password');
    if (!trainer) return res.status(404).json({ message: 'Trainer not found' });

    const activeClients = await Trainee.countDocuments({
      trainer: req.user._id,
      status: 'Active'
    });
    const settings = await getOrCreateSettings(trainer._id, 'trainer');

    res.json({
      profile: trainer,
      activeClients,
      settings,
      appVersion: '1.0.0',
      connectedGoogle: !!trainer.email
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @route PUT /api/trainer/profile
exports.updateTrainerProfile = async (req, res) => {
  try {
    const trainer = await Trainer.findById(req.user._id);
    if (!trainer) return res.status(404).json({ message: 'Trainer not found' });

    const { name, phone, gymName, gymAddress, experience, specialization, notifications, subscriptionTier } = req.body;

    if (name) trainer.name = name;
    if (phone) trainer.phone = phone;
    if (gymName) trainer.gymName = gymName;
    if (gymAddress) trainer.gymAddress = gymAddress;
    if (experience !== undefined) trainer.experience = parseInt(experience) || 0;
    if (specialization !== undefined) trainer.specialization = specialization;

    await trainer.save();

    const settings = await getOrCreateSettings(trainer._id, 'trainer');
    if (notifications) Object.assign(settings.notifications, notifications);
    if (subscriptionTier) settings.subscriptionTier = subscriptionTier;
    settings.updatedAt = new Date();
    await settings.save();

    const activeClients = await Trainee.countDocuments({ trainer: req.user._id, status: 'Active' });

    res.json({
      message: 'Profile updated',
      profile: trainer,
      activeClients,
      settings
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
