const Trainer = require('../models/Trainer');

// @desc    Get all pending trainers
// @route   GET /api/admin/trainers/pending
exports.getPendingTrainers = async (req, res) => {
  try {
    const trainers = await Trainer.find({ status: 'Pending' });
    res.json(trainers);
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};

// @desc    Verify trainer (Approve/Reject)
// @route   PATCH /api/admin/trainers/:id/verify
exports.verifyTrainer = async (req, res) => {
  try {
    const { status } = req.body;
    if (!['Approved', 'Rejected'].includes(status)) {
      return res.status(400).json({ message: 'Invalid status' });
    }

    const trainer = await Trainer.findByIdAndUpdate(
      req.params.id,
      { status },
      { new: true }
    );

    if (!trainer) {
      return res.status(404).json({ message: 'Trainer not found' });
    }

    res.json({ message: `Trainer ${status.toLowerCase()} successfully`, trainer });
  } catch (error) {
    res.status(500).json({ message: error.message });
  }
};
