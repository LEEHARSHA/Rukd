const Recipe = require('../models/Recipe');
const Trainee = require('../models/Trainee');
const DietPlan = require('../models/DietPlan');

// Sample Recipes based on "The Fat Loss Fuel System" principles
const seedRecipes = async () => {
    const count = await Recipe.countDocuments();
    if (count > 10) return;

    const samples = [
        // BREAKFAST
        {
            name: 'Lean Protein Oats',
            type: 'Breakfast',
            calories: 400, protein: 35, carbs: 40, fats: 10,
            ingredients: ['50g Rolled Oats', '1 scoop Whey Protein', '10g Walnuts', '50g Blueberries'],
            steps: ['Cook oats in water', 'Stir in protein powder after cooking', 'Top with nuts and berries'],
            prepTime: '5 mins', goal: 'FAT_LOSS', dietType: 'Vegetarian'
        },
        {
            name: 'Avocado & Egg Toast',
            type: 'Breakfast',
            calories: 450, protein: 25, carbs: 30, fats: 25,
            ingredients: ['2 Whole Eggs', '1/2 Avocado', '1 slice Whole Wheat Bread'],
            steps: ['Toast bread', 'Mash avocado on top', 'Place poached eggs on avocado'],
            prepTime: '8 mins', goal: 'BODY_RECOMPOSITION', dietType: 'Eggitarian'
        },
        // LUNCH
        {
            name: 'Grilled Fuel Chicken',
            type: 'Lunch',
            calories: 500, protein: 50, carbs: 15, fats: 12,
            ingredients: ['200g Chicken Breast', '200g Steamed Broccoli', '1 tbsp Olive Oil'],
            steps: ['Season chicken', 'Grill until done', 'Serve with steamed broccoli'],
            prepTime: '15 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian'
        },
        {
            name: 'Tofu Power Bowl',
            type: 'Lunch',
            calories: 480, protein: 30, carbs: 50, fats: 18,
            ingredients: ['150g Extra Firm Tofu', '50g Brown Rice', 'Spinach', 'Peanut Sauce'],
            steps: ['Saute tofu cubes', 'Boil brown rice', 'Combine with spinach and sauce'],
            prepTime: '12 mins', goal: 'ANY', dietType: 'Vegan'
        },
        // DINNER
        {
            name: 'Lemon Pepper Salmon',
            type: 'Dinner',
            calories: 600, protein: 45, carbs: 10, fats: 35,
            ingredients: ['180g Salmon Fillet', 'Asparagus', 'Lemon', 'Black Pepper'],
            steps: ['Season salmon', 'Bake at 200C for 12 mins', 'Serve with lemon and asparagus'],
            prepTime: '20 mins', goal: 'CUTTING', dietType: 'Non Vegetarian'
        },
        {
            name: 'Paneer Tikka Salad',
            type: 'Dinner',
            calories: 550, protein: 35, carbs: 20, fats: 30,
            ingredients: ['150g Paneer', 'Bell Peppers', 'Onions', 'Greek Yogurt Dressing'],
            steps: ['Grill paneer and veg skewers', 'Serve over bed of greens', 'Drizzle with dressing'],
            prepTime: '18 mins', goal: 'BULKING', dietType: 'Vegetarian'
        },
        // SNACKS
        {
            name: 'Protein Yogurt Parfait',
            type: 'Snack',
            calories: 250, protein: 30, carbs: 20, fats: 5,
            ingredients: ['200g Greek Yogurt', '10g Honey', '1/2 scoop Protein Powder'],
            steps: ['Mix protein into yogurt', 'Top with honey'],
            prepTime: '2 mins', goal: 'ANY', dietType: 'Vegetarian'
        }
    ];

    await Recipe.deleteMany({}); // Refresh seeding for this update
    await Recipe.insertMany(samples);
    console.log('[RECIPE] Seeded comprehensive fat-loss recipes');
};

// @desc    Get daily recipes for trainee
// @route   GET /api/trainee/recipes
exports.getDailyRecipes = async (req, res) => {
    try {
        await seedRecipes();

        const trainee = await Trainee.findById(req.user._id);
        if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

        const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
        const dayIdx = new Date().getDay();
        const dayName = days[dayIdx];

        console.log(`[RECIPE GENERATION] For trainee=${trainee._id} goal=${trainee.fitnessGoal}`);

        let targetCalories = trainee.dailyCalories || 2000;

        // If Personal Training, try to get coach assigned calories for today
        if (trainee.trainingMode === 'PERSONAL_TRAINING') {
            const coachDiet = await DietPlan.findOne({ trainee: trainee._id, day: dayName });
            if (coachDiet && coachDiet.targetCalories) {
                targetCalories = coachDiet.targetCalories;
            }
        }

        const types = ['Breakfast', 'Lunch', 'Dinner', 'Snack'];
        const result = [];

        for (const type of types) {
            // Find recipes matching goal and diet type, or generic ones
            let match = await Recipe.findOne({
                type,
                $or: [
                    { goal: trainee.fitnessGoal },
                    { goal: 'ANY' }
                ],
                $or: [
                    { dietType: trainee.dietType },
                    { dietType: 'ANY' }
                ]
            }).skip(dayIdx % 2); // Simple rotation

            if (!match) {
                match = await Recipe.findOne({ type }); // Ultimate fallback
            }

            if (match) {
                // Scaling logic: Break: 25%, Lun: 30%, Din: 35%, Sna: 10%
                const ratios = { Breakfast: 0.25, Lunch: 0.30, Dinner: 0.35, Snack: 0.10 };
                const typeRatio = ratios[type] || 0.25;

                const scaleFactor = (targetCalories * typeRatio) / match.calories;

                result.push({
                    ...match.toObject(),
                    calories: Math.round(match.calories * scaleFactor),
                    protein: Math.round(match.protein * scaleFactor),
                    carbs: Math.round(match.carbs * scaleFactor),
                    fats: Math.round(match.fats * scaleFactor)
                });
            }
        }

        res.json(result);
    } catch (error) {
        console.error(`[RECIPE GENERATION ERROR] ${error.message}`);
        res.status(500).json({ message: error.message });
    }
};
