const express = require('express');
const {
    getDashboard,
    logProgress,
    uploadProgressPhoto,
    updateProfile,
    logCalories,
    logWater,
    logSteps,
    getAIRecommendation,
    updateSelfDiet,
    getDietByDay,
    logSleep,
    getSleepAnalytics
} = require('../controllers/traineeController');
const { protect, authorize } = require('../middleware/auth');
const upload = require('../middleware/upload');
const router = express.Router();

router.use(protect);
router.use(authorize('trainee'));

router.get('/dashboard', getDashboard);
router.post('/progress', logProgress);
router.post('/upload-photo', upload.single('photo'), uploadProgressPhoto);
router.put('/profile', updateProfile);
router.get('/settings', require('../controllers/settingsController').getTraineeSettings);
router.put('/settings', require('../controllers/settingsController').updateTraineeSettings);

// New features for Self-Guided
router.post('/log-calories', logCalories);
router.post('/log-water', logWater);
router.get('/water', require('../controllers/waterController').getWaterStatus);
router.post('/water/add', require('../controllers/waterController').addWater);
router.post('/water/remove', require('../controllers/waterController').removeWater);
router.get('/water/history', require('../controllers/waterController').getWaterHistory);
router.post('/log-steps', logSteps);
router.get('/ai-recommendation', getAIRecommendation);
router.put('/diet', updateSelfDiet);
router.get('/diet/:day', getDietByDay);

// Sleep Tracking
router.post('/sleep', logSleep);
router.get('/sleep/analytics', getSleepAnalytics);

// Recipes
router.get('/recipes', require('../controllers/recipeController').getDailyRecipes);

module.exports = router;
