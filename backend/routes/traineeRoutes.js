const express = require('express');
const { getDashboard, logProgress, uploadProgressPhoto } = require('../controllers/traineeController');
const { protect, authorize } = require('../middleware/auth');
const upload = require('../middleware/upload');
const router = express.Router();

router.use(protect);
router.use(authorize('trainee'));

router.get('/dashboard', getDashboard);
router.post('/progress', logProgress);
router.post('/upload-photo', upload.single('photo'), uploadProgressPhoto);

module.exports = router;
