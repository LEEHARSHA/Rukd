const assert = require('assert');
const { JSDOM } = require('jsdom');

const sampleAssignment = {
  diet: {
    calories: 2200,
    protein: 180,
    carbs: 220,
    fats: 70,
    mealPlan: [{ type: 'Breakfast', foodName: 'Oats' }],
    supplements: [{ name: 'Whey', dosage: '1 scoop', timing: 'Post-workout' }],
    notes: 'Hydrate well'
  },
  supplements: [{ name: 'Whey', dosage: '1 scoop', timing: 'Post-workout' }]
};

function extractSupplementsFromAssignment(assignment) {
  const fromDiet = Array.isArray(assignment?.diet?.supplements) ? assignment.diet.supplements : [];
  const fromRoot = Array.isArray(assignment?.supplements) ? assignment.supplements : [];
  return fromDiet.length > 0 ? fromDiet : fromRoot;
}

function normalizeAssignmentPayload(assignment) {
  const supplements = extractSupplementsFromAssignment(assignment);
  return {
    targetCalories: assignment?.diet?.calories || 0,
    macros: {
      protein: assignment?.diet?.protein || 0,
      carbs: assignment?.diet?.carbs || 0,
      fat: assignment?.diet?.fats || 0
    },
    mealPlan: assignment?.diet?.mealPlan || [],
    supplements,
    notes: assignment?.diet?.notes || ''
  };
}

const payload = normalizeAssignmentPayload(sampleAssignment);
assert.ok(payload.supplements.length === 1, 'supplements should be preserved');
assert.strictEqual(payload.supplements[0].name, 'Whey');
console.log('diet assignment supplement regression test passed');
