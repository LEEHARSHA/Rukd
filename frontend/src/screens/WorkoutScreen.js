import React, { useEffect, useState, useRef, useCallback } from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView, TextInput, Alert, ActivityIndicator } from 'react-native';
import { ChevronLeft, Play, Pause, CheckCircle2, Dumbbell, Clock, ChevronRight, BarChart3, Flame } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import axios from 'axios';

const DAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

const WorkoutScreen = ({ navigation, route }) => {
  const { token } = useAuthStore();
  const [loading, setLoading] = useState(true);
  const [workoutData, setWorkoutData] = useState(null);
  const [analytics, setAnalytics] = useState(null);
  const [cardio, setCardio] = useState(null);

  const currentDayName = new Date().toLocaleDateString('en-US', { weekday: 'long' });
  const [selectedDay, setSelectedDay] = useState(DAYS.includes(currentDayName) ? currentDayName : 'Monday');

  const [isTraining, setIsTraining] = useState(false);
  const [isPaused, setIsPaused] = useState(false);
  const [duration, setDuration] = useState(0);
  const timerRef = useRef(null);

  const [loggedExercises, setLoggedExercises] = useState({});
  const [timerSeconds, setTimerSeconds] = useState(0);
  const [activeTimerSeconds, setActiveTimerSeconds] = useState(0);
  const countdownRef = useRef(null);

  const API_URL = 'http://localhost:5000/api';

  const fetchWorkoutPlan = useCallback(async () => {
    setLoading(true);
    try {
      const [dashRes, analyticsRes] = await Promise.all([
        axios.get(`${API_URL}/trainee/workout/dashboard`, { headers: { Authorization: `Bearer ${token}` } }),
        axios.get(`${API_URL}/trainee/workout/analytics`, { headers: { Authorization: `Bearer ${token}` } })
      ]);

      if (dashRes.data?.plan) {
        setWorkoutData(dashRes.data.plan);
        setCardio(dashRes.data.cardio);
        initializeForm(dashRes.data.plan);
      }
      if (analyticsRes.data) setAnalytics(analyticsRes.data);
    } catch (error) {
      console.error('Error fetching workout plan:', error);
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    fetchWorkoutPlan();
    return () => {
      clearInterval(timerRef.current);
      clearInterval(countdownRef.current);
    };
  }, [fetchWorkoutPlan]);

  useEffect(() => {
    if (route.params?.startRestTimer) {
      startRestTimer(route.params.startRestTimer);
      navigation.setParams({ startRestTimer: undefined });
    }
  }, [route.params?.startRestTimer]);

  const initializeForm = (plan) => {
    const tempForm = {};
    DAYS.forEach(day => {
      const dayData = plan.weeklyWorkoutPlan?.[day];
      if (dayData?.exercises) {
        dayData.exercises.forEach(ex => {
          const defaultReps = ex.reps.includes('-') ? parseInt(ex.reps.split('-')[0]) : parseInt(ex.reps) || 8;
          tempForm[ex.exerciseName] = ex.setsLogged?.length > 0 && ex.completed
            ? ex.setsLogged
            : Array(ex.sets).fill(null).map(() => ({ repsCompleted: defaultReps, weightUsed: ex.weight || 0 }));
        });
      }
    });
    setLoggedExercises(tempForm);
  };

  const handleStartWorkout = () => {
    setIsTraining(true);
    setIsPaused(false);
    timerRef.current = setInterval(() => setDuration(prev => prev + 1), 1000);
  };

  const handlePauseWorkout = () => {
    setIsPaused(true);
    clearInterval(timerRef.current);
  };

  const handleResumeWorkout = () => {
    setIsPaused(false);
    timerRef.current = setInterval(() => setDuration(prev => prev + 1), 1000);
  };

  const estimateCalories = (mins) => Math.round(mins * 7);

  const handleFinishWorkout = async () => {
    clearInterval(timerRef.current);
    setIsTraining(false);

    const todayWorkout = workoutData.weeklyWorkoutPlan[selectedDay];
    const exercisesPayload = (todayWorkout?.exercises || []).map(ex => ({
      exerciseName: ex.exerciseName,
      sets: loggedExercises[ex.exerciseName] || []
    }));

    const durationMins = Math.max(Math.round(duration / 60), 1);

    try {
      const response = await axios.post(`${API_URL}/trainee/workout/log-session`, {
        dayName: selectedDay,
        duration: durationMins,
        caloriesBurned: estimateCalories(durationMins),
        exercisesLogged: exercisesPayload
      }, { headers: { Authorization: `Bearer ${token}` } });

      if (response.data) {
        Alert.alert(
          'Workout Accomplished!',
          `Session complete in ${durationMins} min. Volume: ${response.data.volumeLogged.toLocaleString()} kg. Progressive overload applied where targets were met.`,
          [{ text: 'AWESOME', onPress: () => { fetchWorkoutPlan(); setDuration(0); } }]
        );
      }
    } catch (error) {
      Alert.alert('Error', 'Failed to log workout session.');
    }
  };

  const handleFormChange = (exName, setIndex, field, value) => {
    const numericVal = parseFloat(value) || 0;
    setLoggedExercises(prev => {
      const updatedList = [...(prev[exName] || [])];
      updatedList[setIndex] = { ...updatedList[setIndex], [field]: numericVal };
      return { ...prev, [exName]: updatedList };
    });
  };

  const startRestTimer = (seconds) => {
    clearInterval(countdownRef.current);
    setTimerSeconds(seconds);
    setActiveTimerSeconds(seconds);
    countdownRef.current = setInterval(() => {
      setActiveTimerSeconds(prev => {
        if (prev <= 1) {
          clearInterval(countdownRef.current);
          setTimerSeconds(0);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
  };

  const parseRestSeconds = (restTime) => {
    if (!restTime) return 90;
    const match = String(restTime).match(/(\d+)/);
    return match ? parseInt(match[1]) : 90;
  };

  const formatTimer = (seconds) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}:${secs < 10 ? '0' : ''}${secs}`;
  };

  const currentWorkoutDay = workoutData?.weeklyWorkoutPlan?.[selectedDay];
  const isRestDay = !currentWorkoutDay?.exercises?.length;

  return (
    <SafeAreaView className="flex-1 bg-black">
      <View className="flex-row justify-between items-center p-4 border-b border-gray-900 pt-6">
        <TouchableOpacity onPress={() => navigation.goBack()} className="bg-secondary p-3 rounded-full">
          <ChevronLeft color="white" size={20} />
        </TouchableOpacity>
        <Text className="text-white text-xl font-black">AI Training Plan</Text>
        <View className="w-10 h-10" />
      </View>

      {/* Day Selector */}
      <View className="py-4 bg-secondary/20 border-b border-gray-900">
        <ScrollView horizontal showsHorizontalScrollIndicator={false} className="px-4">
          {DAYS.map((day) => {
            const isSelected = selectedDay === day;
            const isCompleted = workoutData?.weeklyWorkoutPlan?.[day]?.completed;
            const isToday = currentDayName === day;
            const dayPlan = workoutData?.weeklyWorkoutPlan?.[day];

            return (
              <TouchableOpacity
                key={day}
                onPress={() => setSelectedDay(day)}
                className={`mr-3 px-5 py-3.5 rounded-2xl items-center border ${
                  isSelected ? 'bg-primary border-primary' : 'bg-secondary border-gray-800'
                }`}
              >
                <Text className={`font-bold text-xs uppercase tracking-wider ${isSelected ? 'text-black' : 'text-white'}`}>
                  {day.slice(0, 3)}
                </Text>
                {isCompleted ? (
                  <CheckCircle2 color={isSelected ? 'black' : '#39FF14'} size={12} />
                ) : isToday ? (
                  <View className={`w-1.5 h-1.5 rounded-full mt-1 ${isSelected ? 'bg-black' : 'bg-primary'}`} />
                ) : (
                  <Text className={`text-[8px] mt-0.5 ${isSelected ? 'text-black/60' : 'text-muted'}`}>
                    {dayPlan?.workoutType?.slice(0, 4) || '—'}
                  </Text>
                )}
              </TouchableOpacity>
            );
          })}
        </ScrollView>
      </View>

      {loading ? (
        <ActivityIndicator color="#39FF14" size="large" className="flex-1 justify-center" />
      ) : (
        <ScrollView className="p-4 mb-20">
          {/* Day Header */}
          <View className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800">
            <Text className="text-primary font-bold text-xs uppercase tracking-widest">{selectedDay} Focus</Text>
            <Text className="text-white text-2xl font-black mt-1">{currentWorkoutDay?.workoutType}</Text>
            <Text className="text-muted text-sm mt-1">
              {currentWorkoutDay?.muscleGroup ? `Targets: ${currentWorkoutDay.muscleGroup}` : 'Rest & Recovery'}
            </Text>
            {currentWorkoutDay?.estimatedDuration > 0 && (
              <Text className="text-primary text-xs font-bold mt-2">
                Est. Duration: ~{currentWorkoutDay.estimatedDuration} min
              </Text>
            )}

            {!isRestDay && (
              <View className="mt-4 border-t border-gray-800 pt-4 flex-row justify-between items-center">
                {!isTraining ? (
                  <TouchableOpacity
                    onPress={handleStartWorkout}
                    disabled={currentWorkoutDay?.completed}
                    className={`flex-row items-center px-5 py-3.5 rounded-xl ${currentWorkoutDay?.completed ? 'bg-gray-800' : 'bg-primary'}`}
                  >
                    <Play color={currentWorkoutDay?.completed ? '#666' : 'black'} size={16} />
                    <Text className={`font-bold text-xs uppercase ml-2 ${currentWorkoutDay?.completed ? 'text-muted' : 'text-black'}`}>
                      {currentWorkoutDay?.completed ? 'Session Logged' : 'Start Workout'}
                    </Text>
                  </TouchableOpacity>
                ) : (
                  <View className="flex-row items-center">
                    {isPaused ? (
                      <TouchableOpacity onPress={handleResumeWorkout} className="bg-primary px-4 py-3 rounded-xl mr-2">
                        <Play color="black" size={14} />
                      </TouchableOpacity>
                    ) : (
                      <TouchableOpacity onPress={handlePauseWorkout} className="bg-gray-800 px-4 py-3 rounded-xl border border-gray-700 mr-2">
                        <Pause color="white" size={14} />
                      </TouchableOpacity>
                    )}
                    <TouchableOpacity onPress={handleFinishWorkout} className="bg-primary px-4 py-3 rounded-xl">
                      <Text className="text-black font-bold text-xs uppercase">Finish</Text>
                    </TouchableOpacity>
                  </View>
                )}
                <View className="flex-row items-center bg-black/40 px-4 py-3 rounded-xl border border-gray-900">
                  <Clock color="#39FF14" size={14} />
                  <Text className="text-white font-bold text-xs ml-1.5">{formatTimer(duration)}</Text>
                </View>
              </View>
            )}
          </View>

          {/* Rest Timer HUD */}
          {timerSeconds > 0 && (
            <View className="bg-[#39FF14]/5 p-4 rounded-2xl mb-6 border border-[#39FF14]/30 flex-row justify-between items-center">
              <View className="flex-row items-center">
                <Clock color="#39FF14" size={20} />
                <Text className="text-white font-bold text-sm ml-2">
                  Rest: <Text className="text-primary">{formatTimer(activeTimerSeconds)}</Text>
                </Text>
              </View>
              <TouchableOpacity onPress={() => { clearInterval(countdownRef.current); setTimerSeconds(0); }} className="bg-red-900/20 border border-red-900/40 px-3 py-1.5 rounded-lg">
                <Text className="text-red-500 font-bold text-xs">Skip</Text>
              </TouchableOpacity>
            </View>
          )}

          {/* Exercises */}
          {currentWorkoutDay?.exercises?.length > 0 ? (
            <View>
              <Text className="text-white text-xl font-black mb-4">Prescribed Exercises</Text>
              {currentWorkoutDay.exercises.map((ex) => {
                const formSets = loggedExercises[ex.exerciseName] || [];
                return (
                  <TouchableOpacity
                    key={ex.exerciseName}
                    activeOpacity={0.85}
                    onPress={() => navigation.navigate('ExerciseScreen', { exercise: ex })}
                    className="bg-secondary p-5 rounded-3xl mb-4 border border-gray-800"
                  >
                    <View className="flex-row justify-between items-start mb-3">
                      <View className="flex-1 mr-3">
                        <Text className="text-muted text-[10px] font-bold uppercase">{ex.muscleGroup} • {ex.exerciseType}</Text>
                        <Text className="text-white text-lg font-black mt-0.5">{ex.exerciseName}</Text>
                      </View>
                      <View className="flex-row items-center">
                        <View className="bg-primary/20 px-3 py-1.5 rounded-xl mr-2">
                          <Text className="text-primary font-bold text-xs">{ex.sets}x{ex.reps}</Text>
                        </View>
                        <ChevronRight color="#39FF14" size={16} />
                      </View>
                    </View>

                    <Text className="text-muted text-xs mb-4 leading-relaxed" numberOfLines={2}>{ex.instructions}</Text>

                    <View className="border-t border-gray-800 pt-3">
                      <View className="flex-row justify-between items-center mb-2 px-1">
                        <Text className="text-white/60 font-bold text-[10px] uppercase w-[15%]">Set</Text>
                        <Text className="text-white/60 font-bold text-[10px] uppercase w-[35%] text-center">Weight (kg)</Text>
                        <Text className="text-white/60 font-bold text-[10px] uppercase w-[35%] text-center">Reps</Text>
                        <Text className="text-white/60 font-bold text-[10px] uppercase w-[15%] text-right">Rest</Text>
                      </View>

                      {formSets.map((set, sIdx) => (
                        <View key={sIdx} className="flex-row justify-between items-center mb-3">
                          <Text className="text-white font-bold text-xs w-[15%]">{sIdx + 1}</Text>
                          <View className="w-[35%] bg-black/40 border border-gray-800 rounded-xl px-2">
                            <TextInput
                              keyboardType="numeric"
                              className="text-white text-center font-bold p-2 text-xs"
                              placeholder={`${ex.weight}`}
                              placeholderTextColor="#333"
                              value={set.weightUsed ? `${set.weightUsed}` : ''}
                              onChangeText={(val) => handleFormChange(ex.exerciseName, sIdx, 'weightUsed', val)}
                              editable={isTraining}
                            />
                          </View>
                          <View className="w-[35%] bg-black/40 border border-gray-800 rounded-xl px-2">
                            <TextInput
                              keyboardType="numeric"
                              className="text-white text-center font-bold p-2 text-xs"
                              placeholder={`${ex.reps.includes('-') ? ex.reps.split('-')[0] : ex.reps}`}
                              placeholderTextColor="#333"
                              value={set.repsCompleted ? `${set.repsCompleted}` : ''}
                              onChangeText={(val) => handleFormChange(ex.exerciseName, sIdx, 'repsCompleted', val)}
                              editable={isTraining}
                            />
                          </View>
                          <View className="w-[15%] items-end">
                            <TouchableOpacity
                              onPress={() => startRestTimer(parseRestSeconds(ex.restTime))}
                              className="bg-primary/10 p-2 rounded-xl border border-primary/20"
                            >
                              <Clock color="#39FF14" size={12} />
                            </TouchableOpacity>
                          </View>
                        </View>
                      ))}
                    </View>

                    <View className="flex-row mt-2">
                      {[30, 60, 90, 120].map((sec) => (
                        <TouchableOpacity key={sec} onPress={() => startRestTimer(sec)} className="bg-black/30 border border-gray-800 px-3 py-2 rounded-xl mr-2">
                          <Text className="text-white text-[10px] font-bold uppercase">{sec}s</Text>
                        </TouchableOpacity>
                      ))}
                    </View>
                  </TouchableOpacity>
                );
              })}
            </View>
          ) : (
            <View className="bg-secondary p-8 rounded-3xl border border-gray-800 items-center justify-center my-6 py-10">
              <Dumbbell color="#39FF14" size={36} opacity={0.6} />
              <Text className="text-white text-lg font-black text-center mt-3">
                {currentWorkoutDay?.workoutType || 'Rest Day'}
              </Text>
              <Text className="text-muted text-center text-xs mt-1.5 px-4">
                {currentWorkoutDay?.workoutType?.includes('Cardio')
                  ? `Complete your ${cardio?.cardioType || 'cardio'} session and hit your step target.`
                  : 'No weighted lifting scheduled. Focus on recovery, steps, or light cardio.'}
              </Text>
            </View>
          )}

          {/* Weekly Analytics */}
          {analytics && (
            <View className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800">
              <View className="flex-row items-center mb-4">
                <BarChart3 color="#39FF14" size={18} />
                <Text className="text-white font-bold text-sm ml-2 uppercase tracking-wider">Weekly Analytics</Text>
              </View>
              <View className="flex-row flex-wrap justify-between">
                {[
                  { label: 'Total Workouts', value: analytics.totalWorkouts },
                  { label: 'Adherence', value: `${analytics.workoutAdherence}%` },
                  { label: 'Best Day', value: analytics.bestWorkoutDay || 'N/A' },
                  { label: 'Missed', value: analytics.missedWorkouts },
                  { label: 'Volume (kg)', value: analytics.totalVolume?.toLocaleString() || '0' }
                ].map((item) => (
                  <View key={item.label} className="w-[48%] bg-black/30 p-3 rounded-xl border border-gray-900 mb-2">
                    <Text className="text-muted text-[9px] font-bold uppercase">{item.label}</Text>
                    <Text className="text-white font-black text-lg mt-0.5">{item.value}</Text>
                  </View>
                ))}
              </View>
            </View>
          )}

          {/* Cardio Engine */}
          <View className="bg-secondary p-5 rounded-3xl mb-12 border border-gray-800">
            <View className="flex-row items-center mb-3">
              <Flame color="#39FF14" size={18} />
              <Text className="text-white font-bold text-sm ml-2">AI Cardio Schedule</Text>
            </View>
            <View className="flex-row justify-between mb-2">
              <Text className="text-white font-bold text-xs">Step Target</Text>
              <Text className="text-primary font-bold text-xs">
                {(cardio?.stepGoal || workoutData?.cardioRecommendations?.stepGoal || 10000).toLocaleString()} Steps
              </Text>
            </View>
            <View className="flex-row justify-between">
              <Text className="text-white font-bold text-xs">Cardio Split</Text>
              <Text className="text-primary font-bold text-xs">
                {cardio?.cardioType || workoutData?.cardioRecommendations?.cardioType || 'LISS'}
              </Text>
            </View>
          </View>
        </ScrollView>
      )}
    </SafeAreaView>
  );
};

export default WorkoutScreen;
