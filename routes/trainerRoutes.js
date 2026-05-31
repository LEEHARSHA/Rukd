const express = require('express');
const { createTrainee, getTrainees, updateTraineeStatus, getTraineeProgress } = require('../controllers/trainerController');
const { protect, authorize } = require('../middleware/auth');
const router = express.Router();

router.use(protect);
router.use(authorize('trainer'));

router.get('/profile', require('../controllers/settingsController').getTrainerProfile);
router.put('/profile', require('../controllers/settingsController').updateTrainerProfile);

router.route('/trainees')
  .post(createTrainee)
  .get(getTrainees);

router.patch('/trainees/:id', updateTraineeStatus);
router.post('/activate-trainee/:id', require('../controllers/trainerController').activateTrainee);

router.get('/trainee-progress/:traineeId', getTraineeProgress);
router.get('/trainee-comparison/:traineeId', require('../controllers/trainerController').getTraineeComparison);

router.post('/workout', require('../controllers/trainerController').updateWorkout);
router.post('/diet', require('../controllers/trainerController').updateDiet);

router.post('/generate-workout/:traineeId', require('../controllers/workoutController').generateSmartWorkout);
router.post('/assign-diet/:traineeId', require('../controllers/dietController').assignDietPlan);

module.exports = router;
