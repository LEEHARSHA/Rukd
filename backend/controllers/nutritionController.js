const Trainee = require('../models/Trainee');
const DynamicNutrition = require('../models/DynamicNutrition');
const ProgressLog = require('../models/ProgressLog');
const CalorieLog = require('../models/CalorieLog');

const todayDateString = () => new Date().toISOString().split('T')[0];

const sumTodayIntake = async (traineeId) => {
  const logs = await CalorieLog.find({ trainee: traineeId, date: todayDateString() });
  return logs.reduce(
    (acc, log) => ({
      consumedCalories: acc.consumedCalories + (log.calories || 0),
      consumedProtein: acc.consumedProtein + (log.protein || 0),
      consumedCarbs: acc.consumedCarbs + (log.carbs || 0),
      consumedFats: acc.consumedFats + (log.fats || 0)
    }),
    { consumedCalories: 0, consumedProtein: 0, consumedCarbs: 0, consumedFats: 0 }
  );
};

const syncMealCalorieLog = async (traineeId, mealName, meal, status) => {
  const date = todayDateString();
  const filter = { trainee: traineeId, date, mealName };

  if (status === 'Completed' && meal) {
    await CalorieLog.findOneAndUpdate(
      filter,
      {
        trainee: traineeId,
        date,
        mealName,
        calories: meal.calories || 0,
        protein: meal.protein || 0,
        carbs: meal.carbs || 0,
        fats: meal.fats || 0
      },
      { upsert: true, new: true }
    );
  } else {
    await CalorieLog.deleteMany(filter);
  }
};

// 1. Core Target Calculations
const calculateCoreTargets = (trainee) => {
  const { age, gender, height, weight, activityLevel, fitnessGoal } = trainee;

  // Mifflin-St Jeor Equation
  let bmr;
  if (gender === 'Female') {
    bmr = 10 * weight + 6.25 * height - 5 * age - 161;
  } else {
    // Male & Other defaults
    bmr = 10 * weight + 6.25 * height - 5 * age + 5;
  }

  // Activity Multipliers
  const multipliers = {
    'Sedentary': 1.2,
    'Lightly Active': 1.375,
    'Moderately Active': 1.55,
    'Very Active': 1.725,
    'Athlete': 1.9
  };
  const multiplier = multipliers[activityLevel] || 1.2;
  const maintenance = bmr * multiplier;

  // Goal Calories
  let dailyCalories = maintenance;
  if (fitnessGoal === 'BULKING') {
    dailyCalories += 400; // 300 to 500
  } else if (fitnessGoal === 'FAT_LOSS') {
    dailyCalories -= 500; // 400 to 600
  } else if (fitnessGoal === 'CUTTING') {
    dailyCalories -= 600; // 500 to 700
  } else if (fitnessGoal === 'BODY_RECOMPOSITION') {
    dailyCalories -= 150; // 100 to 200
  } else if (fitnessGoal === 'ATHLETE_TRAINING') {
    dailyCalories += 200; // performance maintenance / slight surplus
  }

  // Calorie floor
  dailyCalories = Math.max(Math.round(dailyCalories), 1200);

  // Macro calculations
  const proteinTarget = Math.round(weight * 2.0); // 2.0g per kg
  const fatTarget = Math.round(weight * 0.8); // 0.8g per kg
  const remainingCalories = dailyCalories - (proteinTarget * 4 + fatTarget * 9);
  const carbTarget = Math.max(Math.round(remainingCalories / 4), 50); // Floor of 50g carbs

  // Water intake: Weight * 40 ml / 1000 = Liters
  const waterTarget = parseFloat(((weight * 40) / 1000).toFixed(1));

  // Step Goals
  let stepGoal = 9000;
  if (fitnessGoal === 'BULKING') stepGoal = 7000;
  else if (fitnessGoal === 'BODY_RECOMPOSITION') stepGoal = 9000;
  else if (fitnessGoal === 'CUTTING') stepGoal = 11000;
  else if (fitnessGoal === 'FAT_LOSS') stepGoal = 13000;

  // Supplements
  let supplements = ['Whey Protein', 'Creatine Monohydrate', 'Omega 3', 'Multivitamin'];

  return {
    dailyCalories,
    proteinTarget,
    carbTarget,
    fatTarget,
    waterTarget,
    stepGoal,
    supplements
  };
};

// Food Database grouped by macro dominance & budget preferences
const FOOD_DATABASE = {
  'Low Budget': {
    protein: [
      { name: 'Whole Eggs', caloriesPer100g: 143, p: 13, c: 1.1, f: 10, unit: 'egg(s)', unitGrams: 50, isVeg: false, isEgg: true, isVegan: false },
      { name: 'Chicken Curry Cut', caloriesPer100g: 165, p: 31, c: 0, f: 3.6, unit: 'g', unitGrams: 1, isVeg: false, isEgg: false, isVegan: false },
      { name: 'Paneer (Cottage Cheese)', caloriesPer100g: 265, p: 18, c: 1.2, f: 20, unit: 'g', unitGrams: 1, isVeg: true, isEgg: false, isVegan: false },
      { name: 'Soy Chunks', caloriesPer100g: 345, p: 52, c: 33, f: 0.5, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Firm Tofu', caloriesPer100g: 144, p: 16, c: 3, f: 8, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true }
    ],
    carbs: [
      { name: 'White Rice (Cooked)', caloriesPer100g: 130, p: 2.7, c: 28, f: 0.3, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Yellow Dal (Cooked)', caloriesPer100g: 116, p: 7, c: 20, f: 0.4, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Banana', caloriesPer100g: 89, p: 1.1, c: 23, f: 0.3, unit: 'piece(s)', unitGrams: 100, isVeg: true, isEgg: true, isVegan: true }
    ],
    fats: [
      { name: 'Peanut Butter', caloriesPer100g: 588, p: 25, c: 20, f: 50, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Double Toned Milk', caloriesPer100g: 47, p: 3, f: 1.5, c: 4.8, unit: 'ml', unitGrams: 1, isVeg: true, isEgg: false, isVegan: false },
      { name: 'Low Fat Curd', caloriesPer100g: 60, p: 3.5, c: 4.7, f: 3, unit: 'g', unitGrams: 1, isVeg: true, isEgg: false, isVegan: false }
    ]
  },
  'Medium Budget': {
    protein: [
      { name: 'Chicken Breast (Boneless)', caloriesPer100g: 120, p: 26, c: 0, f: 1.5, unit: 'g', unitGrams: 1, isVeg: false, isEgg: false, isVegan: false },
      { name: 'Basa Fish Fillet', caloriesPer100g: 90, p: 19, c: 0, f: 1.5, unit: 'g', unitGrams: 1, isVeg: false, isEgg: false, isVegan: false },
      { name: 'Low Fat Paneer', caloriesPer100g: 180, p: 20, c: 2, f: 10, unit: 'g', unitGrams: 1, isVeg: true, isEgg: false, isVegan: false },
      { name: 'Firm Tofu', caloriesPer100g: 144, p: 16, c: 3, f: 8, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Soy Chunks', caloriesPer100g: 345, p: 52, c: 33, f: 0.5, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Whole Eggs', caloriesPer100g: 143, p: 13, c: 1.1, f: 10, unit: 'egg(s)', unitGrams: 50, isVeg: false, isEgg: true, isVegan: false }
    ],
    carbs: [
      { name: 'Rolled Oats', caloriesPer100g: 389, p: 16.9, c: 66, f: 6.9, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'White Rice (Cooked)', caloriesPer100g: 130, p: 2.7, c: 28, f: 0.3, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Mixed Seasonal Fruits', caloriesPer100g: 52, p: 0.8, c: 12, f: 0.2, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Kidney Beans (Rajma)', caloriesPer100g: 127, p: 8.7, c: 22.8, f: 0.5, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true }
    ],
    fats: [
      { name: 'Greek Yogurt (Plain)', caloriesPer100g: 59, p: 10, c: 3.6, f: 0.4, unit: 'g', unitGrams: 1, isVeg: true, isEgg: false, isVegan: false },
      { name: 'Peanut Butter', caloriesPer100g: 588, p: 25, c: 20, f: 50, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Walnuts', caloriesPer100g: 654, p: 15, c: 14, f: 65, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true }
    ]
  },
  'Premium': {
    protein: [
      { name: 'Salmon Fillet', caloriesPer100g: 208, p: 20, c: 0, f: 13, unit: 'g', unitGrams: 1, isVeg: false, isEgg: false, isVegan: false },
      { name: 'Lean Ground Beef', caloriesPer100g: 250, p: 26, c: 0, f: 15, unit: 'g', unitGrams: 1, isVeg: false, isEgg: false, isVegan: false },
      { name: 'Chicken Breast (Boneless)', caloriesPer100g: 120, p: 26, c: 0, f: 1.5, unit: 'g', unitGrams: 1, isVeg: false, isEgg: false, isVegan: false },
      { name: 'Isolate Whey Protein', caloriesPer100g: 400, p: 83.3, c: 3.3, f: 3.3, unit: 'scoop(s)', unitGrams: 30, isVeg: true, isEgg: true, isVegan: false },
      { name: 'Firm Tofu', caloriesPer100g: 144, p: 16, c: 3, f: 8, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true }
    ],
    carbs: [
      { name: 'Blueberries & Kiwi', caloriesPer100g: 57, p: 0.7, c: 14, f: 0.3, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Rolled Oats', caloriesPer100g: 389, p: 16.9, c: 66, f: 6.9, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Baked Sweet Potato', caloriesPer100g: 90, p: 2, c: 21, f: 0.1, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true }
    ],
    fats: [
      { name: 'Avocado', caloriesPer100g: 160, p: 2, c: 8.5, f: 15, unit: 'piece(s)', unitGrams: 150, isVeg: true, isEgg: true, isVegan: true },
      { name: 'Greek Yogurt (Plain)', caloriesPer100g: 59, p: 10, c: 3.6, f: 0.4, unit: 'g', unitGrams: 1, isVeg: true, isEgg: false, isVegan: false },
      { name: 'Almonds', caloriesPer100g: 579, p: 21, c: 22, f: 49, unit: 'g', unitGrams: 1, isVeg: true, isEgg: true, isVegan: true }
    ]
  }
};

// Filter food item based on dietary preference
const isFoodAllowed = (food, dietType) => {
  if (dietType === 'Vegetarian') {
    return food.isVeg;
  }
  if (dietType === 'Eggitarian') {
    return food.isVeg || food.isEgg;
  }
  if (dietType === 'Vegan') {
    return food.isVegan;
  }
  return true; // Non Vegetarian allows everything
};

// 2. Intelligent portion size meal plan generator
const generateCustomMealPlan = (calories, protein, carbs, fat, dietType, budgetType, dayName = 'Monday') => {
  // Grab food database by budget (fallback to Medium or Low if empty)
  const budgetFoods = FOOD_DATABASE[budgetType] || FOOD_DATABASE['Medium Budget'];
  
  // Filter foods by diet rules
  const filterByDiet = (list) => list.filter(food => isFoodAllowed(food, dietType));

  let proteinSources = filterByDiet(budgetFoods.protein);
  let carbSources = filterByDiet(budgetFoods.carbs);
  let fatSources = filterByDiet(budgetFoods.fats);

  // Fallback to Low Budget items if list is empty (e.g. Vegans in Premium might need tofu/soy from Low Budget)
  if (proteinSources.length === 0) {
    proteinSources = filterByDiet(FOOD_DATABASE['Low Budget'].protein);
  }
  if (carbSources.length === 0) {
    carbSources = filterByDiet(FOOD_DATABASE['Low Budget'].carbs);
  }
  if (fatSources.length === 0) {
    fatSources = filterByDiet(FOOD_DATABASE['Low Budget'].fats);
  }

  // Ensure lists are not empty
  if (proteinSources.length === 0) proteinSources = [ { name: 'Firm Tofu', caloriesPer100g: 144, p: 16, c: 3, f: 8, unit: 'g', unitGrams: 1 } ];
  if (carbSources.length === 0) carbSources = [ { name: 'Rolled Oats', caloriesPer100g: 389, p: 16.9, c: 66, f: 6.9, unit: 'g', unitGrams: 1 } ];
  if (fatSources.length === 0) fatSources = [ { name: 'Peanut Butter', caloriesPer100g: 588, p: 25, c: 20, f: 50, unit: 'g', unitGrams: 1 } ];

  const getFoodItem = (list, index) => list[index % list.length];

  // Allocation of macros across the 7 meals
  const mealRatios = {
    Breakfast: { cal: 0.20, p: 0.22, c: 0.20, f: 0.18 },
    MorningSnack: { cal: 0.08, p: 0.08, c: 0.08, f: 0.08 },
    Lunch: { cal: 0.24, p: 0.25, c: 0.25, f: 0.22 },
    PreWorkout: { cal: 0.12, p: 0.10, c: 0.15, f: 0.10 },
    PostWorkout: { cal: 0.18, p: 0.20, c: 0.18, f: 0.16 },
    Dinner: { cal: 0.14, p: 0.12, c: 0.12, f: 0.16 },
    BeforeBed: { cal: 0.04, p: 0.03, c: 0.02, f: 0.10 }
  };

  const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  const dayOffset = days.indexOf(dayName) === -1 ? 0 : days.indexOf(dayName);

  const plan = {};
  const mealNames = Object.keys(mealRatios);

  mealNames.forEach((mealName, idx) => {
    const ratio = mealRatios[mealName];
    const targetCal = calories * ratio.cal;
    const targetP = protein * ratio.p;
    const targetC = carbs * ratio.c;
    const targetF = fat * ratio.f;

    // Use dayOffset to rotate food selection
    const pFood = getFoodItem(proteinSources, idx + dayOffset);
    const cFood = getFoodItem(carbSources, idx + 1 + dayOffset);

    // Solve portion sizes:
    // portionP * pFood.p/100 + portionC * cFood.p/100 = targetP
    // portionP * pFood.c/100 + portionC * cFood.c/100 = targetC
    // Let's do a robust estimation: portionP gets 70% of targetP, portionC gets 30%
    let qtyP = (targetP * 0.75) / (pFood.p / 100);
    let qtyC = (targetC * 0.85) / (cFood.c / 100);

    // Bounds checks
    qtyP = Math.max(30, Math.min(qtyP, 300));
    qtyC = Math.max(30, Math.min(qtyC, 300));

    // Calculate actual macros generated
    let actualP = (qtyP * pFood.p / 100) + (qtyC * cFood.p / 100);
    let actualC = (qtyP * pFood.c / 100) + (qtyC * cFood.c / 100);
    let actualF = (qtyP * pFood.f / 100) + (qtyC * cFood.f / 100);
    let actualCal = (qtyP * pFood.caloriesPer100g / 100) + (qtyC * cFood.caloriesPer100g / 100);

    // Format description & quantity
    let foodNameText = `${pFood.name} with ${cFood.name}`;
    let qtyText = '';

    if (pFood.unit === 'egg(s)') {
      const eggsCount = Math.round(qtyP / pFood.unitGrams);
      qtyText = `${eggsCount > 0 ? eggsCount : 2} eggs + ${Math.round(qtyC)}g ${cFood.name}`;
    } else if (pFood.unit === 'scoop(s)') {
      const scoopsCount = parseFloat((qtyP / pFood.unitGrams).toFixed(1));
      qtyText = `${scoopsCount > 0 ? scoopsCount : 1} scoop(s) + ${Math.round(qtyC)}g ${cFood.name}`;
    } else {
      qtyText = `${Math.round(qtyP)}g ${pFood.name} + ${Math.round(qtyC)}g ${cFood.name}`;
    }

    plan[mealName] = {
      foodName: foodNameText,
      quantity: qtyText,
      calories: Math.round(actualCal),
      protein: Math.round(actualP),
      carbs: Math.round(actualC),
      fats: Math.round(actualF),
      status: 'Pending'
    };
  });

  return plan;
};

const normalizeBudgetType = (budgetType) => {
  if (!budgetType) return 'Medium Budget';
  if (budgetType === 'Medium' || budgetType === 'Medium Budget') return 'Medium Budget';
  if (budgetType === 'Low' || budgetType === 'Low Budget') return 'Low Budget';
  if (budgetType === 'Premium' || budgetType === 'Premium Budget') return 'Premium';
  return budgetType;
};

const syncTraineeTargets = async (trainee, targets) => {
  trainee.dailyCalories = targets.dailyCalories;
  trainee.dailyProtein = targets.proteinTarget;
  trainee.dailyCarbs = targets.carbTarget;
  trainee.dailyFats = targets.fatTarget;
  trainee.dailyWater = Math.round(trainee.weight * 40);
  trainee.dailySteps = targets.stepGoal;
  await trainee.save();
};

const profileSnapshotChanged = (plan, trainee) => {
  if (!plan) return true;
  const budget = normalizeBudgetType(trainee.budgetType);
  return (
    plan.age !== trainee.age ||
    plan.gender !== trainee.gender ||
    plan.height !== trainee.height ||
    plan.weight !== trainee.weight ||
    plan.activityLevel !== trainee.activityLevel ||
    plan.fitnessGoal !== trainee.fitnessGoal ||
    plan.dietType !== trainee.dietType ||
    plan.budgetType !== budget
  );
};

exports.upsertDynamicNutritionPlan = async (trainee, preserveMealStatuses = false) => {
  if (trainee.trainingMode !== 'SELF_GUIDED') return null;
  if (!trainee.isOnboarded || !trainee.dietType || !trainee.budgetType) return null;

  const budgetType = normalizeBudgetType(trainee.budgetType);
  const targets = calculateCoreTargets(trainee);
  const generatedMeals = generateCustomMealPlan(
    targets.dailyCalories,
    targets.proteinTarget,
    targets.carbTarget,
    targets.fatTarget,
    trainee.dietType,
    budgetType
  );

  let existing = await DynamicNutrition.findOne({ userId: trainee._id });
  if (preserveMealStatuses && existing?.mealPlan) {
    Object.keys(generatedMeals).forEach((mealKey) => {
      if (existing.mealPlan[mealKey]?.status) {
        generatedMeals[mealKey].status = existing.mealPlan[mealKey].status;
      }
    });
  }

  await syncTraineeTargets(trainee, targets);

  const planPayload = {
    userId: trainee._id,
    age: trainee.age,
    gender: trainee.gender,
    height: trainee.height,
    weight: trainee.weight,
    activityLevel: trainee.activityLevel,
    fitnessGoal: trainee.fitnessGoal,
    dietType: trainee.dietType,
    budgetType,
    dailyCalories: targets.dailyCalories,
    proteinTarget: targets.proteinTarget,
    carbTarget: targets.carbTarget,
    fatTarget: targets.fatTarget,
    waterTarget: targets.waterTarget,
    stepGoal: targets.stepGoal,
    mealPlan: generatedMeals,
    supplements: targets.supplements,
    lastUpdated: new Date()
  };

  existing = await DynamicNutrition.findOneAndUpdate(
    { userId: trainee._id },
    planPayload,
    { upsert: true, new: true, setDefaultsOnInsert: true }
  );

  return existing;
};

// 3. GET /api/trainee/nutrition/dashboard
exports.getNutritionDashboard = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) {
      return res.status(404).json({ message: 'Trainee profile not found' });
    }

    // A. Check if trainer-guided (PERSONAL_TRAINING)
    if (trainee.trainingMode === 'PERSONAL_TRAINING') {
      return res.json({
        trainingMode: 'PERSONAL_TRAINING',
        message: 'Your nutrition plan will be provided by your coach.'
      });
    }

    // B. Check if onboarded for dynamic self-guided nutrition
    if (!trainee.isOnboarded || !trainee.dietType || !trainee.budgetType) {
      return res.json({
        trainingMode: 'SELF_GUIDED',
        isOnboarded: false,
        message: 'Please complete your nutrition onboarding profile first.'
      });
    }

    // C. Get or generate Dynamic Nutrition Plan
    let activePlan = await DynamicNutrition.findOne({ userId: trainee._id });

    if (!activePlan || profileSnapshotChanged(activePlan, trainee)) {
      activePlan = await exports.upsertDynamicNutritionPlan(trainee, true);
    }

    // Trigger auto calorie weekly check on dashboard load
    let adjustmentLogged = false;
    if (activePlan) {
      const sevenDays = 7 * 24 * 60 * 60 * 1000;
      const timeSinceUpdate = Date.now() - new Date(activePlan.lastUpdated).getTime();
      if (timeSinceUpdate >= sevenDays) {
        const adjustedPlan = await runAdjustmentLogic(trainee, activePlan);
        if (adjustedPlan) {
          activePlan = adjustedPlan;
          adjustmentLogged = true;
        }
      }
    }

    // Calculate Daily Nutrition Score
    const meals = ['Breakfast', 'MorningSnack', 'Lunch', 'PreWorkout', 'PostWorkout', 'Dinner', 'BeforeBed'];
    let completedCount = 0;
    meals.forEach(m => {
      if (activePlan.mealPlan[m] && activePlan.mealPlan[m].status === 'Completed') {
        completedCount++;
      }
    });
    const nutritionScore = Math.round((completedCount / meals.length) * 100);
    const dailyIntake = await sumTodayIntake(trainee._id);

    return res.json({
      trainingMode: 'SELF_GUIDED',
      isOnboarded: true,
      plan: activePlan,
      nutritionScore,
      adjustmentLogged,
      dailyIntake
    });

  } catch (error) {
    console.error('Nutrition Dashboard Error:', error);
    res.status(500).json({ message: error.message });
  }
};

// 4. PUT /api/trainee/nutrition/meal-status
exports.updateMealStatus = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });
    if (trainee.trainingMode !== 'SELF_GUIDED') {
      return res.status(403).json({ message: 'Meal tracking is only available for self-guided users.' });
    }

    const { mealName, status } = req.body;
    const validMeals = ['Breakfast', 'MorningSnack', 'Lunch', 'PreWorkout', 'PostWorkout', 'Dinner', 'BeforeBed'];
    const validStatuses = ['Pending', 'Completed', 'Skipped'];

    if (!validMeals.includes(mealName) || !validStatuses.includes(status)) {
      return res.status(400).json({ message: 'Invalid meal name or status' });
    }

    const activePlan = await DynamicNutrition.findOne({ userId: req.user._id });
    if (!activePlan) {
      return res.status(404).json({ message: 'Active nutrition plan not found' });
    }

    const meal = activePlan.mealPlan[mealName];

    // Update individual meal status
    meal.status = status;
    activePlan.markModified('mealPlan');
    await activePlan.save();

    await syncMealCalorieLog(req.user._id, mealName, meal, status);

    // Recalculate Score
    let completedCount = 0;
    validMeals.forEach(m => {
      if (activePlan.mealPlan[m].status === 'Completed') completedCount++;
    });
    const score = Math.round((completedCount / validMeals.length) * 100);

    const dailyIntake = await sumTodayIntake(req.user._id);

    res.json({
      message: 'Meal status updated successfully',
      plan: activePlan.toObject ? activePlan.toObject() : activePlan,
      nutritionScore: score,
      dailyIntake
    });

  } catch (error) {
    console.error('Update Meal Status Error:', error);
    res.status(500).json({ message: error.message });
  }
};

// 5. POST /api/trainee/nutrition/weekly-adjust
exports.triggerWeeklyAdjustment = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });
    if (trainee.trainingMode !== 'SELF_GUIDED') {
      return res.status(403).json({ message: 'Weekly nutrition calibration is only for self-guided users.' });
    }

    let activePlan = await DynamicNutrition.findOne({ userId: trainee._id });
    if (!activePlan) return res.status(404).json({ message: 'Active plan not found' });

    const adjustedPlan = await runAdjustmentLogic(trainee, activePlan);
    if (!adjustedPlan) {
      return res.json({
        message: 'No calorie calibration needed or 7 days have not passed.',
        plan: activePlan,
        adjusted: false
      });
    }

    res.json({
      message: 'AI Calorie calibration successful!',
      plan: adjustedPlan,
      adjusted: true
    });

  } catch (error) {
    console.error('Weekly Calorie Calibration Error:', error);
    res.status(500).json({ message: error.message });
  }
};

// Helper: Weight Change Calorie Calibration Logic
const runAdjustmentLogic = async (trainee, activePlan) => {
  // Grab weight log from 7 days ago
  const sevenDaysAgo = new Date();
  sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7);

  // Find progress logs sorted by date to match the closest record to 7 days ago
  const pastLogs = await ProgressLog.find({
    trainee: trainee._id,
    date: { $lte: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000) } // At least 5 days ago to compare
  }).sort({ date: -1 });

  if (pastLogs.length === 0) return null; // No comparison logs

  const pastWeight = pastLogs[0].weight;
  const currentWeight = trainee.weight || activePlan.weight;
  const weightChange = currentWeight - pastWeight; // Net weight gain/loss

  let calorieAdjustment = 0;
  const fitnessGoal = trainee.fitnessGoal || activePlan.fitnessGoal;

  if (fitnessGoal === 'BULKING') {
    // If weight gain < 0.25 kg/week, increase calories by 150
    if (weightChange < 0.25) {
      calorieAdjustment = 150;
    }
  } else if (fitnessGoal === 'FAT_LOSS' || fitnessGoal === 'CUTTING') {
    // Weight Loss < 0.25 kg/week means weightChange > -0.25
    if (weightChange > -0.25) {
      calorieAdjustment = -150;
    }
  } else if (fitnessGoal === 'BODY_RECOMPOSITION') {
    // Recomposition: Adjust by 100 if progress stalls (less than 0.1kg shift either way)
    if (Math.abs(weightChange) < 0.1) {
      // Stalled progress: if bulking slightly, reduce, if losing slightly, increase or reduce depending on current weight vs target.
      // Default: reduce by 100 to push fat burning
      calorieAdjustment = -100;
    }
  }

  if (calorieAdjustment === 0) return null; // Targets match progress nicely

  // Calculate new targets
  const newCalories = Math.max(activePlan.dailyCalories + calorieAdjustment, 1200);
  const newProtein = Math.round(currentWeight * 2.0);
  const newFat = Math.round(currentWeight * 0.8);
  const remainingCals = newCalories - (newProtein * 4 + newFat * 9);
  const newCarbs = Math.max(Math.round(remainingCals / 4), 50);

  // Re-generate custom meals
  const updatedMeals = generateCustomMealPlan(
    newCalories,
    newProtein,
    newCarbs,
    newFat,
    activePlan.dietType,
    activePlan.budgetType
  );

  activePlan.dailyCalories = newCalories;
  activePlan.proteinTarget = newProtein;
  activePlan.carbTarget = newCarbs;
  activePlan.fatTarget = newFat;
  activePlan.mealPlan = updatedMeals;
  activePlan.lastUpdated = new Date();
  activePlan.markModified('mealPlan');

  await syncTraineeTargets(trainee, {
    dailyCalories: newCalories,
    proteinTarget: newProtein,
    carbTarget: newCarbs,
    fatTarget: newFat,
    stepGoal: activePlan.stepGoal
  });
  
  await activePlan.save();
  return activePlan;
};
