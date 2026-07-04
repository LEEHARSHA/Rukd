const express = require('express');
const { resetTraineePassword, deleteTrainee } = require('../controllers/trainerController');
const { protect, authorize } = require('../middleware/auth');
const router = express.Router();

router.use(protect);
router.use(authorize('trainer')); // Coach/trainer authorization

// PUT /api/coach/trainee/reset-password
router.put('/trainee/reset-password', (req, res, next) => {
  console.log(`[ROUTE] Password update request received PUT /api/coach/trainee/reset-password traineeId=${req.body?.traineeId}`);
  next();
}, resetTraineePassword);

// DELETE /api/coach/trainee/:traineeId
router.delete('/trainee/:traineeId', (req, res, next) => {
  console.log(`[ROUTE] Delete trainee request received DELETE /api/coach/trainee/${req.params.traineeId}`);
  next();
}, deleteTrainee);

module.exports = router;
