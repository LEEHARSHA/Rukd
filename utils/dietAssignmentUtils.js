const getSupplementsFromAssignment = (assignment) => {
  if (!assignment) return [];

  const fromDiet = Array.isArray(assignment?.diet?.supplements)
    ? assignment.diet.supplements
    : [];
  const fromRoot = Array.isArray(assignment?.supplements)
    ? assignment.supplements
    : [];

  return fromDiet.length > 0 ? fromDiet : fromRoot;
};

const buildTraineeDietResponse = (assignment, day, fallback = {}) => {
  const supplements = getSupplementsFromAssignment(assignment);

  return {
    day,
    targetCalories: assignment?.diet?.calories ?? fallback.targetCalories ?? 0,
    macros: {
      protein: assignment?.diet?.protein ?? fallback.macros?.protein ?? 0,
      carbs: assignment?.diet?.carbs ?? fallback.macros?.carbs ?? 0,
      fat: assignment?.diet?.fats ?? fallback.macros?.fat ?? 0
    },
    mealPlan: assignment?.diet?.mealPlan || fallback.mealPlan || [],
    supplements,
    notes: assignment?.diet?.notes || assignment?.diet?.coachNotes || fallback.notes || '',
    createdAt: assignment?.diet?.lastUpdated || fallback.createdAt
  };
};

module.exports = {
  getSupplementsFromAssignment,
  buildTraineeDietResponse
};
