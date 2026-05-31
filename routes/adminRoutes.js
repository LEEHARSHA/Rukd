const express = require('express');
const { getPendingTrainers, verifyTrainer } = require('../controllers/adminController');
const { protect } = require('../middleware/auth');
const router = express.Router();

// Simple middleware to check for admin role
const adminOnly = (req, res, next) => {
  if (req.user && req.user.role === 'admin') {
    next();
  } else {
    res.status(403).json({ message: 'Admin access only' });
  }
};

router.get('/trainers/pending', protect, adminOnly, getPendingTrainers);
router.patch('/trainers/:id/verify', protect, adminOnly, verifyTrainer);

module.exports = router;
