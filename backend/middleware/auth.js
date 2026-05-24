const jwt = require('jsonwebtoken');
const Trainer = require('../models/Trainer');
const Trainee = require('../models/Trainee');

exports.protect = async (req, res, next) => {
  let token;
  if (req.headers.authorization && req.headers.authorization.startsWith('Bearer')) {
    token = req.headers.authorization.split(' ')[1];
  }

  if (!token) {
    return res.status(401).json({ message: 'Not authorized to access this route' });
  }

  try {
    const decoded = jwt.verify(token, process.env.JWT_SECRET || 'secret');

    // Check if it's a trainer
    let user = await Trainer.findById(decoded.id);
    if (!user) {
      // Check if it's a trainee
      user = await Trainee.findById(decoded.id);
    }

    if (!user) {
      return res.status(404).json({ message: 'No user found with this id' });
    }

    req.user = user;
    next();
  } catch (err) {
    return res.status(401).json({ message: 'Not authorized to access this route' });
  }
};

exports.authorize = (...roles) => {
  return (req, res, next) => {
    if (!roles.includes(req.user.role)) {
      return res.status(403).json({
        message: `User role ${req.user.role} is not authorized to access this route`
      });
    }
    next();
  };
};
