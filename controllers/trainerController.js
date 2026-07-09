const Trainee = require('../models/Trainee');
const AuthorizationCode = require('../models/AuthorizationCode');
const ProgressLog = require('../models/ProgressLog');
const WorkoutPlan = require('../models/WorkoutPlan');
const DietPlan = require('../models/DietPlan');
const CoachAssignment = require('../models/CoachAssignment');
const DailyWaterIntake = require('../models/DailyWaterIntake');
const WaterStreak = require('../models/WaterStreak');
const WaterLog = require('../models/WaterLog');
const SleepLog = require('../models/SleepLog');
const CalorieLog = require('../models/CalorieLog');
const StepLog = require('../models/StepLog');
const crypto = require('crypto');
const bcrypt = require('bcryptjs');
const { generateCustomMealPlan } = require('./nutritionController');

const traineeOwnedByTrainer = (trainee, trainerId) => {
  if (!trainee || !trainee.trainer || !trainerId) return false;
  return trainee.trainer.toString() === trainerId.toString();
};

const normalizeGoal = (goal) => {
  if (!goal) return 'FAT_LOSS';
  return String(goal).toUpperCase().replace(/ /g, '_');
};

// Helper to generate ANUP-XXXX-XXXX code
const generateAuthCode = () => {
  const part1 = crypto.randomBytes(2).toString('hex').toUpperCase();
  const part2 = crypto.randomBytes(2).toString('hex').toUpperCase();
  return `ANUP-${part1}-${part2}`;
};

// @desc    Create a new trainee and generate auth code
// @route   POST /api/trainer/trainees
exports.createTrainee = async (req, res) => {
  try {
    const { name, email, dob, gender, height, weight, goal, expiryDays, authorizationCode } = req.body;

    if (email && email.trim() !== "") {
      const traineeExists = await Trainee.findOne({ email: email.toLowerCase() });
      if (traineeExists) {
        return res.status(400).json({ message: 'Trainee with this email already exists' });
      }
    }

    const code = (authorizationCode || generateAuthCode()).toUpperCase();
    console.log(`[CODE GENERATION] Generated code=${code}`);

    // Check if code already exists
    const codeExists = await AuthorizationCode.findOne({
      code: code
    });
    if (codeExists) {
      console.log(`[CODE DUPLICATE] Code already in use=${code}`);
      return res.status(400).json({ message: 'This authorization code is already in use. Please create a unique one.' });
    }

    // Calculate expiry date
    const expiryDate = new Date();
    expiryDate.setDate(expiryDate.getDate() + (parseInt(expiryDays) || 30));
    console.log(`[CODE EXPIRY] Set expiry date to=${expiryDate}`);

    // Ensure goal matches enum: ['BULKING', 'CUTTING', 'FAT_LOSS', 'BODY_RECOMPOSITION']
    const goalMap = {
        'Bulk': 'BULKING',
        'Bulking': 'BULKING',
        'Cut': 'CUTTING',
        'Cutting': 'CUTTING',
        'Fat Loss': 'FAT_LOSS',
        'Recomposition': 'BODY_RECOMPOSITION',
        'Body Recomposition': 'BODY_RECOMPOSITION'
    };
    const validGoal = goalMap[goal] || 'FAT_LOSS';

    // Ensure gender matches enum: ['Male', 'Female', 'Other']
    let validGender = gender;
    const allowedGenders = ['Male', 'Female', 'Other'];
    if (!allowedGenders.includes(gender)) {
        validGender = 'Male';
    }

    const traineeData = {
      name,
      dob: dob || new Date('2000-01-01'),
      gender: validGender,
      height: height || 0,
      weight: weight || 0,
      fitnessGoal: validGoal,
      trainer: req.user._id,
      authorizationCode: code
    };

    if (email && email.trim() !== "") {
      traineeData.email = email.toLowerCase();
    }

    console.log(`[TRAINEE CREATION] Creating trainee with data - name=${name}, trainer=${req.user._id}, code=${code}`);
    const trainee = await Trainee.create(traineeData);
    console.log(`[TRAINEE CREATED] Trainee created - traineeId=${trainee._id}`);

    try {
      console.log(`[AUTH_CODE_CREATION] Creating AuthorizationCode - code=${code}, trainer=${req.user._id}, expiry=${expiryDate}`);
      const authCodeDoc = await AuthorizationCode.create({
        code,
        trainer: req.user._id,
        traineeName: name,
        traineeDob: traineeData.dob,
        expiryDate,
        status: 'Active',  // Explicitly set status
        isUsed: false      // Explicitly set isUsed
      });
      console.log(`[AUTH_CODE_CREATED] AuthorizationCode created - authCodeId=${authCodeDoc._id}, status=${authCodeDoc.status}`);
    } catch (authError) {
      // Clean up pre-created trainee document if code generation fails
      console.error(`[AUTH_CODE_CREATION_ERROR] Failed to create AuthorizationCode, cleaning up trainee - ${authError.message}`);
      await Trainee.findByIdAndDelete(trainee._id);
      throw authError;
    }

    console.log(`[TRAINEE_READY] Trainee and code ready - traineeId=${trainee._id}, code=${code}`);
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

    if (!traineeOwnedByTrainer(trainee, req.user._id)) {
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
    console.log(`[MONGODB] Query: Fetching trainees for trainer ID: ${req.user._id} where isActive is true`);
    const trainees = await Trainee.find({ trainer: req.user._id, isActive: { $ne: false } }).sort({ createdAt: -1 });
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
    if (!traineeOwnedByTrainer(trainee, req.user._id)) {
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
    console.log(`[WORKOUT SAVE] Received update for traineeId=${traineeId}`);

    if (!traineeId) {
        return res.status(400).json({ message: 'Trainee ID is required' });
    }

    const normalizedWorkoutPlan = Array.isArray(workoutPlan) ? workoutPlan : [];

    const assignment = await CoachAssignment.findOneAndUpdate(
      { coach: req.user._id, trainee: traineeId },
      { coach: req.user._id, trainee: traineeId, workoutPlan: normalizedWorkoutPlan, updatedAt: new Date() },
      { upsert: true, new: true, setDefaultsOnInsert: true }
    );
    console.log(`[MONGODB UPDATE] Workout assignment saved for traineeId=${traineeId} assignmentId=${assignment._id}`);

    const deleteResult = await WorkoutPlan.deleteMany({ trainee: traineeId });
    console.log(`[MONGODB UPDATE] Deleted ${deleteResult.deletedCount} existing workout plans for traineeId=${traineeId}`);

    if (normalizedWorkoutPlan.length > 0) {
      const plans = normalizedWorkoutPlan.map(plan => ({
        ...plan,
        trainee: traineeId,
        trainer: req.user._id
      }));
      const insertedPlans = await WorkoutPlan.insertMany(plans);
      console.log(`[MONGODB INSERT] Successfully inserted ${insertedPlans.length} workout plans for traineeId=${traineeId}`);
    }

    res.json({ message: 'Workout plan updated successfully', assignment });
  } catch (error) {
    console.error(`[WORKOUT SAVE ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Get all workout plans for a trainee
// @route   GET /api/trainer/trainee-workout/:traineeId
exports.getTraineeWorkout = async (req, res) => {
  try {
    const { traineeId } = req.params;
    console.log(`[WORKOUT LOAD] Requesting workout plans for traineeId=${traineeId}`);

    const assignment = await CoachAssignment.findOne({ coach: req.user._id, trainee: traineeId }).lean();
    if (assignment && Array.isArray(assignment.workoutPlan) && assignment.workoutPlan.length > 0) {
      console.log(`[WORKOUT LOAD] Loaded workout assignment from CoachAssignment for traineeId=${traineeId}`);
      return res.json(assignment.workoutPlan);
    }

    const plans = await WorkoutPlan.find({ trainee: traineeId }).lean();
    console.log(`[WORKOUT LOAD] Found and returning ${plans.length} plans for traineeId=${traineeId}`);

    res.json(plans);
  } catch (error) {
    console.error(`[WORKOUT LOAD ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update/Create diet plan for trainee
// @route   POST /api/trainer/diet
exports.updateDiet = async (req, res) => {
  try {
    const { traineeId, dietPlan } = req.body;
    const day = dietPlan.day || 'Monday';
    console.log(`[DIET SAVE] Persisting diet assignment for traineeId=${traineeId} day=${day}`);

    const trainee = await Trainee.findById(traineeId);
    if (!trainee) {
        return res.status(404).json({ message: 'Trainee not found' });
    }

    let mealPlan = dietPlan.mealPlan;
    if (!mealPlan || mealPlan.length === 0) {
        console.log(`[DIET SAVE] Auto-generating meal plan for traineeId=${traineeId}`);
        const generated = generateCustomMealPlan(
            dietPlan.targetCalories,
            dietPlan.macros?.protein || 0,
            dietPlan.macros?.carbs || 0,
            dietPlan.macros?.fat || 0,
            trainee.dietType || 'Non Vegetarian',
            trainee.budgetType || 'Medium Budget'
        );

        mealPlan = Object.keys(generated).map(type => ({
            type,
            ...generated[type]
        }));
    }

    const normalizedGoal = normalizeGoal(trainee.fitnessGoal || dietPlan.fitnessGoal || 'FAT_LOSS');
    const supplements = Array.isArray(dietPlan.supplements) ? dietPlan.supplements : [];

    const assignment = await CoachAssignment.findOneAndUpdate(
      { coach: req.user._id, trainee: traineeId },
      {
        coach: req.user._id,
        trainee: traineeId,
        goal: normalizedGoal,
        diet: {
          day,
          calories: dietPlan.targetCalories || 0,
          protein: dietPlan.macros?.protein || 0,
          carbs: dietPlan.macros?.carbs || 0,
          fats: dietPlan.macros?.fat || 0,
          coachNotes: dietPlan.notes || '',
          notes: dietPlan.notes || '',
          mealPlan,
          supplements,
          lastUpdated: new Date()
        },
        supplements,
        updatedAt: new Date()
      },
      { upsert: true, new: true, setDefaultsOnInsert: true }
    );

    const diet = await DietPlan.findOneAndUpdate(
      { trainee: traineeId, day: day },
      {
        ...dietPlan,
        day,
        mealPlan,
        supplements,
        notes: dietPlan.notes || '',
        trainer: req.user._id,
        trainee: traineeId
      },
      { upsert: true, new: true }
    );

    trainee.dailyCalories = dietPlan.targetCalories;
    trainee.dailyProtein = dietPlan.macros?.protein || 0;
    trainee.dailyCarbs = dietPlan.macros?.carbs || 0;
    trainee.dailyFats = dietPlan.macros?.fat || 0;
    if (trainee.fitnessGoal !== normalizedGoal) {
      trainee.fitnessGoal = normalizedGoal;
    }
    await trainee.save();

    console.log(`[MONGODB UPDATE] Diet assignment saved for traineeId=${traineeId} day=${day} assignmentId=${assignment._id} supplements=${supplements.length}`);

    res.json({ message: 'Diet plan updated successfully', diet, assignment });
  } catch (error) {
    console.error(`[DIET SAVE ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Get diet plan for trainee by day
// @route   GET /api/trainer/trainee-diet/:traineeId/:day
exports.getTraineeDietByDay = async (req, res) => {
  try {
    const { traineeId, day } = req.params;
    console.log(`[DIET LOAD] Fetching diet for traineeId=${traineeId} day=${day}`);

    let diet = await DietPlan.findOne({ trainee: traineeId, day }).lean();
    if (diet) {
        console.log(`[DIET LOAD] Found diet for traineeId=${traineeId} day=${day}`);
        return res.json(diet);
    }

    const assignment = await CoachAssignment.findOne({ coach: req.user._id, trainee: traineeId }).lean();
    if (assignment && assignment.diet) {
        const supplements = Array.isArray(assignment.diet.supplements)
            ? assignment.diet.supplements
            : Array.isArray(assignment.supplements)
                ? assignment.supplements
                : [];
        console.log(`[DIET LOAD] Loaded diet assignment from CoachAssignment for traineeId=${traineeId} day=${day}`);
        return res.json({
            day,
            bmr: 0,
            tdee: 0,
            targetCalories: assignment.diet.calories || 0,
            macros: { protein: assignment.diet.protein || 0, carbs: assignment.diet.carbs || 0, fat: assignment.diet.fats || 0 },
            mealPlan: assignment.diet.mealPlan || [],
            supplements,
            notes: assignment.diet.notes || assignment.diet.coachNotes || '',
            createdAt: assignment.diet.lastUpdated
        });
    }

    console.log(`[DIET LOAD] No diet found for traineeId=${traineeId} day=${day}`);
    res.json({ day, mealPlan: [], supplements: [], targetCalories: 0, macros: { protein: 0, carbs: 0, fat: 0 } });
  } catch (error) {
    console.error(`[DIET LOAD ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Reset trainee password
// @route   PUT /api/coach/trainee/reset-password  (also /api/trainer/trainee/reset-password)
exports.resetTraineePassword = async (req, res) => {
  try {
    const { traineeId, newPassword } = req.body;
    console.log(`[CONTROLLER] Password update request received traineeId=${traineeId}`);

    if (!traineeId) {
      return res.status(400).json({ success: false, message: 'traineeId is required' });
    }
    if (!newPassword || newPassword.length < 6) {
      console.log(`[CONTROLLER] Validation failed - password too short`);
      return res.status(400).json({ success: false, message: 'Password must be at least 6 characters long' });
    }

    console.log(`[MONGODB] Query: find trainee _id=${traineeId} trainer=${req.user._id}`);
    const trainee = await Trainee.findOne({ _id: traineeId, trainer: req.user._id });
    if (!trainee) {
      console.log(`[CONTROLLER] Trainee not found or not owned by coach`);
      return res.status(404).json({ success: false, message: 'Trainee not found' });
    }

    const hashedPassword = await bcrypt.hash(newPassword, 10);
    console.log(`[CONTROLLER] Password hashed with bcrypt`);

    const updated = await Trainee.findByIdAndUpdate(
      traineeId,
      { password: hashedPassword },
      { new: true }
    );
    if (!updated) {
      return res.status(500).json({ success: false, message: 'Failed to update password' });
    }

    console.log(`[MONGODB] MongoDB update success - password stored for traineeId=${traineeId}`);
    res.json({
      success: true,
      message: 'Password updated successfully'
    });
  } catch (error) {
    console.error(`[CONTROLLER] Exception in resetTraineePassword: ${error.message}`);
    res.status(500).json({ success: false, message: error.message });
  }
};

// @desc    Get or create assignment for a trainee (loads all assigned data)
// @route   GET /api/trainer/assignment/:traineeId
exports.getAssignment = async (req, res) => {
  try {
    const { traineeId } = req.params;
    console.log(`[WORKOUT LOAD] Fetching assignment for traineeId=${traineeId}`);

    const trainee = await Trainee.findById(traineeId);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    let assignment = await CoachAssignment.findOne({ coach: req.user._id, trainee: traineeId });

    const response = {
      trainee: {
        _id: trainee._id,
        name: trainee.name,
        fitnessGoal: trainee.fitnessGoal || 'FAT_LOSS',
        weight: trainee.weight,
        height: trainee.height,
        age: trainee.age,
        gender: trainee.gender,
        dietType: trainee.dietType,
        budgetType: trainee.budgetType
      }
    };

    if (assignment) {
      response.assignment = assignment;
      console.log(`[WORKOUT LOAD] Found existing assignment for traineeId=${traineeId}`);
    } else {
      response.assignment = null;
      console.log(`[WORKOUT LOAD] No assignment found for traineeId=${traineeId}`);
    }

    res.json(response);
  } catch (error) {
    console.error(`[WORKOUT LOAD ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update trainee goal
// @route   POST /api/trainer/assignment/goal
exports.updateGoal = async (req, res) => {
  try {
    const { traineeId, goal } = req.body;
    console.log(`[GOAL SAVE] Received for traineeId=${traineeId} goal=${goal}`);

    if (!traineeId || !goal) {
      return res.status(400).json({ message: 'traineeId and goal are required' });
    }

    const validGoals = ['BULKING', 'CUTTING', 'FAT_LOSS', 'BODY_RECOMPOSITION', 'ATHLETE_TRAINING'];
    const normalizedGoal = normalizeGoal(goal);
    if (!validGoals.includes(normalizedGoal)) {
      return res.status(400).json({ message: 'Invalid goal. Must be Bulking, Cutting, Fat Loss, or Body Recomposition' });
    }

    // Update trainee's fitnessGoal
    await Trainee.findByIdAndUpdate(traineeId, { fitnessGoal: normalizedGoal });

    const assignment = await CoachAssignment.findOneAndUpdate(
      { coach: req.user._id, trainee: traineeId },
      { coach: req.user._id, trainee: traineeId, goal: normalizedGoal, updatedAt: new Date() },
      { upsert: true, new: true }
    );

    console.log(`[MONGODB UPDATE] Goal saved for traineeId=${traineeId} goal=${normalizedGoal}`);
    console.log(`[GOAL SAVE] Success for traineeId=${traineeId}`);

    res.json({ message: 'Goal updated successfully', goal: normalizedGoal, assignment });
  } catch (error) {
    console.error(`[GOAL SAVE ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update workout assignment (persistent)
// @route   POST /api/trainer/assignment/workout
exports.updateAssignmentWorkout = async (req, res) => {
  try {
    const { traineeId, workoutPlan } = req.body;
    console.log(`[WORKOUT SAVE] Assignment update received for traineeId=${traineeId}`);

    if (!traineeId) {
      return res.status(400).json({ message: 'Trainee ID is required' });
    }

    const normalizedWorkoutPlan = Array.isArray(workoutPlan) ? workoutPlan : [];
    const assignment = await CoachAssignment.findOneAndUpdate(
      { coach: req.user._id, trainee: traineeId },
      { coach: req.user._id, trainee: traineeId, workoutPlan: normalizedWorkoutPlan, updatedAt: new Date() },
      { upsert: true, new: true, setDefaultsOnInsert: true }
    );

    await WorkoutPlan.deleteMany({ trainee: traineeId });
    if (normalizedWorkoutPlan.length > 0) {
      await WorkoutPlan.insertMany(normalizedWorkoutPlan.map(plan => ({ ...plan, trainee: traineeId, trainer: req.user._id })));
    }

    console.log(`[MONGODB UPDATE] Workout assignment persisted for traineeId=${traineeId}`);

    res.json({ message: 'Workout plan updated successfully', assignment });
  } catch (error) {
    console.error(`[WORKOUT SAVE ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update diet assignment (persistent)
// @route   POST /api/trainer/assignment/diet
exports.updateAssignmentDiet = async (req, res) => {
  try {
    const { traineeId, diet } = req.body;
    console.log(`[DIET SAVE] Assignment update received for traineeId=${traineeId}`);

    if (!traineeId || !diet) {
      return res.status(400).json({ message: 'traineeId and diet are required' });
    }

    const day = diet.day || 'Monday';
    const supplements = Array.isArray(diet.supplements) ? diet.supplements : [];
    const traineeForAssignment = await Trainee.findById(traineeId);
    let mealPlan = diet.mealPlan;
    if (!mealPlan || mealPlan.length === 0) {
      console.log(`[DIET SAVE] Auto-generating meal plan for assignment traineeId=${traineeId}`);
      const generated = generateCustomMealPlan(
        diet.calories || diet.targetCalories || 0,
        diet.protein || diet.macros?.protein || 0,
        diet.carbs || diet.macros?.carbs || 0,
        diet.fats || diet.macros?.fat || 0,
        traineeForAssignment?.dietType || 'Non Vegetarian',
        traineeForAssignment?.budgetType || 'Medium Budget'
      );
      mealPlan = Object.keys(generated).map(type => ({ type, ...generated[type] }));
    }

    const assignment = await CoachAssignment.findOneAndUpdate(
      { coach: req.user._id, trainee: traineeId },
      {
        coach: req.user._id,
        trainee: traineeId,
        diet: {
          day,
          calories: diet.calories || diet.targetCalories || 0,
          protein: diet.protein || diet.macros?.protein || 0,
          carbs: diet.carbs || diet.macros?.carbs || 0,
          fats: diet.fats || diet.macros?.fat || 0,
          coachNotes: diet.coachNotes || diet.notes || '',
          notes: diet.notes || diet.coachNotes || '',
          mealPlan,
          supplements,
          lastUpdated: new Date()
        },
        supplements,
        updatedAt: new Date()
      },
      { upsert: true, new: true, setDefaultsOnInsert: true }
    );
    await DietPlan.findOneAndUpdate(
      { trainee: traineeId, day },
      {
        trainee: traineeId,
        trainer: req.user._id,
        day,
        targetCalories: diet.calories || diet.targetCalories || 0,
        macros: {
          protein: diet.protein || diet.macros?.protein || 0,
          carbs: diet.carbs || diet.macros?.carbs || 0,
          fat: diet.fats || diet.macros?.fat || 0
        },
        mealPlan: diet.mealPlan || [],
        notes: diet.notes || diet.coachNotes || '',
        supplements
      },
      { upsert: true, new: true }
    );
    await Trainee.findByIdAndUpdate(traineeId, {
      dailyCalories: diet.calories || diet.targetCalories || 0,
      dailyProtein: diet.protein || diet.macros?.protein || 0,
      dailyCarbs: diet.carbs || diet.macros?.carbs || 0,
      dailyFats: diet.fats || diet.macros?.fat || 0
    });

    console.log(`[MONGODB UPDATE] Diet assignment persisted for traineeId=${traineeId}`);

    res.json({ message: 'Diet updated successfully', assignment });
  } catch (error) {
    console.error(`[DIET SAVE ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Update supplements assignment (persistent)
// @route   POST /api/trainer/assignment/supplements
exports.updateAssignmentSupplements = async (req, res) => {
  try {
    const { traineeId, supplements } = req.body;
    console.log(`[SUPPLEMENT SAVE] Received for traineeId=${traineeId}`);

    if (!traineeId) {
      return res.status(400).json({ message: 'traineeId is required' });
    }

    const normalizedSupplements = Array.isArray(supplements) ? supplements : [];
    const assignment = await CoachAssignment.findOneAndUpdate(
      { coach: req.user._id, trainee: traineeId },
      {
        coach: req.user._id,
        trainee: traineeId,
        supplements: normalizedSupplements,
        diet: {
          ...(await CoachAssignment.findOne({ coach: req.user._id, trainee: traineeId }).lean())?.diet || {},
          supplements: normalizedSupplements,
          lastUpdated: new Date()
        },
        updatedAt: new Date()
      },
      { upsert: true, new: true }
    );

    console.log(`[MONGODB UPDATE] Supplements saved for traineeId=${traineeId} count=${normalizedSupplements.length}`);

    res.json({ message: 'Supplements updated successfully', assignment });
  } catch (error) {
    console.error(`[SUPPLEMENT SAVE ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Soft-delete trainee (isActive = false)
// @route   DELETE /api/coach/trainee/:traineeId  (also /api/trainer/trainee/:traineeId)
exports.deleteTrainee = async (req, res) => {
  try {
    const { traineeId } = req.params;
    console.log(`[CONTROLLER] Delete trainee request received traineeId=${traineeId}`);

    if (!traineeId) {
      return res.status(400).json({ success: false, message: 'traineeId is required' });
    }

    console.log(`[MONGODB] Query: find trainee _id=${traineeId} trainer=${req.user._id}`);
    const trainee = await Trainee.findOne({ _id: traineeId, trainer: req.user._id });
    if (!trainee) {
      console.log(`[CONTROLLER] Trainee not found or not owned by coach`);
      return res.status(404).json({ success: false, message: 'Trainee not found' });
    }

    trainee.isActive = false;
    trainee.status = 'Pending';
    await trainee.save();
    console.log(`[MONGODB] Delete success - traineeId=${traineeId} isActive=false`);

    res.json({
      success: true,
      message: 'Trainee removed successfully'
    });
  } catch (error) {
    console.error(`[CONTROLLER] Exception in deleteTrainee: ${error.message}`);
    res.status(500).json({ success: false, message: error.message });
  }
};
