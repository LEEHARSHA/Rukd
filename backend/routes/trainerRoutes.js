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

router.put('/trainee/reset-password', require('../controllers/trainerController').resetTraineePassword);
router.delete('/trainee/:traineeId', require('../controllers/trainerController').deleteTrainee);

router.patch('/trainees/:id', updateTraineeStatus);
router.post('/activate-trainee/:id', require('../controllers/trainerController').activateTrainee);

router.get('/trainee-progress/:traineeId', getTraineeProgress);
router.get('/trainee-comparison/:traineeId', require('../controllers/trainerController').getTraineeComparison);

router.get('/trainee-workout/:traineeId', require('../controllers/trainerController').getTraineeWorkout);
router.get('/trainee-diet/:traineeId/:day', require('../controllers/trainerController').getTraineeDietByDay);
router.post('/workout', require('../controllers/trainerController').updateWorkout);
router.post('/diet', require('../controllers/trainerController').updateDiet);

router.post('/generate-workout/:traineeId', require('../controllers/workoutController').generateSmartWorkout);
router.post('/assign-diet/:traineeId', require('../controllers/dietController').assignDietPlan);

// Assignment management (persistent storage)
router.get('/assignment/:traineeId', require('../controllers/trainerController').getAssignment);
router.post('/assignment/goal', require('../controllers/trainerController').updateGoal);
router.post('/assignment/workout', require('../controllers/trainerController').updateAssignmentWorkout);
router.post('/assignment/diet', require('../controllers/trainerController').updateAssignmentDiet);
router.post('/assignment/supplements', require('../controllers/trainerController').updateAssignmentSupplements);

module.exports = router;
