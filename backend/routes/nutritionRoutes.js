const express = require('express');
const {
  getNutritionDashboard,
  updateMealStatus,
  triggerWeeklyAdjustment
} = require('../controllers/nutritionController');
const { protect, authorize } = require('../middleware/auth');

const router = express.Router();

router.use(protect);
router.use(authorize('trainee'));

router.get('/dashboard', getNutritionDashboard);
router.put('/meal-status', updateMealStatus);
router.post('/weekly-adjust', triggerWeeklyAdjustment);

module.exports = router;
