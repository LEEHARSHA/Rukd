import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView, TextInput, Alert, ActivityIndicator } from 'react-native';
import { ChevronLeft, Dumbbell, Utensils, Target, Pill, Save, Plus, Trash2 } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import axios from 'axios';

const API_URL = 'http://localhost:5000/api';

const GOALS = ['BULKING', 'CUTTING', 'FAT_LOSS', 'BODY_RECOMPOSITION'];

const TraineeDetailScreen = ({ navigation, route }) => {
  const { traineeId } = route.params;
  const { token } = useAuthStore();

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [trainee, setTrainee] = useState(null);
  const [assignment, setAssignment] = useState(null);

  const [selectedTab, setSelectedTab] = useState('workout');

  const [goal, setGoal] = useState('FAT_LOSS');
  const [workoutPlan, setWorkoutPlan] = useState([]);
  const [dietCalories, setDietCalories] = useState('');
  const [dietProtein, setDietProtein] = useState('');
  const [dietCarbs, setDietCarbs] = useState('');
  const [dietFats, setDietFats] = useState('');
  const [dietNotes, setDietNotes] = useState('');
  const [supplements, setSupplements] = useState([]);

  const loadAssignment = async () => {
    setLoading(true);
    try {
      const res = await axios.get(`${API_URL}/trainer/assignment/${traineeId}`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setTrainee(res.data.trainee);
      const assign = res.data.assignment;
      setAssignment(assign);

      if (assign) {
        setGoal(assign.goal || 'FAT_LOSS');
        setWorkoutPlan(assign.workoutPlan || []);

        if (assign.diet) {
          setDietCalories(assign.diet.calories?.toString() || '');
          setDietProtein(assign.diet.protein?.toString() || '');
          setDietCarbs(assign.diet.carbs?.toString() || '');
          setDietFats(assign.diet.fats?.toString() || '');
          setDietNotes(assign.diet.coachNotes || '');
        }
        setSupplements(assign.supplements || []);
      } else {
        setGoal(res.data.trainee.fitnessGoal || 'FAT_LOSS');
      }
    } catch (err) {
      Alert.alert('Error', 'Failed to load trainee data');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAssignment();
  }, [traineeId]);

  const handleSaveGoal = async () => {
    setSaving(true);
    try {
      await axios.post(`${API_URL}/trainer/assignment/goal`, { traineeId, goal }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      console.log(`[GOAL SAVE] Saved goal=${goal} for traineeId=${traineeId}`);
      Alert.alert('Success', 'Goal updated successfully');
    } catch (err) {
      Alert.alert('Error', 'Failed to save goal');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveWorkout = async () => {
    setSaving(true);
    try {
      await axios.post(`${API_URL}/trainer/assignment/workout`, { traineeId, workoutPlan }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      console.log(`[WORKOUT SAVE] Saved workout for traineeId=${traineeId}`);
      Alert.alert('Success', 'Workout plan saved permanently');
    } catch (err) {
      Alert.alert('Error', 'Failed to save workout');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveDiet = async () => {
    setSaving(true);
    try {
      const diet = {
        calories: parseInt(dietCalories) || 0,
        protein: parseInt(dietProtein) || 0,
        carbs: parseInt(dietCarbs) || 0,
        fats: parseInt(dietFats) || 0,
        coachNotes: dietNotes
      };
      await axios.post(`${API_URL}/trainer/assignment/diet`, { traineeId, diet }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      console.log(`[DIET SAVE] Saved diet for traineeId=${traineeId}`);
      Alert.alert('Success', 'Diet saved permanently');
    } catch (err) {
      Alert.alert('Error', 'Failed to save diet');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveSupplements = async () => {
    setSaving(true);
    try {
      await axios.post(`${API_URL}/trainer/assignment/supplements`, { traineeId, supplements }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      console.log(`[SUPPLEMENT SAVE] Saved supplements for traineeId=${traineeId}`);
      Alert.alert('Success', 'Supplements saved permanently');
    } catch (err) {
      Alert.alert('Error', 'Failed to save supplements');
    } finally {
      setSaving(false);
    }
  };

  const addSupplement = () => {
    setSupplements([...supplements, { name: '', dosage: '', timing: '', instructions: '' }]);
  };

  const updateSupplement = (index, field, value) => {
    const updated = [...supplements];
    updated[index] = { ...updated[index], [field]: value };
    setSupplements(updated);
  };

  const removeSupplement = (index) => {
    setSupplements(supplements.filter((_, i) => i !== index));
  };

  const addWorkoutDay = () => {
    setWorkoutPlan([...workoutPlan, { day: 'Monday', exercises: [], notes: '' }]);
  };

  const updateWorkoutDay = (index, field, value) => {
    const updated = [...workoutPlan];
    updated[index] = { ...updated[index], [field]: value };
    setWorkoutPlan(updated);
  };

  const addExercise = (dayIndex) => {
    const updated = [...workoutPlan];
    updated[dayIndex].exercises.push({ name: '', sets: 3, reps: '10', rest: '60s', notes: '' });
    setWorkoutPlan(updated);
  };

  const updateExercise = (dayIndex, exIndex, field, value) => {
    const updated = [...workoutPlan];
    updated[dayIndex].exercises[exIndex][field] = value;
    setWorkoutPlan(updated);
  };

  const removeExercise = (dayIndex, exIndex) => {
    const updated = [...workoutPlan];
    updated[dayIndex].exercises = updated[dayIndex].exercises.filter((_, i) => i !== exIndex);
    setWorkoutPlan(updated);
  };

  if (loading) {
    return (
      <SafeAreaView className="flex-1 bg-black justify-center items-center">
        <ActivityIndicator color="#39FF14" size="large" />
      </SafeAreaView>
    );
  }

  const Tabs = () => (
    <View className="flex-row bg-secondary rounded-2xl p-1 mb-6 border border-gray-800">
      {[
        { key: 'workout', label: 'Workout', icon: Dumbbell },
        { key: 'diet', label: 'Diet', icon: Utensils },
        { key: 'supplements', label: 'Supplements', icon: Pill },
        { key: 'goal', label: 'Goal', icon: Target }
      ].map((tab) => (
        <TouchableOpacity
          key={tab.key}
          onPress={() => setSelectedTab(tab.key)}
          className={`flex-1 py-3 rounded-xl items-center flex-row justify-center ${selectedTab === tab.key ? 'bg-primary' : ''}`}
        >
          <tab.icon color={selectedTab === tab.key ? 'black' : '#666'} size={14} />
          <Text className={`font-bold text-xs ml-1 ${selectedTab === tab.key ? 'text-black' : 'text-muted'}`}>{tab.label}</Text>
        </TouchableOpacity>
      ))}
    </View>
  );

  const renderGoalTab = () => (
    <View>
      <Text className="text-white text-xl font-black mb-4">Current Goal</Text>
      <View className="bg-secondary p-5 rounded-3xl border border-gray-800 mb-6">
        <Text className="text-muted text-xs font-bold uppercase tracking-wider mb-4">Select Fitness Goal</Text>
        <View className="flex-row flex-wrap">
          {GOALS.map((g) => (
            <TouchableOpacity
              key={g}
              onPress={() => setGoal(g)}
              className={`mr-3 mb-3 px-5 py-3 rounded-2xl border ${goal === g ? 'bg-primary border-primary' : 'bg-black/40 border-gray-800'}`}
            >
              <Text className={`font-bold text-sm ${goal === g ? 'text-black' : 'text-white'}`}>
                {g.replace(/_/g, ' ')}
              </Text>
            </TouchableOpacity>
          ))}
        </View>
        <TouchableOpacity
          onPress={handleSaveGoal}
          disabled={saving}
          className="bg-primary p-4 rounded-2xl items-center mt-4 flex-row justify-center"
        >
          {saving ? <ActivityIndicator color="black" size="small" /> : <><Save color="black" size={18} /><Text className="text-black font-bold text-sm ml-2 uppercase">Save Goal</Text></>}
        </TouchableOpacity>
      </View>
      <View className="bg-secondary/40 p-5 rounded-3xl border border-primary/20">
        <Text className="text-primary font-bold text-xs uppercase tracking-wider">Goal Influence</Text>
        <Text className="text-white text-sm mt-2">
          This goal will affect recipe recommendations, calorie targets, macro display, and dashboard labels.
        </Text>
      </View>
    </View>
  );

  const renderWorkoutTab = () => (
    <View>
      <View className="flex-row justify-between items-center mb-4">
        <Text className="text-white text-xl font-black">Workout Plan</Text>
        <TouchableOpacity onPress={addWorkoutDay} className="bg-primary px-4 py-2 rounded-xl flex-row items-center">
          <Plus color="black" size={16} />
          <Text className="text-black font-bold text-xs ml-1 uppercase">Add Day</Text>
        </TouchableOpacity>
      </View>

      {workoutPlan.map((day, dIdx) => (
        <View key={dIdx} className="bg-secondary p-5 rounded-3xl mb-4 border border-gray-800">
          <View className="flex-row justify-between items-center mb-4">
            <TextInput
              className="text-white font-black text-lg bg-black/40 px-4 py-2 rounded-xl border border-gray-800 flex-1 mr-3"
              value={day.day}
              onChangeText={(v) => updateWorkoutDay(dIdx, 'day', v)}
              placeholder="Day (e.g. Monday)"
              placeholderTextColor="#666"
            />
            <TouchableOpacity onPress={() => {
              setWorkoutPlan(workoutPlan.filter((_, i) => i !== dIdx));
            }} className="bg-red-900/30 p-2 rounded-xl border border-red-900/40">
              <Trash2 color="#FF4500" size={16} />
            </TouchableOpacity>
          </View>

          {day.exercises.map((ex, eIdx) => (
            <View key={eIdx} className="bg-black/30 p-4 rounded-2xl mb-3 border border-gray-900">
              <View className="flex-row justify-between items-center mb-2">
                <TextInput
                  className="text-white font-bold text-sm bg-black/40 px-3 py-2 rounded-xl border border-gray-800 flex-1 mr-2"
                  value={ex.name}
                  onChangeText={(v) => updateExercise(dIdx, eIdx, 'name', v)}
                  placeholder="Exercise name"
                  placeholderTextColor="#666"
                />
                <TouchableOpacity onPress={() => removeExercise(dIdx, eIdx)} className="p-1">
                  <Trash2 color="#FF4500" size={14} />
                </TouchableOpacity>
              </View>
              <View className="flex-row">
                <View className="flex-1 mr-2">
                  <Text className="text-muted text-[10px] font-bold uppercase mb-1">Sets</Text>
                  <TextInput
                    className="text-white bg-black/40 px-3 py-2 rounded-xl border border-gray-800 text-sm"
                    keyboardType="numeric"
                    value={ex.sets?.toString() || ''}
                    onChangeText={(v) => updateExercise(dIdx, eIdx, 'sets', parseInt(v) || 0)}
                    placeholder="3"
                    placeholderTextColor="#666"
                  />
                </View>
                <View className="flex-1 mr-2">
                  <Text className="text-muted text-[10px] font-bold uppercase mb-1">Reps</Text>
                  <TextInput
                    className="text-white bg-black/40 px-3 py-2 rounded-xl border border-gray-800 text-sm"
                    value={ex.reps || ''}
                    onChangeText={(v) => updateExercise(dIdx, eIdx, 'reps', v)}
                    placeholder="10-12"
                    placeholderTextColor="#666"
                  />
                </View>
                <View className="flex-1">
                  <Text className="text-muted text-[10px] font-bold uppercase mb-1">Rest</Text>
                  <TextInput
                    className="text-white bg-black/40 px-3 py-2 rounded-xl border border-gray-800 text-sm"
                    value={ex.rest || ''}
                    onChangeText={(v) => updateExercise(dIdx, eIdx, 'rest', v)}
                    placeholder="60s"
                    placeholderTextColor="#666"
                  />
                </View>
              </View>
              <TextInput
                className="text-white bg-black/40 px-3 py-2 rounded-xl border border-gray-800 text-sm mt-2"
                value={ex.notes || ''}
                onChangeText={(v) => updateExercise(dIdx, eIdx, 'notes', v)}
                placeholder="Notes (optional)"
                placeholderTextColor="#666"
              />
            </View>
          ))}

          <TouchableOpacity
            onPress={() => addExercise(dIdx)}
            className="border border-dashed border-gray-700 p-3 rounded-2xl items-center mt-2"
          >
            <Text className="text-muted text-xs font-bold uppercase">+ Add Exercise</Text>
          </TouchableOpacity>

          <TextInput
            className="text-white bg-black/40 px-4 py-3 rounded-2xl border border-gray-800 text-sm mt-3"
            value={day.notes || ''}
            onChangeText={(v) => updateWorkoutDay(dIdx, 'notes', v)}
            placeholder="Day notes (optional)"
            placeholderTextColor="#666"
            multiline
          />
        </View>
      ))}

      {workoutPlan.length === 0 && (
        <View className="bg-secondary p-8 rounded-3xl border border-gray-800 items-center mb-4">
          <Dumbbell color="#39FF14" size={36} opacity={0.5} />
          <Text className="text-white font-bold mt-3">No workout plan yet</Text>
          <Text className="text-muted text-xs mt-1 text-center">Add days and exercises above</Text>
        </View>
      )}

      <TouchableOpacity
        onPress={handleSaveWorkout}
        disabled={saving}
        className="bg-primary p-4 rounded-2xl items-center mb-6 flex-row justify-center"
      >
        {saving ? <ActivityIndicator color="black" size="small" /> : <><Save color="black" size={18} /><Text className="text-black font-bold text-sm ml-2 uppercase">Save Workout Plan</Text></>}
      </TouchableOpacity>
    </View>
  );

  const renderDietTab = () => (
    <View>
      <Text className="text-white text-xl font-black mb-4">Diet Plan</Text>

      <View className="bg-secondary p-5 rounded-3xl border border-gray-800 mb-6">
        <Text className="text-muted text-xs font-bold uppercase tracking-wider mb-4">Macros & Calories</Text>

        <View className="flex-row flex-wrap justify-between mb-4">
          {[
            { label: 'Calories', value: dietCalories, set: setDietCalories, color: '#FF4500' },
            { label: 'Protein (g)', value: dietProtein, set: setDietProtein, color: '#39FF14' },
            { label: 'Carbs (g)', value: dietCarbs, set: setDietCarbs, color: '#FFD700' },
            { label: 'Fats (g)', value: dietFats, set: setDietFats, color: '#00BFFF' }
          ].map((field) => (
            <View key={field.label} className="w-[48%] mb-3">
              <Text className="text-muted text-[10px] font-bold uppercase mb-1">{field.label}</Text>
              <View className="bg-black/40 border border-gray-800 rounded-2xl px-4" style={{ borderLeftColor: field.color, borderLeftWidth: 3 }}>
                <TextInput
                  className="text-white text-lg font-black p-3"
                  keyboardType="numeric"
                  value={field.value}
                  onChangeText={field.set}
                  placeholder="0"
                  placeholderTextColor="#444"
                />
              </View>
            </View>
          ))}
        </View>

        <Text className="text-muted text-xs font-bold uppercase tracking-wider mb-2 mt-2">Coach Notes</Text>
        <TextInput
          className="text-white bg-black/40 border border-gray-800 rounded-2xl p-4 text-sm min-h-[100px]"
          value={dietNotes}
          onChangeText={setDietNotes}
          placeholder="Add meal notes, instructions, tips..."
          placeholderTextColor="#666"
          multiline
          textAlignVertical="top"
        />

        <TouchableOpacity
          onPress={handleSaveDiet}
          disabled={saving}
          className="bg-primary p-4 rounded-2xl items-center mt-6 flex-row justify-center"
        >
          {saving ? <ActivityIndicator color="black" size="small" /> : <><Save color="black" size={18} /><Text className="text-black font-bold text-sm ml-2 uppercase">Save Diet</Text></>}
        </TouchableOpacity>
      </View>

      {assignment?.diet?.lastUpdated && (
        <View className="bg-secondary/40 p-4 rounded-2xl border border-gray-800">
          <Text className="text-muted text-xs">Last Updated: {new Date(assignment.diet.lastUpdated).toLocaleDateString()}</Text>
        </View>
      )}
    </View>
  );

  const renderSupplementsTab = () => (
    <View>
      <View className="flex-row justify-between items-center mb-4">
        <Text className="text-white text-xl font-black">Supplements</Text>
        <TouchableOpacity onPress={addSupplement} className="bg-primary px-4 py-2 rounded-xl flex-row items-center">
          <Plus color="black" size={16} />
          <Text className="text-black font-bold text-xs ml-1 uppercase">Add</Text>
        </TouchableOpacity>
      </View>

      {supplements.map((sup, idx) => (
        <View key={idx} className="bg-secondary p-5 rounded-3xl mb-4 border border-gray-800">
          <View className="flex-row justify-between items-center mb-3">
            <Text className="text-primary font-bold text-xs uppercase tracking-wider">Supplement #{idx + 1}</Text>
            <TouchableOpacity onPress={() => removeSupplement(idx)} className="bg-red-900/30 p-2 rounded-xl border border-red-900/40">
              <Trash2 color="#FF4500" size={14} />
            </TouchableOpacity>
          </View>
          <TextInput
            className="text-white bg-black/40 px-4 py-3 rounded-2xl border border-gray-800 text-sm mb-3 font-bold"
            value={sup.name}
            onChangeText={(v) => updateSupplement(idx, 'name', v)}
            placeholder="Supplement name"
            placeholderTextColor="#666"
          />
          <View className="flex-row">
            <View className="flex-1 mr-2">
              <Text className="text-muted text-[10px] font-bold uppercase mb-1">Dosage</Text>
              <TextInput
                className="text-white bg-black/40 px-4 py-3 rounded-2xl border border-gray-800 text-sm"
                value={sup.dosage}
                onChangeText={(v) => updateSupplement(idx, 'dosage', v)}
                placeholder="e.g. 5g"
                placeholderTextColor="#666"
              />
            </View>
            <View className="flex-1 ml-2">
              <Text className="text-muted text-[10px] font-bold uppercase mb-1">Timing</Text>
              <TextInput
                className="text-white bg-black/40 px-4 py-3 rounded-2xl border border-gray-800 text-sm"
                value={sup.timing}
                onChangeText={(v) => updateSupplement(idx, 'timing', v)}
                placeholder="e.g. Morning"
                placeholderTextColor="#666"
              />
            </View>
          </View>
          <TextInput
            className="text-white bg-black/40 px-4 py-3 rounded-2xl border border-gray-800 text-sm mt-3"
            value={sup.instructions}
            onChangeText={(v) => updateSupplement(idx, 'instructions', v)}
            placeholder="Instructions (optional)"
            placeholderTextColor="#666"
          />
        </View>
      ))}

      {supplements.length === 0 && (
        <View className="bg-secondary p-8 rounded-3xl border border-gray-800 items-center mb-4">
          <Pill color="#39FF14" size={36} opacity={0.5} />
          <Text className="text-white font-bold mt-3">No supplements added</Text>
          <Text className="text-muted text-xs mt-1 text-center">Click + Add to assign supplements</Text>
        </View>
      )}

      <TouchableOpacity
        onPress={handleSaveSupplements}
        disabled={saving}
        className="bg-primary p-4 rounded-2xl items-center mb-6 flex-row justify-center"
      >
        {saving ? <ActivityIndicator color="black" size="small" /> : <><Save color="black" size={18} /><Text className="text-black font-bold text-sm ml-2 uppercase">Save Supplements</Text></>}
      </TouchableOpacity>
    </View>
  );

  return (
    <SafeAreaView className="flex-1 bg-black">
      <View className="flex-row justify-between items-center p-4 border-b border-gray-900 pt-6">
        <TouchableOpacity onPress={() => navigation.goBack()} className="bg-secondary p-3 rounded-full">
          <ChevronLeft color="white" size={20} />
        </TouchableOpacity>
        <View className="flex-1 ml-4">
          <Text className="text-white text-lg font-black">{trainee?.name || 'Trainee'}</Text>
          <Text className="text-muted text-xs">{trainee?.fitnessGoal?.replace(/_/g, ' ') || 'No goal set'}</Text>
        </View>
      </View>

      <ScrollView className="p-4">
        <Tabs />

        {selectedTab === 'workout' && renderWorkoutTab()}
        {selectedTab === 'diet' && renderDietTab()}
        {selectedTab === 'supplements' && renderSupplementsTab()}
        {selectedTab === 'goal' && renderGoalTab()}

        <View className="h-10" />
      </ScrollView>
    </SafeAreaView>
  );
};

export default TraineeDetailScreen;
