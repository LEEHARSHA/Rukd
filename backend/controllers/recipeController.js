const Recipe = require('../models/Recipe');
const Trainee = require('../models/Trainee');
const CoachAssignment = require('../models/CoachAssignment');
const DietPlan = require('../models/DietPlan');

const FAT_LOSS_FUEL_RECIPES = [
  { name: 'Egg White & Spinach Scramble', type: 'Breakfast', calories: 320, protein: 35, carbs: 12, fats: 14, ingredients: ['6 Egg Whites', '2 cups Spinach', '1 tbsp Olive Oil', 'Salt & Pepper'], steps: ['Heat oil in pan', 'Saute spinach until wilted', 'Add egg whites, scramble', 'Season and serve'], prepTime: '8 mins', goal: 'FAT_LOSS', dietType: 'Eggitarian' },
  { name: 'Protein Pancakes', type: 'Breakfast', calories: 380, protein: 40, carbs: 35, fats: 8, ingredients: ['1 scoop Whey Protein', '1/2 cup Oats', '1 Egg', '1/2 tsp Baking Powder'], steps: ['Blend all ingredients', 'Pour onto hot pan', 'Cook until golden', 'Serve with berries'], prepTime: '10 mins', goal: 'FAT_LOSS', dietType: 'Vegetarian' },
  { name: 'Greek Yogurt & Berry Bowl', type: 'Breakfast', calories: 290, protein: 30, carbs: 30, fats: 5, ingredients: ['200g Greek Yogurt', '50g Mixed Berries', '10g Honey', '15g Almonds'], steps: ['Spoon yogurt into bowl', 'Top with berries', 'Drizzle honey', 'Add crushed almonds'], prepTime: '3 mins', goal: 'ANY', dietType: 'Vegetarian' },
  { name: 'Overnight Protein Oats', type: 'Breakfast', calories: 410, protein: 35, carbs: 45, fats: 10, ingredients: ['50g Rolled Oats', '1 scoop Protein', '200ml Skim Milk', '1 tbsp Chia Seeds'], steps: ['Mix all ingredients', 'Refrigerate overnight', 'Stir and serve cold'], prepTime: '5 mins', goal: 'BULKING', dietType: 'Vegetarian' },
  { name: 'Mushroom & Cheese Omelette', type: 'Breakfast', calories: 350, protein: 30, carbs: 8, fats: 22, ingredients: ['3 Whole Eggs', '100g Mushrooms', '30g Low Fat Cheese', '1 tsp Butter'], steps: ['Saute mushrooms', 'Beat eggs and pour', 'Add cheese', 'Fold and serve'], prepTime: '10 mins', goal: 'BODY_RECOMPOSITION', dietType: 'Eggitarian' },
  { name: 'Chicken & Quinoa Power Bowl', type: 'Lunch', calories: 520, protein: 50, carbs: 45, fats: 15, ingredients: ['150g Chicken Breast', '100g Quinoa', '1 cup Broccoli', '1 tbsp Olive Oil'], steps: ['Season and grill chicken', 'Cook quinoa', 'Steam broccoli', 'Combine in bowl'], prepTime: '20 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Grilled Fish with Sweet Potato', type: 'Lunch', calories: 480, protein: 45, carbs: 40, fats: 14, ingredients: ['180g White Fish', '1 Medium Sweet Potato', 'Lemon', 'Herbs'], steps: ['Season fish with lemon', 'Grill fish 4 min each side', 'Bake sweet potato', 'Serve together'], prepTime: '25 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Paneer & Vegetable Stir Fry', type: 'Lunch', calories: 450, protein: 35, carbs: 25, fats: 22, ingredients: ['150g Paneer', 'Bell Peppers', 'Onions', '1 tbsp Oil'], steps: ['Cube paneer', 'Stir fry vegetables', 'Add paneer', 'Season with spices'], prepTime: '15 mins', goal: 'BODY_RECOMPOSITION', dietType: 'Vegetarian' },
  { name: 'Lean Beef & Rice Bowl', type: 'Lunch', calories: 550, protein: 48, carbs: 50, fats: 16, ingredients: ['150g Lean Beef', '100g Brown Rice', 'Mixed Vegetables', 'Soy Sauce'], steps: ['Cook rice', 'Stir fry beef', 'Add vegetables', 'Combine with sauce'], prepTime: '20 mins', goal: 'BULKING', dietType: 'Non Vegetarian' },
  { name: 'Tofu & Vegetable Curry', type: 'Lunch', calories: 420, protein: 30, carbs: 35, fats: 18, ingredients: ['150g Firm Tofu', 'Coconut Milk 50ml', 'Mixed Veg', 'Curry Spices'], steps: ['Press and cube tofu', 'Saute vegetables', 'Add coconut milk', 'Simmer with spices'], prepTime: '18 mins', goal: 'CUTTING', dietType: 'Vegan' },
  { name: 'Lemon Herb Grilled Chicken', type: 'Dinner', calories: 450, protein: 48, carbs: 10, fats: 18, ingredients: ['180g Chicken Breast', 'Lemon Juice', 'Rosemary', 'Asparagus'], steps: ['Marinate chicken in lemon', 'Grill until cooked', 'Grill asparagus', 'Serve hot'], prepTime: '20 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Baked Salmon with Greens', type: 'Dinner', calories: 520, protein: 45, carbs: 8, fats: 28, ingredients: ['180g Salmon Fillet', 'Mixed Greens', 'Olive Oil', 'Garlic'], steps: ['Season salmon', 'Bake at 200C for 15 min', 'Saute greens in garlic', 'Serve together'], prepTime: '22 mins', goal: 'CUTTING', dietType: 'Non Vegetarian' },
  { name: 'Stuffed Bell Peppers', type: 'Dinner', calories: 400, protein: 35, carbs: 30, fats: 14, ingredients: ['2 Bell Peppers', '150g Lean Turkey/Chicken', 'Brown Rice', 'Tomato Sauce'], steps: ['Cook meat with rice', 'Stuff peppers', 'Bake for 20 min', 'Top with sauce'], prepTime: '30 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Mushroom & Lentil Loaf', type: 'Dinner', calories: 380, protein: 28, carbs: 40, fats: 10, ingredients: ['200g Mushrooms', '100g Lentils', 'Oats', 'Herbs'], steps: ['Cook lentils', 'Saute mushrooms', 'Mix with oats', 'Bake until firm'], prepTime: '35 mins', goal: 'BODY_RECOMPOSITION', dietType: 'Vegan' },
  { name: 'Grilled Fish Tacos', type: 'Dinner', calories: 460, protein: 40, carbs: 35, fats: 16, ingredients: ['150g White Fish', 'Corn Tortillas', 'Cabbage Slaw', 'Lime'], steps: ['Season fish', 'Grill and flake', 'Warm tortillas', 'Assemble with slaw'], prepTime: '18 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Cottage Cheese Protein Bowl', type: 'Snack', calories: 200, protein: 28, carbs: 10, fats: 5, ingredients: ['200g Low Fat Cottage Cheese', 'Cucumber', 'Black Pepper', 'Chia Seeds'], steps: ['Dice cucumber', 'Mix with cottage cheese', 'Season with pepper', 'Top with chia'], prepTime: '3 mins', goal: 'ANY', dietType: 'Vegetarian' },
  { name: 'Apple with Almond Butter', type: 'Snack', calories: 220, protein: 7, carbs: 28, fats: 12, ingredients: ['1 Apple', '1 tbsp Almond Butter', 'Cinnamon'], steps: ['Slice apple', 'Spread almond butter', 'Sprinkle cinnamon'], prepTime: '2 mins', goal: 'ANY', dietType: 'Vegan' },
  { name: 'Protein Smoothie', type: 'Snack', calories: 250, protein: 30, carbs: 25, fats: 5, ingredients: ['1 scoop Whey Protein', '200ml Almond Milk', '1/2 Banana', 'Ice'], steps: ['Blend all ingredients', 'Pour and serve'], prepTime: '3 mins', goal: 'ANY', dietType: 'Vegetarian' },
  { name: 'Edamame & Sea Salt', type: 'Snack', calories: 180, protein: 17, carbs: 14, fats: 8, ingredients: ['200g Edamame', 'Sea Salt', 'Lemon Juice'], steps: ['Boil edamame', 'Drain and season', 'Squeeze lemon'], prepTime: '5 mins', goal: 'FAT_LOSS', dietType: 'Vegan' },
  { name: 'Turkey & Cheese Roll Ups', type: 'Snack', calories: 190, protein: 22, carbs: 4, fats: 10, ingredients: ['100g Turkey Slices', '30g Cheese', 'Mustard'], steps: ['Lay turkey flat', 'Add cheese strip', 'Roll up tightly'], prepTime: '2 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Chia Pudding', type: 'Snack', calories: 230, protein: 15, carbs: 20, fats: 12, ingredients: ['2 tbsp Chia Seeds', '200ml Coconut Milk', 'Vanilla Extract', 'Stevia'], steps: ['Mix all ingredients', 'Refrigerate 4 hours', 'Stir and serve'], prepTime: '5 mins', goal: 'ANY', dietType: 'Vegan' },
  { name: 'Grilled Chicken Wrap', type: 'Lunch', calories: 490, protein: 45, carbs: 35, fats: 16, ingredients: ['150g Chicken Breast', 'Whole Wheat Wrap', 'Lettuce', 'Tomato'], steps: ['Grill chicken', 'Warm wrap', 'Assemble with veggies', 'Roll and serve'], prepTime: '15 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Salmon & Avocado Salad', type: 'Lunch', calories: 500, protein: 42, carbs: 12, fats: 30, ingredients: ['150g Smoked Salmon', '1/2 Avocado', 'Mixed Greens', 'Olive Oil'], steps: ['Arrange greens', 'Top with sliced salmon', 'Add avocado', 'Drizzle oil'], prepTime: '8 mins', goal: 'CUTTING', dietType: 'Non Vegetarian' },
  { name: 'Spinach & Feta Stuffed Chicken', type: 'Dinner', calories: 480, protein: 52, carbs: 8, fats: 22, ingredients: ['200g Chicken Breast', '30g Feta Cheese', 'Spinach', 'Garlic'], steps: ['Butterfly chicken', 'Stuff with spinach/feta', 'Sear both sides', 'Bake 15 min'], prepTime: '25 mins', goal: 'FAT_LOSS', dietType: 'Non Vegetarian' },
  { name: 'Egg Salad Lettuce Wraps', type: 'Lunch', calories: 350, protein: 28, carbs: 8, fats: 22, ingredients: ['4 Boiled Eggs', 'Lettuce Leaves', 'Greek Yogurt', 'Mustard'], steps: ['Chop boiled eggs', 'Mix with yogurt', 'Season with mustard', 'Wrap in lettuce'], prepTime: '10 mins', goal: 'FAT_LOSS', dietType: 'Eggitarian' }
];

const seedRecipes = async () => {
  const count = await Recipe.countDocuments();
  if (count > 10) return;
  await Recipe.deleteMany({});
  await Recipe.insertMany(FAT_LOSS_FUEL_RECIPES);
  console.log('[RECIPE] Seeded fat loss fuel system recipes');
};

const getDayOffset = () => {
  const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  return days.indexOf(new Date().toLocaleDateString('en-US', { weekday: 'long' }));
};

exports.getDailyRecipes = async (req, res) => {
  try {
    await seedRecipes();

    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    let targetCalories = trainee.dailyCalories || 2000;
    let goal = trainee.fitnessGoal || 'FAT_LOSS';
    let dietType = trainee.dietType || 'Non Vegetarian';

    if (trainee.trainingMode === 'PERSONAL_TRAINING') {
      const coachDiet = await CoachAssignment.findOne({ trainee: trainee._id });
      if (coachDiet) {
        if (coachDiet.diet?.calories) targetCalories = coachDiet.diet.calories;
        if (coachDiet.goal) goal = coachDiet.goal;
      }
    }

    console.log(`[RECIPE GENERATION] For trainee=${trainee._id} goal=${goal} calories=${targetCalories}`);

    const types = ['Breakfast', 'Lunch', 'Dinner', 'Snack'];
    const dayOffset = getDayOffset();

    const result = [];
    for (const type of types) {
      const candidates = await Recipe.find({
        type,
        $or: [{ goal }, { goal: 'ANY' }]
      });

      const dayIndex = dayOffset + types.indexOf(type);
      const selected = candidates.length > 0
        ? candidates[dayIndex % candidates.length]
        : await Recipe.findOne({ type });

      if (selected) {
        const ratios = { Breakfast: 0.25, Lunch: 0.30, Dinner: 0.35, Snack: 0.10 };
        const typeRatio = ratios[type] || 0.25;
        const scaleFactor = targetCalories * typeRatio / selected.calories;

        result.push({
          ...selected.toObject(),
          calories: Math.round(selected.calories * scaleFactor),
          protein: Math.round(selected.protein * scaleFactor),
          carbs: Math.round(selected.carbs * scaleFactor),
          fats: Math.round(selected.fats * scaleFactor),
          scaledPortion: Math.round(scaleFactor * 100)
        });
      }
    }

    console.log(`[RECIPE GENERATION] Generated ${result.length} recipes for trainee=${trainee._id}`);
    res.json(result);
  } catch (error) {
    console.error(`[RECIPE GENERATION ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};
