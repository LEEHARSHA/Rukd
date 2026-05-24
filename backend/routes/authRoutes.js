const express = require('express');
const { registerTrainer, loginTrainer, registerTrainee, loginTrainee, uploadTrainerId } = require('../controllers/authController');
const { protect } = require('../middleware/auth');
const upload = require('../middleware/upload');
const router = express.Router();

router.post('/trainer/register', registerTrainer);
router.post('/trainer/login', loginTrainer);
router.post('/trainee/register', registerTrainee);
router.post('/trainee/login', loginTrainee);
router.post('/trainer/upload-id', protect, upload.single('govtId'), uploadTrainerId);

module.exports = router;
