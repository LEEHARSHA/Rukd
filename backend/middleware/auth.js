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

/** Resolve role for legacy records that may not have role set in MongoDB. */
const resolveUserRole = (user) => {
  if (user.role) return user.role.toLowerCase();
  if (user.gymName !== undefined || user.experience !== undefined) return 'trainer';
  if (user.isOnboarded !== undefined || user.trainingMode !== undefined) return 'trainee';
  return 'trainee';
};

exports.authorize = (...roles) => {
  return (req, res, next) => {
    const userRole = resolveUserRole(req.user);
    const allowed = roles.map((r) => r.toLowerCase());
    if (!allowed.includes(userRole)) {
      console.log(`[AUTH] authorize denied: userRole=${userRole} required=${allowed.join(',')}`);
      return res.status(403).json({
        message: `User role ${userRole} is not authorized to access this route`
      });
    }
    next();
  };
};
