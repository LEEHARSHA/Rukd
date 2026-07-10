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

const escapeRegex = (value) => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

const normalizeAuthCode = (value) => {
  if (typeof value !== 'string') return '';
  return value.trim().toUpperCase();
};

const buildAuthorizationCodeLookup = (code) => {
  const normalizedCode = normalizeAuthCode(code);
  return {
    $or: [
      { authorizationCode: { $regex: `^${escapeRegex(normalizedCode)}$`, $options: 'i' } },
      { code: { $regex: `^${escapeRegex(normalizedCode)}$`, $options: 'i' } }
    ]
  };
};

const findValidAuthorizationCode = async (code) => {
  const normalizedCode = normalizeAuthCode(code);
  if (!normalizedCode) {
    console.log(`[AUTH CODE] Empty normalized code provided`);
    return null;
  }

  console.log(`[AUTH CODE] Authorization code entered=${normalizedCode}`);
  console.log(`[AUTH CODE] Searching MongoDB for authorizationCode=${normalizedCode}`);
  console.log(`[AUTH CODE] Collection searched=AuthorizationCode, field searched=authorizationCode/code`);
  const authCode = await AuthorizationCode.findOne({
    ...buildAuthorizationCodeLookup(normalizedCode),
    status: 'Active',
    expiryDate: { $gte: new Date() },
    isUsed: { $ne: true }
  }).populate('trainer');

  if (!authCode) {
    console.log(`[AUTH CODE] Coach not found for code=${normalizedCode}`);
    console.log(`[AUTH CODE] Checked: status=Active, expiryDate>now, isUsed!=true`);
    return null;
  }

  console.log(`[AUTH CODE] Coach found for code=${normalizedCode} coachId=${authCode.trainer?._id}`);
  console.log(`[AUTH CODE] Authorization successful for code=${normalizedCode}`);
  return authCode;
};

const consumeAuthorizationCode = async (code) => {
  const normalizedCode = normalizeAuthCode(code);
  if (!normalizedCode) {
    console.log(`[AUTH CODE] Empty normalized code provided`);
    return null;
  }

  console.log(`[AUTH CODE] Consuming code=${normalizedCode}`);
  const updated = await AuthorizationCode.findOneAndUpdate(
    buildAuthorizationCodeLookup(normalizedCode),
    {
      $set: {
        isUsed: true,
        status: 'Revoked',
        updatedAt: new Date(),
        authorizationCode: normalizedCode,
        code: normalizedCode
      }
    },
    { new: true }
  );

  if (updated) {
    console.log(`[CODE CONSUMPTION] Code marked as used - code=${normalizedCode}`);
  } else {
    console.log(`[CODE CONSUMPTION] Code not found for consumption - code=${normalizedCode}`);
  }

  return updated;
};

const findUserByEmail = async (email) => {
  const pattern = new RegExp(`^${escapeRegex(email)}$`, 'i');
  let user = await Trainer.findOne({ email: pattern });
  if (user) return { user, role: (user.role || 'trainer').toLowerCase() };
  user = await Trainee.findOne({ email: pattern });
  if (user) return { user, role: (user.role || 'trainee').toLowerCase() };
  return { user: null, role: null };
};

const buildAuthPayload = (user, role) => {
  const resolvedRole = (user.role || role || 'trainee').toLowerCase();
  const isTrainee = resolvedRole === 'trainee';
  return {
    _id: user._id.toString(),
    name: user.name,
    email: user.email,
    role: resolvedRole,
    token: generateToken(user._id),
    status: user.status,
    onboardingCompleted: isTrainee ? !!user.isOnboarded : true,
    trainingMode: isTrainee ? user.trainingMode ?? null : null,
    fitnessGoal: isTrainee ? user.fitnessGoal ?? null : null,
  };
};

const createGoogleTrainee = async ({ name, email, googleUid, picture }) => {
  const code = `GOOGLE-${Math.random().toString(36).toUpperCase().slice(-6)}`;
  return Trainee.create({
    name,
    email,
    password: Math.random().toString(36).slice(-8),
    googleUid,
    profileImageUrl: picture || null,
    authorizationCode: code,
    status: 'Active',
    role: 'trainee',
    isOnboarded: false,
    isActive: true,
    // trainingMode & fitnessGoal unset — chosen during onboarding
  });
};

const createGoogleTrainer = async ({ name, email, googleUid, picture }) => {
  return Trainer.create({
    name,
    email,
    password: Math.random().toString(36).slice(-8),
    phone: 'N/A',
    gymName: 'N/A',
    gymAddress: 'N/A',
    experience: 0,
    googleUid,
    profilePhoto: picture || null,
    status: 'Pending',
    role: 'trainer',
  });
};

// @desc    Production Google Sign-In (verify ID token, find or auto-create user)
// @route   POST /api/auth/google
exports.googleSignIn = async (req, res) => {
  const { idToken, role: requestedRole } = req.body;

  if (!idToken || typeof idToken !== 'string') {
    console.log('GOOGLE_LOGIN_FAILED');
    console.log('GOOGLE_LOGIN_FAILED: missing idToken');
    return res.status(400).json({ message: 'Google ID token is required' });
  }

  try {
    console.log('GOOGLE_AUTH_API_CALLED');

    const ticket = await client.verifyIdToken({
      idToken,
      audience: googleClientId,
    });

    const payload = ticket.getPayload();
    const email = payload?.email?.trim().toLowerCase();
    const name = payload?.name || 'Anup Fitness User';
    const picture = payload?.picture || null;
    const googleUid = payload?.sub;

    if (!email) {
      console.log('GOOGLE_LOGIN_FAILED');
      return res.status(400).json({ message: 'Google account has no email address' });
    }

    console.log('GOOGLE_ID_TOKEN_RECEIVED');
    console.log(`GOOGLE_ID_TOKEN_RECEIVED email=${email} uid=${googleUid}`);

    let { user, role } = await findUserByEmail(email);

    if (user) {
      console.log('GOOGLE_USER_FOUND');
      console.log(`GOOGLE_USER_FOUND email=${email} role=${role}`);
      if (googleUid) {
        if (role === 'trainee' && !user.googleUid) user.googleUid = googleUid;
        if (role === 'trainer' && !user.googleUid) user.googleUid = googleUid;
        if (picture) {
          if (role === 'trainee' && !user.profileImageUrl) user.profileImageUrl = picture;
          if (role === 'trainer' && !user.profilePhoto) user.profilePhoto = picture;
        }
        await user.save();
      }
    } else {
      const wantTrainer = requestedRole === 'trainer';
      if (wantTrainer) {
        user = await createGoogleTrainer({ name, email, googleUid, picture });
        role = 'trainer';
      } else {
        user = await createGoogleTrainee({ name, email, googleUid, picture });
        role = 'trainee';
      }
      console.log('GOOGLE_USER_CREATED');
      console.log(`GOOGLE_USER_CREATED email=${email} role=${role}`);
    }

    const authPayload = buildAuthPayload(user, role);
    console.log('GOOGLE_LOGIN_SUCCESS');
    console.log(`GOOGLE_LOGIN_SUCCESS email=${email} role=${authPayload.role}`);
    return res.json(authPayload);
  } catch (error) {
    console.log('GOOGLE_LOGIN_FAILED');
    console.error('GOOGLE_LOGIN_FAILED:', error.message);
    if (error.message?.includes('Token used too late') || error.message?.includes('Invalid token')) {
      return res.status(401).json({ message: 'Invalid or expired Google token. Please try again.' });
    }
    return res.status(500).json({ message: 'Google sign-in failed. Please try again.' });
  }
};

// @desc    Google Login by email (legacy / fallback)
// @route   POST /api/auth/google-login
exports.googleLogin = async (req, res) => {
  const rawEmail = req.body?.email;
  if (!rawEmail || typeof rawEmail !== 'string') {
    return res.status(400).json({ success: false, message: 'Email is required' });
  }
  const email = rawEmail.trim().toLowerCase();
  const { googleUid, name } = req.body;

  try {
    console.log('GOOGLE_AUTH_API_CALLED');
    let { user, role } = await findUserByEmail(email);

    if (!user) {
      user = await createGoogleTrainee({
        name: name || 'Anup Fitness User',
        email,
        googleUid: googleUid || null,
        picture: null,
      });
      role = 'trainee';
      console.log('GOOGLE_USER_CREATED');
      console.log(`GOOGLE_USER_CREATED (fallback) email=${email}`);
    } else {
      console.log('GOOGLE_USER_FOUND');
      console.log(`GOOGLE_USER_FOUND (fallback) email=${email}`);
    }

    const authPayload = buildAuthPayload(user, role);
    console.log('GOOGLE_LOGIN_SUCCESS');
    return res.json({
      success: true,
      role: authPayload.role,
      token: authPayload.token,
      user: {
        _id: authPayload._id,
        name: authPayload.name,
        email: authPayload.email,
        role: authPayload.role,
        status: authPayload.status,
        onboardingCompleted: authPayload.onboardingCompleted,
        trainingMode: authPayload.trainingMode,
      },
    });
  } catch (error) {
    console.log('GOOGLE_LOGIN_FAILED');
    console.error('Google Login Backend Error:', error);
    res.status(500).json({ success: false, message: 'Server error during database check' });
  }
};

// @desc    Auto-register from Google (legacy — prefer POST /api/auth/google)
// @route   POST /api/auth/google-register
exports.googleRegister = async (req, res) => {
  const { email, name, googleUid, role } = req.body;

  try {
    const normalizedEmail = email?.trim().toLowerCase();
    let { user, role: existingRole } = await findUserByEmail(normalizedEmail);

    if (!user) {
      if (role === 'trainer') {
        user = await createGoogleTrainer({ name, email: normalizedEmail, googleUid, picture: null });
        existingRole = 'trainer';
      } else {
        user = await createGoogleTrainee({ name, email: normalizedEmail, googleUid, picture: null });
        existingRole = 'trainee';
      }
    }

    const authPayload = buildAuthPayload(user, existingRole);
    res.status(201).json({
      success: true,
      role: authPayload.role,
      token: authPayload.token,
      user: {
        _id: authPayload._id,
        name: authPayload.name,
        email: authPayload.email,
        role: authPayload.role,
        status: authPayload.status,
        onboardingCompleted: authPayload.onboardingCompleted,
        trainingMode: authPayload.trainingMode,
      },
    });
  } catch (error) {
    res.status(500).json({ success: false, message: error.message });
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
      experience: parseInt(experience, 10) || 0,
      status: 'Pending',
      role: 'trainer',
    });

    res.status(201).json(buildAuthPayload(trainer, 'trainer'));
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Login trainer / admin
// @route   POST /api/auth/trainer/login
exports.loginTrainer = async (req, res) => {
  try {
    const { email, password } = req.body;
    const trainer = await Trainer.findOne({ email: new RegExp(`^${escapeRegex(email.trim())}$`, 'i') });

    if (!trainer || !(await trainer.comparePassword(password))) {
      return res.status(401).json({ message: 'Invalid credentials' });
    }

    res.json(buildAuthPayload(trainer, trainer.role || 'trainer'));
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Register trainee (authorization code flow)
// @route   POST /api/auth/trainee/register
exports.registerTrainee = async (req, res) => {
  try {
    const { name, email, dob, gender, height, weight, goal, trainerId, authorizationCode } = req.body;
    const normalizedCode = normalizeAuthCode(authorizationCode);

    console.log(`[INVITATION CODE RECEIVED] registration code=${normalizedCode}`);

    if (email) {
      const exists = await Trainee.findOne({ email: email.trim().toLowerCase() });
      if (exists) {
        console.log(`[REGISTRATION FAILURE] Trainee with email already exists: ${email}`);
        return res.status(400).json({ message: 'Trainee already exists' });
      }
    }

    const goalMap = {
      Bulk: 'BULKING',
      Bulking: 'BULKING',
      BULKING: 'BULKING',
      Cut: 'CUTTING',
      Cutting: 'CUTTING',
      CUTTING: 'CUTTING',
      'Fat Loss': 'FAT_LOSS',
      FAT_LOSS: 'FAT_LOSS',
      Recomposition: 'BODY_RECOMPOSITION',
      'Body Recomposition': 'BODY_RECOMPOSITION',
      BODY_RECOMPOSITION: 'BODY_RECOMPOSITION',
    };

    let linkedTrainerId = trainerId;
    if (normalizedCode) {
      console.log(`[CODE VALIDATION] Finding AuthorizationCode for code=${normalizedCode}`);
      const invitationCode = await findValidAuthorizationCode(normalizedCode);
      if (invitationCode?.trainer) {
        linkedTrainerId = invitationCode.trainer._id || invitationCode.trainer;
        console.log(`[TRAINEE LINKED] Linked trainee to coachId=${linkedTrainerId}`);
      } else {
        console.log(`[INVITATION CODE VALIDATION] No active coach found for code=${normalizedCode}`);
        return res.status(401).json({ message: 'Invalid invitation code' });
      }
    }

    const trainee = await Trainee.create({
      name,
      email: email?.trim().toLowerCase(),
      password: Math.random().toString(36).slice(-8),
      dob: dob || new Date('2000-01-01'),
      gender: ['Male', 'Female', 'Other'].includes(gender) ? gender : 'Male',
      height: height || 0,
      weight: weight || 0,
      fitnessGoal: goalMap[goal] || 'FAT_LOSS',
      trainer: linkedTrainerId,
      authorizationCode: normalizedCode,
      status: 'Pending',
      role: 'trainee',
      isOnboarded: false,
    });

    // Only consume the code AFTER successful trainee creation
    if (normalizedCode) {
      console.log(`[CODE CONSUMPTION] Marking code as used code=${normalizedCode}`);
      await consumeAuthorizationCode(normalizedCode);
      console.log(`[CODE CONSUMED] Code marked as used/revoked`);
    }

    console.log(`[TRAINEE CREATED] traineeId=${trainee._id} coachId=${linkedTrainerId}`);
    res.status(201).json(buildAuthPayload(trainee, 'trainee'));
  } catch (error) {
    console.error(`[REGISTRATION ERROR] ${error.message}`);
    res.status(500).json({ message: error.message });
  }
};

// @desc    Login trainee (Anup code or email + password)
// @route   POST /api/auth/trainee/login
exports.loginTrainee = async (req, res) => {
  try {
    const { email, password, code, authorizationCode } = req.body;
    const normalizedCode = normalizeAuthCode(authorizationCode || code);
    console.log(`[AUTH CODE] Authorization code received=${normalizedCode}`);
    console.log(`[AUTH CODE] Authorization code sent=${normalizedCode}`);

    let trainee;

    if (normalizedCode) {
      console.log(`[AUTH CODE] Finding AuthorizationCode for code=${normalizedCode}`);
      const invitationCode = await findValidAuthorizationCode(normalizedCode);
      if (!invitationCode) {
        console.log(`[AUTH CODE] Login failure: invalid invitation code=${normalizedCode}`);
        return res.status(401).json({ message: 'Invalid invitation code' });
      }

      console.log(`[AUTH CODE] AuthorizationCode found. trainer=${invitationCode.trainer?._id}`);
      console.log(`[AUTH CODE] Searching trainee collection for authorizationCode=${normalizedCode}`);
      trainee = await Trainee.findOne({
        authorizationCode: { $regex: `^${escapeRegex(normalizedCode)}$`, $options: 'i' }
      });

      if (trainee) {
        console.log(`[TRAINEE FOUND] Found existing trainee ${trainee._id}`);
        trainee.trainer = invitationCode.trainer?._id || invitationCode.trainer;
        console.log(`[TRAINEE UPDATE] Updating trainer link to ${trainee.trainer}`);
        await trainee.save();
        console.log(`[TRAINEE UPDATED] Trainee saved with trainer link`);
      } else {
        console.log(`[TRAINEE NOT FOUND] Creating new trainee from invitation code=${normalizedCode}`);
        trainee = await Trainee.create({
          name: `Trainee ${normalizedCode}`,
          password: Math.random().toString(36).slice(-8),
          trainer: invitationCode.trainer?._id || invitationCode.trainer,
          authorizationCode: normalizedCode,
          status: 'Pending',
          role: 'trainee',
          isOnboarded: false,
        });
        console.log(`[TRAINEE CREATED] New trainee created with ID=${trainee._id}, trainer=${trainee.trainer}`);
      }

      // Validate trainer was linked
      if (!trainee.trainer) {
        console.error(`[LOGIN FAILURE] Trainee trainer not set after creation/update`);
        return res.status(500).json({ message: 'Failed to link trainer to trainee' });
      }

      // Only consume the code AFTER successful trainee creation/update
      console.log(`[AUTH CODE] Marking code as used code=${normalizedCode}`);
      await consumeAuthorizationCode(normalizedCode);
      console.log(`[AUTH CODE] Code marked as used/revoked`);

      console.log(`[AUTH CODE] Trainee linked traineeId=${trainee._id} coachId=${trainee.trainer}`);
      console.log(`[AUTH CODE] JWT generated for traineeId=${trainee._id}`);
      console.log(`[AUTH CODE] Token returned for traineeId=${trainee._id}`);
      return res.json(buildAuthPayload(trainee, 'trainee'));
    }

    const normalizedEmail = email?.trim().toLowerCase();
    if (normalizedEmail && password) {
      console.log(`[EMAIL LOGIN] Looking up trainee by email=${normalizedEmail}`);
      trainee = await Trainee.findOne({ email: new RegExp(`^${escapeRegex(normalizedEmail)}$`, 'i') });

      if (!trainee) {
        console.log(`[LOGIN FAILURE] Trainee not found for email=${normalizedEmail}`);
        return res.status(401).json({ message: 'Invalid credentials' });
      }

      const passwordMatches = await trainee.comparePassword(password);
      if (!passwordMatches) {
        console.log(`[LOGIN FAILURE] Invalid password for email=${normalizedEmail}`);
        return res.status(401).json({ message: 'Invalid credentials' });
      }
    } else {
      console.log(`[LOGIN FAILURE] Missing credentials`);
      return res.status(400).json({ message: 'Provide authorization code or email and password' });
    }

    console.log(`[LOGIN SUCCESS] traineeId=${trainee._id}`);
    res.json(buildAuthPayload(trainee, 'trainee'));
  } catch (error) {
    console.error(`[LOGIN ERROR] ${error.message}`);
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
      trainingMode: isTrainee ? user.trainingMode ?? null : null,
      fitnessGoal: isTrainee ? user.fitnessGoal ?? null : null,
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
      govtIdUrl: trainer.govtIdUrl,
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
