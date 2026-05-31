const DailyWaterIntake = require('../models/DailyWaterIntake');
const WaterStreak = require('../models/WaterStreak');
const Trainee = require('../models/Trainee');
const WaterLog = require('../models/WaterLog');

const ACHIEVEMENTS = [
  { id: 'hydration_beginner', label: 'Hydration Beginner', minDays: 1 },
  { id: 'streak_3', label: '3 Day Streak', minStreak: 3 },
  { id: 'streak_7', label: '7 Day Streak', minStreak: 7 },
  { id: 'streak_30', label: '30 Day Streak', minStreak: 30 },
  { id: 'streak_100', label: '100 Day Streak', minStreak: 100 }
];

function todayStr() {
  return new Date().toISOString().split('T')[0];
}

function yesterdayStr() {
  const d = new Date();
  d.setDate(d.getDate() - 1);
  return d.toISOString().split('T')[0];
}

function calculateWaterGoalMl(trainee) {
  const weight = trainee.weight || 70;
  return Math.round(weight * 40);
}

async function getOrCreateStreak(userId) {
  let streak = await WaterStreak.findOne({ userId });
  if (!streak) {
    streak = await WaterStreak.create({ userId });
  }
  return streak;
}

function unlockAchievements(streak) {
  const earned = new Set(streak.achievements || []);
  if (streak.totalGoalDays >= 1) earned.add('hydration_beginner');
  if (streak.currentStreak >= 3) earned.add('streak_3');
  if (streak.currentStreak >= 7) earned.add('streak_7');
  if (streak.currentStreak >= 30) earned.add('streak_30');
  if (streak.currentStreak >= 100) earned.add('streak_100');
  streak.achievements = Array.from(earned);
  return streak;
}

async function rolloverIfNeeded(userId, trainee) {
  const today = todayStr();
  const goal = calculateWaterGoalMl(trainee);
  let record = await DailyWaterIntake.findOne({ userId, date: today });

  if (record) {
    if (record.dailyWaterGoal !== goal) {
      record.dailyWaterGoal = goal;
      await record.save();
    }
    return record;
  }

  const previous = await DailyWaterIntake.findOne({ userId }).sort({ date: -1 });
  const streak = await getOrCreateStreak(userId);

  if (previous && previous.date !== today) {
    const yday = yesterdayStr();
    if (previous.date === yday && previous.goalMet) {
      streak.currentStreak += 1;
      streak.lastGoalMetDate = previous.date;
      streak.totalGoalDays += 1;
    } else if (previous.date === yday && !previous.goalMet) {
      streak.currentStreak = 0;
    } else if (previous.date < yday) {
      streak.currentStreak = 0;
    }
    if (streak.currentStreak > streak.longestStreak) {
      streak.longestStreak = streak.currentStreak;
    }
    unlockAchievements(streak);
    await streak.save();
  }

  record = await DailyWaterIntake.create({
    userId,
    currentWaterIntake: 0,
    dailyWaterGoal: goal,
    date: today,
    goalMet: false
  });

  if (trainee.dailyWater !== goal) {
    trainee.dailyWater = goal;
    await trainee.save();
  }

  return record;
}

function buildReminder(intakeMl, goalMl) {
  const remaining = Math.max(0, goalMl - intakeMl);
  if (remaining <= 0) return null;
  if (intakeMl === 0) return "Time to drink water.";
  if (remaining >= 1000) {
    const litres = (remaining / 1000).toFixed(1);
    return `You're ${litres} litre${remaining >= 2000 ? 's' : ''} away from today's goal.`;
  }
  return `You're ${remaining} ml away from today's goal.`;
}

function formatWaterPayload(record, streak, trainee) {
  const intake = record.currentWaterIntake;
  const goal = record.dailyWaterGoal;
  const remaining = Math.max(0, goal - intake);
  const percent = goal > 0 ? Math.min(100, Math.round((intake / goal) * 100)) : 0;

  return {
    userId: record.userId,
    currentWaterIntake: intake,
    dailyWaterGoal: goal,
    date: record.date,
    goalMet: record.goalMet,
    remainingMl: remaining,
    completionPercent: percent,
    currentLiters: parseFloat((intake / 1000).toFixed(2)),
    goalLiters: parseFloat((goal / 1000).toFixed(2)),
    streak: streak.currentStreak,
    longestStreak: streak.longestStreak,
    achievements: ACHIEVEMENTS.map((a) => ({
      id: a.id,
      label: a.label,
      unlocked: (streak.achievements || []).includes(a.id)
    })),
    reminder: buildReminder(intake, goal),
    weight: trainee.weight
  };
}

exports.getWaterStatus = async (req, res) => {
  try {
    const trainee = await Trainee.findById(req.user._id);
    if (!trainee) return res.status(404).json({ message: 'Trainee not found' });

    const record = await rolloverIfNeeded(req.user._id, trainee);
    const streak = await getOrCreateStreak(req.user._id);
    res.json(formatWaterPayload(record, streak, trainee));
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

exports.addWater = async (req, res) => {
  try {
    const amount = parseInt(req.body.amount, 10);
    if (!amount || amount <= 0) {
      return res.status(400).json({ message: 'Invalid water amount' });
    }

    const trainee = await Trainee.findById(req.user._id);
    const record = await rolloverIfNeeded(req.user._id, trainee);
    record.currentWaterIntake += amount;
    if (record.currentWaterIntake >= record.dailyWaterGoal) {
      record.goalMet = true;
    }
    record.updatedAt = new Date();
    await record.save();

    await WaterLog.create({
      trainee: req.user._id,
      date: record.date,
      amount
    });

    const streak = await getOrCreateStreak(req.user._id);
    if (record.goalMet && streak.totalGoalDays === 0 && !streak.achievements.includes('hydration_beginner')) {
      streak.totalGoalDays = 1;
      unlockAchievements(streak);
      await streak.save();
    }

    res.json(formatWaterPayload(record, streak, trainee));
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

exports.removeWater = async (req, res) => {
  try {
    const amount = parseInt(req.body.amount, 10) || 250;
    const trainee = await Trainee.findById(req.user._id);
    const record = await rolloverIfNeeded(req.user._id, trainee);
    record.currentWaterIntake = Math.max(0, record.currentWaterIntake - amount);
    record.goalMet = record.currentWaterIntake >= record.dailyWaterGoal;
    record.updatedAt = new Date();
    await record.save();

    const streak = await getOrCreateStreak(req.user._id);
    res.json(formatWaterPayload(record, streak, trainee));
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

exports.getWaterHistory = async (req, res) => {
  try {
    const days = Math.min(30, Math.max(7, parseInt(req.query.days, 10) || 7));
    const trainee = await Trainee.findById(req.user._id);
    const goal = calculateWaterGoalMl(trainee);

    const records = await DailyWaterIntake.find({ userId: req.user._id })
      .sort({ date: -1 })
      .limit(days);

    const history = records.reverse().map((r) => ({
      date: r.date,
      intakeMl: r.currentWaterIntake,
      goalMl: r.dailyWaterGoal || goal,
      goalMet: r.goalMet,
      liters: parseFloat((r.currentWaterIntake / 1000).toFixed(2))
    }));

    const intakes = history.map((h) => h.intakeMl);
    const averageIntake = intakes.length
      ? Math.round(intakes.reduce((a, b) => a + b, 0) / intakes.length)
      : 0;
    const bestDay = history.reduce(
      (best, h) => (h.intakeMl > (best?.intakeMl || 0) ? h : best),
      null
    );

    res.json({
      days,
      history,
      averageIntakeMl: averageIntake,
      averageLiters: parseFloat((averageIntake / 1000).toFixed(2)),
      bestDay: bestDay
        ? { date: bestDay.date, intakeMl: bestDay.intakeMl, liters: bestDay.liters }
        : null,
      dailyWaterGoal: goal
    });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

exports.getWaterForDashboard = async (userId, trainee) => {
  const record = await rolloverIfNeeded(userId, trainee);
  const streak = await getOrCreateStreak(userId);
  return formatWaterPayload(record, streak, trainee);
};
