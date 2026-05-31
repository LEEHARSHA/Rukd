const Trainer = require('../models/Trainer');
const Trainee = require('../models/Trainee');
const AuthorizationCode = require('../models/AuthorizationCode');
const jwt = require('jsonwebtoken');
const { OAuth2Client } = require('google-auth-library');

const googleClientId = process.env.GOOGLE_CLIENT_ID || '48749090593-9865kip0c8btcf6569ladp6gmbe43e5s.apps.googleusercontent.com';
const client = new OAuth2Client(googleClientId);

const generateToken = (id) => {
  return jwt.sign({ id }, process.env.JWT_SECRET || 'secret', {
    expiresIn: '30d',
  });
};

// @desc    Google Login (Verify Email in DB)
// @route   POST /api/auth/google-login
exports.googleLogin = async (req, res) => {
  const rawEmail = req.body?.email;
  if (!rawEmail || typeof rawEmail !== 'string') {
    return res.status(400).json({ success: false, message: 'Email is required' });
  }
  const email = rawEmail.trim().toLowerCase();

  try {
    let user = await Trainer.findOne({ email: new RegExp(`^${email.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}$`, 'i') });
    let role = 'trainer';

    if (!user) {
      user = await Trainee.findOne({ email: new RegExp(`^${email.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}$`, 'i') });
      role = 'trainee';
    }

    if (user) {
      const resolvedRole = (user.role || role).toLowerCase();
      const isTrainee = resolvedRole === 'trainee';
      console.log(`DATABASE_USER_FOUND: ${email} role=${resolvedRole}`);

      return res.json({
        success: true,
        role: resolvedRole,
        token: generateToken(user._id),
        user: {
          _id: user._id.toString(),
          name: user.name,
          email: user.email,
          role: resolvedRole,
          status: user.status,
          onboardingCompleted: isTrainee ? !!user.isOnboarded : true,
          trainingMode: isTrainee ? user.trainingMode : null
        }
      });
    }

    console.log(`DATABASE_USER_NOT_FOUND: ${email}`);
    return res.status(200).json({
      success: false,
      message: 'User not registered'
    });
  } catch (error) {
    console.error('Google Login Backend Error:', error);
    res.status(500).json({ success: false, message: 'Server error during database check' });
  }
};

// @desc    Auto-register from Google
// @route   POST /api/auth/google-register
exports.googleRegister = async (req, res) => {
    const { email, name, googleUid, role } = req.body;

    try {
        let user;
        if (role === 'trainer') {
            user = await Trainer.create({
                name,
                email,
                password: Math.random().toString(36).slice(-8),
                phone: 'N/A',
                gymName: 'N/A',
                gymAddress: 'N/A',
                experience: 0,
                status: 'Pending',
                role: 'trainer'
            });
        } else {
            user = await Trainee.create({
                name,
                email,
                password: Math.random().toString(36).slice(-8),
                dob: new Date('2000-01-01'),
                gender: 'Other',
                height: 0,
                weight: 0,
                fitnessGoal: 'FAT_LOSS',
                trainer: '000000000000000000000000',
                authorizationCode: `GOOGLE-${Math.random().toString(36).toUpperCase().slice(-6)}`,
                status: 'Active', // Auto-registered trainees should be active
                role: 'trainee',
                isOnboarded: false,
                trainingMode: 'SELF_GUIDED'
            });
        }

        const resolvedRole = (user.role || role).toLowerCase();
        const isTrainee = resolvedRole === 'trainee';

        res.status(201).json({
            success: true,
            role: resolvedRole,
            token: generateToken(user._id),
            user: {
                _id: user._id.toString(),
                name: user.name,
                email: user.email,
                role: resolvedRole,
                status: user.status,
                onboardingCompleted: isTrainee ? !!user.isOnboarded : true,
                trainingMode: isTrainee ? user.trainingMode : null
            }
        });
    } catch (error) {
        res.status(500).json({ success: false, message: error.message });
    }
};

// @desc    Google Sign In
// @route   POST /api/auth/google
exports.googleSignIn = async (req, res) => {
  const { idToken, role: requestedRole } = req.body;

  try {
    const ticket = await client.verifyIdToken({
      idToken,
      audience: googleClientId,
    });

    const { email, name, picture } = ticket.getPayload();

    // 1. Check if user is a Trainer
    let user = await Trainer.findOne({ email });
    let role = 'trainer';

    // 2. If not a Trainer, check if user is a Trainee
    if (!user) {
      user = await Trainee.findOne({ email });
      role = 'trainee';
    }

    // 3. If user doesn't exist, create a new one based on the requested role
    if (!user) {
      console.log(`Creating new user with email: ${email} and role: ${requestedRole || 'trainee'}`);

      if (requestedRole === 'trainer') {
        user = await Trainer.create({
          name: name,
          email: email,
          password: Math.random().toString(36).slice(-8), // Dummy password for Google users
          phone: 'N/A',
          gymName: 'N/A',
          gymAddress: 'N/A',
          experience: 0,
          status: 'Pending', // Force upload of ID
          role: 'trainer'
        });
        role = 'trainer';
      } else {
        // Default to Trainee if role is trainee or not specified
        // Note: Trainee model requires a trainer and dob, height, weight etc.
        // We might need a special "Quick Signup" status or allow nulls if possible.
        // For now, let's try to provide minimal defaults that satisfy the schema.
        user = await Trainee.create({
          name: name,
          email: email,
          password: Math.random().toString(36).slice(-8),
          dob: new Date('2000-01-01'),
          gender: 'Other',
          height: 0,
          weight: 0,
          fitnessGoal: 'FAT_LOSS',
          trainer: '000000000000000000000000', // Dummy ID or we need a way to link later
          authorizationCode: `GOOGLE-${Math.random().toString(36).toUpperCase().slice(-6)}`,
          status: 'Pending',
          role: 'trainee'
        });
        role = 'trainee';
      }
    }

    if (user) {
      // User found or created, return token
      res.json({
        _id: user._id,
        name: user.name,
        email: user.email,
        status: user.status,
        role: user.role || role,
        onboardingCompleted: user.role === 'trainee' ? user.isOnboarded : true,
        trainingMode: user.role === 'trainee' ? user.trainingMode : null,
        token: generateToken(user._id),
      });
    }
  } catch (error) {
    console.error('Google Sign-In Error:', error);
    res.status(400).json({ message: 'Google sign-in failed' });
  }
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
      role: trainer.role || 'trainer',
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
    const { name, email, password, dob, gender, height, weight, fitnessGoal, trainerId, authorizationCode } = req.body;

    // 1. Validate Authorization Code (ensure it's not expired, not used, and active)
    const authCode = await AuthorizationCode.findOne({
      code: authorizationCode,
      expiryDate: { $gt: new Date() },
      isUsed: false,
      status: 'Active'
    });

    if (!authCode) {
      return res.status(400).json({ message: 'Invalid, expired, or already used authorization code' });
    }

    // 2. Check if a Trainee already exists under this code
    let trainee = await Trainee.findOne({ authorizationCode });

    if (trainee) {
      // Ensure the email is not taken by another trainee
      if (email && email !== trainee.email) {
        const emailExists = await Trainee.findOne({ email, authorizationCode: { $ne: authorizationCode } });
        if (emailExists) {
          return res.status(400).json({ message: 'Trainee with this email already exists' });
        }
      }

      // Update the existing trainee record pre-created by the trainer
      trainee.name = name || trainee.name;
      trainee.email = email || trainee.email;
      if (password) {
        trainee.password = password; // Hashed automatically by Trainee pre-save hook
      }
      trainee.dob = dob || trainee.dob;
      trainee.gender = gender || trainee.gender;
      trainee.height = height || trainee.height;
      trainee.weight = weight || trainee.weight;
      trainee.fitnessGoal = fitnessGoal || trainee.fitnessGoal;
      trainee.status = 'Pending';

      await trainee.save();
    } else {
      // Fallback: Create new trainee if not pre-created (ensure email is unique)
      if (email) {
        const emailExists = await Trainee.findOne({ email });
        if (emailExists) {
          return res.status(400).json({ message: 'Trainee with this email already exists' });
        }
      }

      trainee = await Trainee.create({
        name,
        email,
        password,
        dob,
        gender,
        height,
        weight,
        fitnessGoal,
        trainer: trainerId || authCode.trainer,
        authorizationCode,
        status: 'Pending'
      });
    }

    // 3. Mark the Authorization Code as used and revoked
    authCode.isUsed = true;
    authCode.status = 'Revoked';
    await authCode.save();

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
exports.loginTrainee = async (req, res) => {
  const { email, password, code } = req.body;
  try {
    if (code) {
      const trainee = await Trainee.findOne({ authorizationCode: code });
      if (trainee) {
        // Automatically activate if logging in with code for the first time
        if (trainee.status === 'Pending') {
          trainee.status = 'Active';
          await trainee.save();
        }
        return res.json({
          _id: trainee._id,
          name: trainee.name,
          email: trainee.email,
          role: trainee.role,
          onboardingCompleted: trainee.isOnboarded,
          trainingMode: trainee.trainingMode,
          token: generateToken(trainee._id),
        });
      } else {
        return res.status(401).json({ message: 'Invalid RUKD code' });
      }
    }

    const trainee = await Trainee.findOne({ email });
    if (trainee && trainee.status === 'Active' && (await trainee.comparePassword(password))) {
      res.json({
        _id: trainee._id,
        name: trainee.name,
        email: trainee.email,
        role: trainee.role,
        onboardingCompleted: trainee.isOnboarded,
        trainingMode: trainee.trainingMode,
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

// @desc    Get current authenticated user (validate JWT)
// @route   GET /api/auth/me
exports.getMe = async (req, res) => {
  try {
    const user = req.user;
    if (!user) {
      return res.status(401).json({ message: 'Not authorized' });
    }

    const role = user.role || (user.isOnboarded !== undefined ? 'trainee' : 'trainer');
    const isTrainee = role === 'trainee';

    res.json({
      _id: user._id,
      name: user.name,
      email: user.email,
      role,
      status: user.status,
      onboardingCompleted: isTrainee ? !!user.isOnboarded : true,
      trainingMode: isTrainee ? user.trainingMode : null
    });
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
