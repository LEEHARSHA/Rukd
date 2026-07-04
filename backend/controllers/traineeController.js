const WorkoutPlan = require('../models/WorkoutPlan');
const DietPlan = require('../models/DietPlan');
const CoachAssignment = require('../models/CoachAssignment');
const ProgressLog = require('../models/ProgressLog');
const CalorieLog = require('../models/CalorieLog');
const WaterLog = require('../models/WaterLog');
const SleepLog = require('../models/SleepLog');
const { getWaterForDashboard } = require('./waterController');
const StepLog = require('../models/StepLog');
const AIRecommendation = require('../models/AIRecommendation');
const Trainee = require('../models/Trainee');
const { upsertDynamicWorkout } = require('./workoutController');
const { upsertDynamicNutritionPlan } = require('./nutritionController');

// Helper to calculate AI targets
const calculateAITargets = (trainee) => {
    const weight = trainee.weight || 70;
    const height = trainee.height || 170;
    const age = trainee.age || 25;
    const gender = trainee.gender || 'Male';
    const activityLevel = trainee.activityLevel || 'Sedentary';
    const fitnessGoal = trainee.fitnessGoal || 'BODY_RECOMPOSITION';

    // 1. Calorie Engine (Mifflin-St Jeor)
    let bmr;
    if (gender === 'Male') {
        bmr = 10 * weight + 6.25 * height - 5 * age + 5;
    } else {
        bmr = 10 * weight + 6.25 * height - 5 * age - 161;
    }

    // 2. Activity Multipliers
    const multipliers = {
        'Sedentary': 1.2,
        'Lightly Active': 1.375,
        'Moderately Active': 1.55,
        'Very Active': 1.725,
        'Athlete': 1.9
    };
    const tdee = bmr * (multipliers[activityLevel] || 1.2);

    // 3. Goal Calories
    let calories = tdee;
    let stepGoal = 10000;
    if (fitnessGoal === 'BULKING') {
        calories += 400; // Maintenance + 300-500
        stepGoal = 7000;
    } else if (fitnessGoal === 'CUTTING') {
        calories -= 600; // Maintenance - 500-700
        stepGoal = 11000;
    } else if (fitnessGoal === 'FAT_LOSS') {
        calories -= 500; // Maintenance - 400-600
        stepGoal = 13000;
    } else if (fitnessGoal === 'BODY_RECOMPOSITION') {
        calories -= 150; // Maintenance - 100-200
        stepGoal = 9000;
    } else if (fitnessGoal === 'ATHLETE_TRAINING') {
        calories += 200;
        stepGoal = 12000;
    }

    // 4. Macro Calculator
    const protein = weight * 2.0; // 2.0 g per kg
    const fats = weight * 0.8; // 0.8 g per kg
    const carbs = Math.max((calories - (protein * 4) - (fats * 9)) / 4, 50);

    return {
        dailyCalories: Math.round(calories),
        dailyProtein: Math.round(protein),
        dailyCarbs: Math.round(carbs),
        dailyFats: Math.round(fats),
        dailyWater: Math.round(weight * 40), // Weight * 40ml
        dailySteps: stepGoal
    };
};

// @desc    Update trainee profile/onboarding
// @route   PUT /api/trainee/profile
exports.updateProfile = async (req, res) => {
    try {
        const {
            name, phone, trainingMode, fitnessGoal, gender, age,
            height, weight, activityLevel, dietType, budgetType,
            experienceLevel, trainingDays, equipmentType, injuries,
            dailyCalories, dailyProtein, dailyCarbs, dailyFats, dailyWater, dailySteps,
            hasSeenProgressiveOverloadPopup
        } = req.body;

        const trainee = await Trainee.findById(req.user._id);
        if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

        if (name) trainee.name = name;
        if (phone !== undefined) trainee.phone = phone;
        if (trainingMode) trainee.trainingMode = trainingMode;
        if (fitnessGoal) trainee.fitnessGoal = fitnessGoal.toUpperCase().replace(/ /g, '_');
        if (gender) trainee.gender = gender;
        if (age) trainee.age = parseInt(age) || age;
        if (height) trainee.height = parseFloat(height) || height;
        if (weight) trainee.weight = parseFloat(weight) || weight;
        if (activityLevel) trainee.activityLevel = activityLevel;
        if (dietType) trainee.dietType = dietType;
        if (budgetType) trainee.budgetType = budgetType;
        if (experienceLevel) trainee.experienceLevel = experienceLevel;
        if (trainingDays) trainee.trainingDays = parseInt(trainingDays) || trainingDays;
        if (equipmentType) trainee.equipmentType = equipmentType;
        if (injuries !== undefined) trainee.injuries = injuries;
        if (hasSeenProgressiveOverloadPopup !== undefined) trainee.hasSeenProgressiveOverloadPopup = hasSeenProgressiveOverloadPopup;

        if (dailyCalories) trainee.dailyCalories = dailyCalories;
        if (dailyProtein) trainee.dailyProtein = dailyProtein;
        if (dailyCarbs) trainee.dailyCarbs = dailyCarbs;
        if (dailyFats) trainee.dailyFats = dailyFats;
        if (dailyWater) trainee.dailyWater = dailyWater;
        if (dailySteps) trainee.dailySteps = dailySteps;

        if (fitnessGoal && trainee.trainer) {
          try {
            await CoachAssignment.findOneAndUpdate(
              { trainee: trainee._id },
              { coach: trainee.trainer, trainee: trainee._id, goal: fitnessGoal, updatedAt: new Date() },
              { upsert: true }
            );
            console.log(`[GOAL SAVE] Synced goal from profile update for traineeId=${trainee._id} goal=${fitnessGoal}`);
          } catch (err) {
            console.error(`[GOAL SAVE ERROR] ${err.message}`);
          }
        }

        trainee.isOnboarded = true;

        if (trainee.trainingMode === 'SELF_GUIDED' && trainee.weight > 0 && trainee.height > 0 && !dailyCalories) {
            const targets = calculateAITargets(trainee);
            Object.assign(trainee, targets);
        }

        await trainee.save();

        // Auto-generate dynamic workout plan for self-guided users
        if (trainee.trainingMode === 'SELF_GUIDED' && trainee.experienceLevel && trainee.trainingDays && trainee.equipmentType) {
            try {
                await upsertDynamicWorkout(trainee);
            } catch (workoutErr) {
                console.error('Workout plan generation error:', workoutErr.message);
            }
        }

        // Auto-generate dynamic nutrition plan for self-guided users
        if (trainee.trainingMode === 'SELF_GUIDED' && trainee.dietType && trainee.budgetType) {
            try {
                await upsertDynamicNutritionPlan(trainee, false);
            } catch (nutritionErr) {
                console.error('Nutrition plan generation error:', nutritionErr.message);
            }
        }

        res.json(trainee);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

// @desc    Get trainee's dashboard data
// @route   GET /api/trainee/dashboard
exports.getDashboard = async (req, res) => {
  try {
    const today = new Date().toISOString().split('T')[0];
    const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
    const dayName = days[new Date().getDay()];

    const workout = await WorkoutPlan.find({ trainee: req.user._id });
    let diet = await DietPlan.findOne({ trainee: req.user._id, day: dayName });
    if (!diet) {
      const coachAssignment = await CoachAssignment.findOne({ trainee: req.user._id }).lean();
      if (coachAssignment && coachAssignment.diet) {
        console.log(`[DIET LOAD] Using coach assignment diet for trainee ${req.user._id} day ${dayName}`);
        diet = {
          day: dayName,
          targetCalories: coachAssignment.diet.calories || 0,
          macros: {
            protein: coachAssignment.diet.protein || 0,
            carbs: coachAssignment.diet.carbs || 0,
            fat: coachAssignment.diet.fats || 0
          },
          mealPlan: coachAssignment.diet.mealPlan || [],
          supplements: [],
          notes: coachAssignment.diet.notes || coachAssignment.diet.coachNotes || ''
        };
      }
    }

    // AUTO DIET GENERATION FOR PERSONAL TRAINING
    if (!diet && req.user.trainingMode === 'PERSONAL_TRAINING' && req.user.dailyCalories > 0) {
        console.log(`[DIET LOAD] Today's diet empty for trainee ${req.user._id}. Auto-generating from coach targets.`);
        const { generateCustomMealPlan } = require('./nutritionController');

        const generated = generateCustomMealPlan(
            req.user.dailyCalories,
            req.user.dailyProtein,
            req.user.dailyCarbs,
            req.user.dailyFats,
            req.user.dietType || 'Non Vegetarian',
            req.user.budgetType || 'Medium Budget',
            dayName
        );

        const mealPlan = Object.keys(generated).map(type => ({
            type,
            ...generated[type]
        }));

        diet = await DietPlan.create({
            trainee: req.user._id,
            trainer: req.user.trainer,
            day: dayName,
            targetCalories: req.user.dailyCalories,
            macros: {
                protein: req.user.dailyProtein,
                carbs: req.user.dailyCarbs,
                fat: req.user.dailyFats
            },
            mealPlan,
            waterTarget: req.user.dailyWater
        });
        console.log(`[MONGODB UPDATE] Auto-generated and saved diet for trainee ${req.user._id} day ${dayName}`);
    } else if (diet) {
        console.log(`[DIET LOAD] Found existing diet for trainee ${req.user._id} day ${dayName}`);
    }

    const progress = await ProgressLog.findOne({ trainee: req.user._id }).sort({ date: -1 });

    // Additional data for Self-Guided
    const calorieLogs = await CalorieLog.find({ trainee: req.user._id, date: today });
    const stepLog = await StepLog.findOne({ trainee: req.user._id, date: today });

    const consumedCalories = calorieLogs.reduce((acc, curr) => acc + curr.calories, 0);
    const consumedProtein = calorieLogs.reduce((acc, curr) => acc + curr.protein, 0);
    const consumedCarbs = calorieLogs.reduce((acc, curr) => acc + curr.carbs, 0);
    const consumedFats = calorieLogs.reduce((acc, curr) => acc + curr.fats, 0);

    const waterTracker = await getWaterForDashboard(req.user._id, req.user);
    const consumedWater = Math.round(waterTracker.currentLiters * 10) / 10;

    let coachAssignment = null;
    if (req.user.trainingMode === 'PERSONAL_TRAINING' && req.user.trainer) {
      coachAssignment = await CoachAssignment.findOne({ trainee: req.user._id }).lean();
    }

    res.json({
      workout,
      diet,
      progress,
      trainee: req.user,
      waterTracker,
      coachAssignment,
      stats: {
          consumedCalories,
          consumedProtein,
          consumedCarbs,
          consumedFats,
          consumedWater,
          steps: stepLog ? stepLog.steps : 0
      }
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

exports.logCalories = async (req, res) => {
    try {
        const { calories, protein, carbs, fats, mealName } = req.body;
        const log = await CalorieLog.create({
            trainee: req.user._id,
            date: new Date().toISOString().split('T')[0],
            calories, protein, carbs, fats, mealName
        });
        res.status(201).json(log);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.logWater = async (req, res) => {
    try {
        const { addWater } = require('./waterController');
        req.body.amount = req.body.amount || 250;
        return addWater(req, res);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.logSteps = async (req, res) => {
    try {
        const { steps, source, stepGoal } = req.body;
        const date = new Date().toISOString().split('T')[0];
        let log = await StepLog.findOne({ trainee: req.user._id, date });
        if (log) {
            log.steps = steps;
            if (source) log.source = source;
            if (stepGoal) log.stepGoal = stepGoal;
            await log.save();
        } else {
            log = await StepLog.create({
                trainee: req.user._id,
                date,
                steps,
                source: source || 'Manual',
                stepGoal: stepGoal
            });
        }
        res.status(201).json(log);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.getAIRecommendation = async (req, res) => {
    try {
        const rec = await AIRecommendation.findOne({ trainee: req.user._id }).sort({ createdAt: -1 });
        res.json(rec);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.logSleep = async (req, res) => {
    try {
        const { hours, date } = req.body;
        const sleepDate = date || new Date().toISOString().split('T')[0];

        let status, message, color, icon;

        if (hours < 6) {
            status = 'Poor Recovery';
            message = 'Good sleep cycle is required to build good muscles.';
            color = 'Red';
            icon = '😴';
        } else if (hours <= 8) {
            status = 'Good Recovery';
            message = 'Good amount of sleep.';
            color = 'Green';
            icon = '🌙';
        } else if (hours <= 10) {
            status = 'Excellent Recovery';
            message = 'Your muscles will thank you.';
            color = 'NeonGreen';
            icon = '💪';
        } else {
            status = 'Oversleeping';
            message = 'More sleep is good, but it may affect your mood and mind.';
            color = 'Orange';
            icon = '🛌';
        }

        const log = await SleepLog.findOneAndUpdate(
            { trainee: req.user._id, date: sleepDate },
            { hours, status, message, color, icon },
            { upsert: true, new: true }
        );

        res.status(201).json(log);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.getSleepAnalytics = async (req, res) => {
    try {
        const logs = await SleepLog.find({ trainee: req.user._id })
            .sort({ date: -1 })
            .limit(30);

        if (logs.length === 0) return res.json({ average: 0, streak: 0 });

        const average = logs.reduce((acc, curr) => acc + curr.hours, 0) / logs.length;

        let streak = 0;
        const today = new Date().toISOString().split('T')[0];

        // Simple streak calculation
        for (let i = 0; i < logs.length; i++) {
            if (logs[i].hours >= 6) streak++;
            else break;
        }

        const bestDay = [...logs].sort((a, b) => b.hours - a.hours)[0];
        const worstDay = [...logs].sort((a, b) => a.hours - b.hours)[0];

        res.json({
            average: Math.round(average * 10) / 10,
            streak,
            bestDay: bestDay.date,
            worstDay: worstDay.date,
            recent: logs[0]
        });
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.updateSelfDiet = async (req, res) => {
    try {
        const { dietPlan, day } = req.body;
        const diet = await DietPlan.findOneAndUpdate(
            { trainee: req.user._id, day: day },
            {
                ...dietPlan,
                trainee: req.user._id,
                day: day
            },
            { upsert: true, new: true }
        );
        res.json({ message: 'Diet plan updated', diet });
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.getDietByDay = async (req, res) => {
    try {
        const { day } = req.params;
        let diet = await DietPlan.findOne({ trainee: req.user._id, day });
        if (!diet) {
            const coachAssignment = await CoachAssignment.findOne({ trainee: req.user._id }).lean();
            if (coachAssignment && coachAssignment.diet) {
                diet = {
                    day,
                    targetCalories: coachAssignment.diet.calories || 0,
                    macros: {
                        protein: coachAssignment.diet.protein || 0,
                        carbs: coachAssignment.diet.carbs || 0,
                        fat: coachAssignment.diet.fats || 0
                    },
                    mealPlan: coachAssignment.diet.mealPlan || [],
                    supplements: [],
                    notes: coachAssignment.diet.notes || coachAssignment.diet.coachNotes || ''
                };
            }
        }
        res.json(diet);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.logProgress = async (req, res) => {
    try {
        const { weight, bodyFat, steps, caloriesBurned, waterIntake } = req.body;
        const today = new Date().toISOString().split('T')[0];

        let progress = await ProgressLog.findOne({
            trainee: req.user._id,
            date: {
                $gte: new Date(today),
                $lt: new Date(new Date(today).getTime() + 24 * 60 * 60 * 1000)
            }
        });

        if (progress) {
            if (weight !== undefined) progress.weight = weight;
            if (bodyFat !== undefined) progress.bodyFat = bodyFat;
            if (steps !== undefined) progress.steps = steps;
            if (caloriesBurned !== undefined) progress.caloriesBurned = caloriesBurned;
            if (waterIntake !== undefined) progress.waterIntake = waterIntake;
            await progress.save();
        } else {
            progress = await ProgressLog.create({
                trainee: req.user._id,
                date: new Date(),
                weight,
                bodyFat,
                steps,
                caloriesBurned,
                waterIntake
            });
        }

        // Update trainee's current weight if provided
        if (weight) {
            const trainee = await Trainee.findById(req.user._id);
            if (trainee) {
                trainee.weight = weight;
                await trainee.save();
            }
        }

        res.status(201).json(progress);
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};

exports.uploadProgressPhoto = async (req, res) => {
    try {
        if (!req.file) {
            return res.status(400).json({ message: 'Please upload a photo' });
        }

        const type = req.body.type || 'front'; // front, side, back
        const url = `/uploads/${req.file.filename}`;
        const today = new Date().toISOString().split('T')[0];

        // Find progress log for today, or create a new one
        let progress = await ProgressLog.findOne({
            trainee: req.user._id,
            date: {
                $gte: new Date(today),
                $lt: new Date(new Date(today).getTime() + 24 * 60 * 60 * 1000)
            }
        });

        if (!progress) {
            progress = await ProgressLog.create({
                trainee: req.user._id,
                date: new Date(),
                photos: [{ url, type }]
            });
        } else {
            // Check if there is already a photo of the same type today
            const photoIndex = progress.photos.findIndex(p => p.type === type);
            if (photoIndex > -1) {
                // Update existing photo
                progress.photos[photoIndex].url = url;
                progress.photos[photoIndex].uploadedAt = new Date();
            } else {
                // Add new photo
                progress.photos.push({ url, type });
            }
            await progress.save();
        }

        res.json({
            message: 'Photo uploaded successfully',
            progress
        });
    } catch (error) {
        res.status(500).json({ message: error.message });
    }
};
