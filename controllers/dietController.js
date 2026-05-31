const DietPlan = require('../models/DietPlan');

// @desc    Calculate and Assign Diet Plan
// @route   POST /api/trainer/assign-diet/:traineeId
exports.assignDietPlan = async (req, res) => {
  try {
    const { traineeId } = req.params;
    const { weight, height, age, gender, activityLevel, goal, type } = req.body;

    // Smart Diet Engine Logic (BMR/TDEE)
    // Mifflin-St Jeor Equation
    let bmr = (10 * weight) + (6.25 * height) - (5 * age);
    bmr = gender === 'Male' ? bmr + 5 : bmr - 161;

    const activityMultipliers = {
      sedentary: 1.2,
      light: 1.375,
      moderate: 1.55,
      active: 1.725,
      extraActive: 1.9
    };

    const tdee = bmr * (activityMultipliers[activityLevel] || 1.2);

    let targetCalories = tdee;
    if (goal === 'Bulk') targetCalories += 300;
    if (goal === 'Cut') targetCalories -= 500;
    if (goal === 'Fat Loss') targetCalories -= 700;

    // Macros distribution
    const protein = weight * 2.2; // 2.2g per kg
    const fat = (targetCalories * 0.25) / 9; // 25% from fat
    const carbs = (targetCalories - (protein * 4) - (fat * 9)) / 4;

    const dietPlan = await DietPlan.findOneAndUpdate(
      { trainee: traineeId },
      {
        trainer: req.user._id,
        bmr: Math.round(bmr),
        tdee: Math.round(tdee),
        targetCalories: Math.round(targetCalories),
        macros: {
          protein: Math.round(protein),
          carbs: Math.round(carbs),
          fat: Math.round(fat)
        },
        meals: req.body.meals || [],
        supplements: req.body.supplements || []
      },
      { upsert: true, new: true }
    );

    res.json(dietPlan);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
