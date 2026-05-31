const express = require('express');
const {
  getWorkoutDashboard,
  logWorkoutSession,
  logExerciseHistory,
  getExerciseHistory,
  getWorkoutAnalytics,
  regenerateWorkoutPlan
} = require('../controllers/workoutController');
const { protect, authorize } = require('../middleware/auth');

const router = express.Router();

router.use(protect);
router.use(authorize('trainee'));

router.get('/dashboard', getWorkoutDashboard);
router.get('/analytics', getWorkoutAnalytics);
router.get('/exercise-history', getExerciseHistory);
router.post('/log-session', logWorkoutSession);
router.post('/exercise-history', logExerciseHistory);
router.post('/regenerate', regenerateWorkoutPlan);

module.exports = router;
