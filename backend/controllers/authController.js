const Trainer = require('../models/Trainer');
const Trainee = require('../models/Trainee');
const AuthorizationCode = require('../models/AuthorizationCode');
const jwt = require('jsonwebtoken');

const generateToken = (id) => {
  return jwt.sign({ id }, process.env.JWT_SECRET || 'secret', {
    expiresIn: '30d',
  });
};

// @desc    Register a trainer
// @route   POST /api/auth/trainer/register
exports.registerTrainer = async (req, res) => {
  try {
    const { name, email, password, phone, gymName, gymAddress, experience } = req.body;

    const trainerExists = await Trainer.findOne({ email });
    if (trainerExists) {
      return res.status(400).json({ message: 'Trainer already exists' });
    }

    const trainer = await Trainer.create({
      name,
      email,
      password,
      phone,
      gymName,
      gymAddress,
      experience
    });

    res.status(201).json({
      _id: trainer._id,
      name: trainer.name,
      email: trainer.email,
      status: trainer.status,
      token: generateToken(trainer._id),
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Trainer Login
// @route   POST /api/auth/trainer/login
exports.loginTrainer = async (req, res) => {
  const { email, password } = req.body;
  try {
    const trainer = await Trainer.findOne({ email });
    if (trainer && (await trainer.comparePassword(password))) {
      res.json({
        _id: trainer._id,
        name: trainer.name,
        email: trainer.email,
        status: trainer.status,
        role: trainer.role,
        token: generateToken(trainer._id),
      });
    } else {
      res.status(401).json({ message: 'Invalid email or password' });
    }
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Register a trainee (request for coach)
// @route   POST /api/auth/trainee/register
exports.registerTrainee = async (req, res) => {
  try {
    const { name, email, dob, gender, height, weight, goal, trainerId, authorizationCode } = req.body;

    const traineeExists = await Trainee.findOne({ email });
    if (traineeExists) {
      return res.status(400).json({ message: 'Trainee already exists' });
    }

    const trainee = await Trainee.create({
      name,
      email,
      dob,
      gender,
      height,
      weight,
      goal,
      trainer: trainerId,
      authorizationCode, // Provided by coach? or unique string
      status: 'Pending'
    });

    res.status(201).json({
      message: 'Registration request sent to coach',
      _id: trainee._id,
      status: trainee.status
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Trainee Login
// @route   POST /api/auth/trainee/login
exports.loginTrainee = async (req, res) => {
  const { email, password } = req.body;
  try {
    const trainee = await Trainee.findOne({ email });
    if (trainee && trainee.status === 'Active' && (await trainee.comparePassword(password))) {
      res.json({
        _id: trainee._id,
        name: trainee.name,
        email: trainee.email,
        role: trainee.role,
        token: generateToken(trainee._id),
      });
    } else if (trainee && trainee.status === 'Pending') {
      res.status(401).json({ message: 'Account pending activation by coach' });
    } else {
      res.status(401).json({ message: 'Invalid email or password' });
    }
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Upload Trainer Govt ID
// @route   POST /api/auth/trainer/upload-id
exports.uploadTrainerId = async (req, res) => {
  try {
    if (!req.file) {
      return res.status(400).json({ message: 'Please upload a file' });
    }

    const trainer = await Trainer.findById(req.user._id);
    if (!trainer) {
      return res.status(404).json({ message: 'Trainer not found' });
    }

    trainer.govtIdUrl = `/uploads/${req.file.filename}`;
    await trainer.save();

    res.status(200).json({
      message: 'ID uploaded successfully',
      govtIdUrl: trainer.govtIdUrl
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
