import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView, Dimensions, ActivityIndicator, Alert } from 'react-native';
import { 
  Activity, Flame, Footprints, Droplets, Dumbbell, Utensils, ChevronRight, 
  LogOut, Pill, CheckCircle2, XCircle, HelpCircle, RefreshCw, Sparkles, Award 
} from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import axios from 'axios';

const { width } = Dimensions.get('window');

const TraineeDashboard = ({ navigation }) => {
  const { user, token, logout } = useAuthStore();
  const [dashboardData, setDashboardData] = useState(null);
  
  // Dynamic Nutrition States
  const [nutritionData, setNutritionData] = useState(null);
  const [nutritionScore, setNutritionScore] = useState(0);
  const [loadingNutrition, setLoadingNutrition] = useState(false);
  const [calibrating, setCalibrating] = useState(false);

  // Dynamic Workout States
  const [workoutStats, setWorkoutStats] = useState(null);
  const [workoutAnalytics, setWorkoutAnalytics] = useState(null);
  const [loadingWorkout, setLoadingWorkout] = useState(false);

  const API_URL = 'http://localhost:5000/api'; // Replace with IP for physical devices if needed

  const handleSwitchToSelfGuided = async () => {
    try {
      const response = await axios.put(`${API_URL}/trainee/profile`, {
        trainingMode: 'SELF_GUIDED'
      }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      if (response.data) {
        Alert.alert(
          'Switched to AI Coach! 🚀',
          'You have successfully switched to Self-Guided mode. Let\'s calibrate your personalized dynamic programs!',
          [{ text: 'START ONBOARDING', onPress: () => {
            if (useAuthStore.getState().user) {
              useAuthStore.setState({
                user: { 
                  ...useAuthStore.getState().user, 
                  trainingMode: 'SELF_GUIDED', 
                  onboardingCompleted: false,
                  isOnboarded: false
                }
              });
            }
          }}]
        );
      }
    } catch (error) {
      console.error('Error switching to self-guided:', error);
      Alert.alert('Error', 'Failed to switch to AI Coach mode.');
    }
  };

  useEffect(() => {
    const fetchDashboard = async () => {
      try {
        const response = await axios.get(`${API_URL}/trainee/dashboard`, {
          headers: { Authorization: `Bearer ${token}` }
        });
        setDashboardData(response.data);
      } catch (error) {
        console.error('Error fetching dashboard:', error);
      }
    };
    
    fetchDashboard();
    fetchNutrition();
    fetchWorkout();
  }, [token]);

  const fetchNutrition = async () => {
    if (user?.trainingMode !== 'SELF_GUIDED') return;
    setLoadingNutrition(true);
    try {
      const response = await axios.get(`${API_URL}/trainee/nutrition/dashboard`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      if (response.data && response.data.isOnboarded) {
        setNutritionData(response.data.plan);
        setNutritionScore(response.data.nutritionScore);
      }
    } catch (error) {
      console.error('Error fetching nutrition dashboard:', error);
    } finally {
      setLoadingNutrition(false);
    }
  };

  const fetchWorkout = async () => {
    if (user?.trainingMode !== 'SELF_GUIDED') return;
    setLoadingWorkout(true);
    try {
      const [dashRes, analyticsRes] = await Promise.all([
        axios.get(`${API_URL}/trainee/workout/dashboard`, { headers: { Authorization: `Bearer ${token}` } }),
        axios.get(`${API_URL}/trainee/workout/analytics`, { headers: { Authorization: `Bearer ${token}` } })
      ]);
      if (dashRes.data?.isOnboarded) {
        setWorkoutStats(dashRes.data.todayStats);
      }
      if (analyticsRes.data) {
        setWorkoutAnalytics(analyticsRes.data);
      }
    } catch (error) {
      console.error('Error fetching workout dashboard:', error);
    } finally {
      setLoadingWorkout(false);
    }
  };

  const handleUpdateMealStatus = async (mealName, status) => {
    try {
      const response = await axios.put(`${API_URL}/trainee/nutrition/meal-status`, {
        mealName,
        status
      }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      if (response.data && response.data.plan) {
        setNutritionData(response.data.plan);
        setNutritionScore(response.data.nutritionScore);
      }
    } catch (error) {
      console.error('Error updating meal status:', error);
    }
  };

  const handleCalibrate = async () => {
    setCalibrating(true);
    try {
      const response = await axios.post(`${API_URL}/trainee/nutrition/weekly-adjust`, {}, {
        headers: { Authorization: `Bearer ${token}` }
      });
      if (response.data && response.data.adjusted) {
        setNutritionData(response.data.plan);
        Alert.alert('AI Calibration Complete!', response.data.message);
      } else {
        Alert.alert('AI Engine Status', response.data.message || 'No adjustment needed at this time.');
      }
    } catch (error) {
      console.error('Error calibrating nutrition:', error);
      Alert.alert('AI Calibration', 'Failed to run weight calibration check.');
    } finally {
      setCalibrating(false);
    }
  };

  const ProgressRing = ({ label, value, subValue, icon: Icon, color }) => (
    <View className="bg-secondary p-4 rounded-3xl w-[48%] mb-4 border border-gray-800">
      <View className="flex-row items-center mb-3">
        <View className={`p-2 rounded-lg bg-${color}/20 mr-2`}>
          <Icon color={color} size={18} />
        </View>
        <Text className="text-muted text-xs font-bold uppercase tracking-tighter">{label}</Text>
      </View>
      <Text className="text-white text-2xl font-bold">{value}</Text>
      <Text className="text-muted text-xs">{subValue}</Text>
    </View>
  );

  const getStatusIcon = (status) => {
    switch (status) {
      case 'Completed': return <CheckCircle2 color="#39FF14" size={20} />;
      case 'Skipped': return <XCircle color="#FF4500" size={20} />;
      default: return <HelpCircle color="#FFD700" size={20} />;
    }
  };

  const getStatusBadgeClass = (status) => {
    switch (status) {
      case 'Completed': return 'border-[#39FF14]/30 bg-[#39FF14]/10';
      case 'Skipped': return 'border-red-900/30 bg-red-900/10';
      default: return 'border-amber-500/30 bg-amber-500/10';
    }
  };

  const getStatusTextClass = (status) => {
    switch (status) {
      case 'Completed': return 'text-[#39FF14]';
      case 'Skipped': return 'text-red-500';
      default: return 'text-amber-500';
    }
  };

  return (
    <SafeAreaView className="flex-1 bg-black">
      <ScrollView className="p-4">
        {/* Header */}
        <View className="flex-row justify-between items-center mb-6 mt-4">
          <View>
            <Text className="text-muted">Welcome back,</Text>
            <Text className="text-white text-3xl font-bold">{user?.name}</Text>
            <View className="flex-row items-center mt-1">
              <Text className="text-primary text-xs font-bold uppercase tracking-widest">
                {user?.trainingMode === 'SELF_GUIDED' ? 'AI Self-Guided' : 'Trainer Guided'}
              </Text>
              <View className="mx-2 w-1 h-1 rounded-full bg-primary" />
              <Text className="text-[#FFD700] text-xs font-bold uppercase tracking-widest">
                Goal: {(dashboardData?.coachAssignment?.goal || user?.fitnessGoal || 'Not Set').replace(/_/g, ' ')}
              </Text>
            </View>
          </View>
          <TouchableOpacity onPress={logout} className="bg-secondary p-3 rounded-full">
            <LogOut color="#39FF14" size={20} />
          </TouchableOpacity>
        </View>

        {/* Daily Stats */}
        <View className="flex-row flex-wrap justify-between">
          <ProgressRing
            label="Calories"
            value={dashboardData?.progress?.caloriesBurned || '0'}
            subValue="kcal burned today"
            icon={Flame}
            color="#FF4500"
          />
          <ProgressRing
            label="Steps"
            value={dashboardData?.progress?.steps || '0'}
            subValue={`Goal: ${user?.trainingMode === 'SELF_GUIDED' && nutritionData ? nutritionData.stepGoal.toLocaleString() : '10,000'}`}
            icon={Footprints}
            color="#39FF14"
          />
          <ProgressRing
            label="Water"
            value={`${dashboardData?.progress?.waterIntake || '0'}L`}
            subValue={`Goal: ${user?.trainingMode === 'SELF_GUIDED' && nutritionData ? nutritionData.waterTarget : '3.5'}L`}
            icon={Droplets}
            color="#00BFFF"
          />
          <ProgressRing
            label="Weight"
            value={`${dashboardData?.progress?.weight || dashboardData?.trainee?.weight || '--'} kg`}
            subValue="Current Progress"
            icon={Activity}
            color="#FFD700"
          />
        </View>

        {/* 🏋️ DYNAMIC WORKOUT PLAN CARD */}
        <Text className="text-white text-xl font-black mb-4 mt-2">🏋️ Workout Plan</Text>
        
        {user?.trainingMode === 'PERSONAL_TRAINING' ? (
          /* Trainer Guided Fallback */
          <View className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800 py-6">
            <View className="flex-row justify-between items-center">
              <View className="flex-1 mr-3">
                <Text className="text-primary font-bold text-xs uppercase tracking-widest">Trainer Assigned</Text>
                <Text className="text-white text-lg font-black mt-1">Custom Coach Program</Text>
                <Text className="text-muted text-xs mt-1">Your workout plan will be provided by your coach.</Text>
              </View>
              <View className="bg-primary/10 p-3 rounded-full border border-primary/20">
                <Lock color="#39FF14" size={24} />
              </View>
            </View>
            <TouchableOpacity 
              onPress={handleSwitchToSelfGuided}
              className="bg-primary/15 border border-primary/30 p-3.5 rounded-2xl items-center mt-4 w-full"
            >
              <Text className="text-primary font-bold text-xs uppercase tracking-wider">Try Dynamic AI Coach (Switch Mode)</Text>
            </TouchableOpacity>
          </View>
        ) : (
          /* AI Self-Guided Dynamic Workout Session Card */
          <TouchableOpacity 
            onPress={() => navigation.navigate('WorkoutScreen')}
            className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800"
          >
            <View className="flex-row justify-between items-center mb-4">
              <View className="flex-row items-center">
                <Sparkles color="#39FF14" size={20} className="mr-1.5" />
                <Text className="text-primary font-bold text-xs uppercase tracking-widest">AI Workout Co-Pilot</Text>
              </View>
              <ChevronRight color="white" size={18} />
            </View>

            {loadingWorkout ? (
              <ActivityIndicator color="#39FF14" size="small" className="py-2" />
            ) : workoutStats ? (
              <View>
                <Text className="text-white text-2xl font-black">{workoutStats.workoutType}</Text>
                
                {workoutStats.workoutType !== 'Rest Day' && workoutStats.exercisesCount > 0 ? (
                  <View className="mt-3">
                    <View className="flex-row justify-between mb-2">
                      <Text className="text-white font-bold text-xs">{workoutStats.muscleGroup}</Text>
                      <Text className="text-muted text-xs">{workoutStats.exercisesCount} Exercises</Text>
                    </View>
                    {workoutStats.estimatedDuration > 0 && (
                      <Text className="text-muted text-[10px] mb-2">
                        Duration: ~{workoutStats.estimatedDuration} min
                      </Text>
                    )}
                    <View className="h-2 w-full bg-black/40 rounded-full overflow-hidden border border-gray-900">
                      <View 
                        className="h-full bg-primary rounded-full" 
                        style={{ width: `${workoutStats.completionPercentage}%` }}
                      />
                    </View>
                    <Text className="text-primary text-[10px] font-bold mt-1.5 uppercase tracking-tighter">
                      Completed: {workoutStats.completionPercentage}%
                    </Text>
                  </View>
                ) : (
                  <Text className="text-muted text-xs mt-1">Enjoy your rest day! Active recovery recommended.</Text>
                )}
              </View>
            ) : (
              <Text className="text-muted text-xs">Setup your program splits to begin training.</Text>
            )}
          </TouchableOpacity>
        )}

        {/* Weekly Workout Analytics — Self-Guided only */}
        {user?.trainingMode === 'SELF_GUIDED' && workoutAnalytics && (
          <View className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800">
            <Text className="text-white font-black text-sm mb-4 uppercase tracking-wider">Weekly Training Analytics</Text>
            <View className="flex-row flex-wrap justify-between">
              {[
                { label: 'Workouts', value: workoutAnalytics.totalWorkouts },
                { label: 'Adherence', value: `${workoutAnalytics.workoutAdherence}%` },
                { label: 'Best Day', value: workoutAnalytics.bestWorkoutDay || '—' },
                { label: 'Missed', value: workoutAnalytics.missedWorkouts },
                { label: 'Volume', value: `${(workoutAnalytics.totalVolume || 0).toLocaleString()} kg` }
              ].map((item) => (
                <View key={item.label} className="w-[30%] bg-black/30 p-3 rounded-xl border border-gray-900 mb-2 items-center">
                  <Text className="text-muted text-[8px] font-bold uppercase">{item.label}</Text>
                  <Text className="text-primary font-black text-sm mt-0.5">{item.value}</Text>
                </View>
              ))}
            </View>
          </View>
        )}

        {/* DIET & SUPPLEMENTS SECTION */}
        {user?.trainingMode === 'PERSONAL_TRAINING' ? (
          <View className="mb-10">
            <TouchableOpacity
              onPress={() => navigation.navigate('DietScreen')}
              className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800"
            >
              <View className="flex-row justify-between items-center mb-3">
                <View className="flex-row items-center">
                  <Utensils color="#39FF14" size={20} />
                  <Text className="text-white text-lg font-black ml-2">Diet & Nutrition</Text>
                </View>
                <ChevronRight color="white" size={18} />
              </View>
              {dashboardData?.coachAssignment?.diet ? (
                <View className="bg-black/30 p-3 rounded-2xl border border-gray-900">
                  <View className="flex-row justify-between">
                    <View className="items-center">
                      <Text className="text-muted text-[8px] font-bold uppercase">CALORIES</Text>
                      <Text className="text-white font-bold text-sm">{dashboardData.coachAssignment.diet.calories || 0}</Text>
                    </View>
                    <View className="items-center">
                      <Text className="text-muted text-[8px] font-bold uppercase text-red-400">PROTEIN</Text>
                      <Text className="text-white font-bold text-sm">{dashboardData.coachAssignment.diet.protein || 0}g</Text>
                    </View>
                    <View className="items-center">
                      <Text className="text-muted text-[8px] font-bold uppercase text-amber-500">CARBS</Text>
                      <Text className="text-white font-bold text-sm">{dashboardData.coachAssignment.diet.carbs || 0}g</Text>
                    </View>
                    <View className="items-center">
                      <Text className="text-muted text-[8px] font-bold uppercase text-blue-400">FATS</Text>
                      <Text className="text-white font-bold text-sm">{dashboardData.coachAssignment.diet.fats || 0}g</Text>
                    </View>
                  </View>
                </View>
              ) : (
                <Text className="text-muted text-xs">Tap to view diet plan</Text>
              )}
            </TouchableOpacity>

            {/* Supplements Preview - inside Diet */}
            {dashboardData?.coachAssignment?.supplements?.length > 0 && (
              <View className="mb-6">
                <Text className="text-white text-xl font-black mb-4">Supplements</Text>
                {dashboardData.coachAssignment.supplements.map((sup, idx) => (
                  <View key={idx} className="bg-secondary p-4 rounded-3xl mb-3 border border-gray-800">
                    <View className="flex-row items-center">
                      <View className="bg-primary/20 p-2 rounded-xl mr-3">
                        <Pill color="#39FF14" size={18} />
                      </View>
                      <View className="flex-1">
                        <Text className="text-white font-black">{sup.name}</Text>
                        <Text className="text-muted text-xs">{sup.dosage} • {sup.timing}</Text>
                      </View>
                    </View>
                    {sup.instructions ? (
                      <Text className="text-white text-xs mt-2 ml-12">{sup.instructions}</Text>
                    ) : null}
                  </View>
                ))}
              </View>
            )}
          </View>
        ) : (
          /* AI Self-Guided Dynamic Nutrition Dashboard */
          <View className="mb-10">

            {/* Target & Score Dashboard Card */}
            <View className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800">
              <View className="flex-row justify-between items-center mb-4">
                <View className="flex-row items-center">
                  <Sparkles color="#39FF14" size={22} className="mr-2" />
                  <Text className="text-white text-xl font-black">AI Nutrition Engine</Text>
                </View>
                <View className="bg-primary/20 px-3 py-1 rounded-full">
                  <Text className="text-primary font-bold text-xs uppercase tracking-tighter">{nutritionData?.dietType}</Text>
                </View>
              </View>

              <View className="flex-row justify-between items-center bg-black/40 p-4 rounded-2xl mb-4 border border-gray-900">
                <View>
                  <Text className="text-muted text-xs uppercase font-bold tracking-widest">Daily Nutrition Score</Text>
                  <Text className="text-white text-3xl font-black mt-1">{nutritionScore}%</Text>
                  <Text className="text-muted text-xs mt-1">Track your portions to hit 100%</Text>
                </View>
                <View className="bg-primary/10 p-3 rounded-full border border-primary/20">
                  <Award color="#39FF14" size={30} />
                </View>
              </View>

              <View className="flex-row justify-between mb-4 mt-2">
                <View className="items-center w-[23%] bg-black/30 p-2 rounded-xl border border-gray-900">
                  <Text className="text-muted text-[10px] font-bold tracking-tighter uppercase">CALORIES</Text>
                  <Text className="text-white font-bold text-sm mt-1">{nutritionData?.dailyCalories || '2400'}</Text>
                </View>
                <View className="items-center w-[23%] bg-black/30 p-2 rounded-xl border border-gray-900">
                  <Text className="text-muted text-[10px] font-bold tracking-tighter uppercase text-red-400">PROTEIN</Text>
                  <Text className="text-white font-bold text-sm mt-1">{nutritionData?.proteinTarget || '150'}g</Text>
                </View>
                <View className="items-center w-[23%] bg-black/30 p-2 rounded-xl border border-gray-900">
                  <Text className="text-muted text-[10px] font-bold tracking-tighter uppercase text-amber-500">CARBS</Text>
                  <Text className="text-white font-bold text-sm mt-1">{nutritionData?.carbTarget || '250'}g</Text>
                </View>
                <View className="items-center w-[23%] bg-black/30 p-2 rounded-xl border border-gray-900">
                  <Text className="text-muted text-[10px] font-bold tracking-tighter uppercase text-blue-400">FATS</Text>
                  <Text className="text-white font-bold text-sm mt-1">{nutritionData?.fatTarget || '70'}g</Text>
                </View>
              </View>

              <View className="flex-row justify-between border-t border-gray-800 pt-3">
                <Text className="text-muted text-xs">Budget: <Text className="text-white font-bold">{nutritionData?.budgetType}</Text></Text>
                <Text className="text-muted text-xs">Steps: <Text className="text-white font-bold">{nutritionData?.stepGoal?.toLocaleString()}</Text></Text>
              </View>
            </View>

            <View className="bg-secondary/40 p-4 rounded-2xl mb-6 border border-primary/20 flex-row justify-between items-center">
              <View className="flex-1 mr-3">
                <Text className="text-primary font-bold text-xs uppercase tracking-widest">
                  AI Calibration Co-Pilot
                </Text>
                <Text className="text-white text-xs font-semibold mt-1">
                  Adjusts calories based on weekly weight logs automatically.
                </Text>
                <Text className="text-muted text-[10px] mt-0.5">
                  Last Calibrated: {nutritionData?.lastUpdated ? new Date(nutritionData.lastUpdated).toLocaleDateString() : 'Pending first calibration'}
                </Text>
              </View>
              <TouchableOpacity
                onPress={handleCalibrate}
                disabled={calibrating}
                className="bg-primary px-4 py-3 rounded-xl border border-primary/10 flex-row items-center"
              >
                {calibrating ? (
                  <ActivityIndicator color="black" size="small" />
                ) : (
                  <>
                    <RefreshCw color="black" size={14} />
                    <Text className="text-black font-bold text-xs uppercase ml-1.5">Calibrate</Text>
                  </>
                )}
              </TouchableOpacity>
            </View>

            <Text className="text-white text-xl font-black mb-4">Your Custom Daily Portions</Text>

            {loadingNutrition ? (
              <ActivityIndicator color="#39FF14" size="large" className="my-8" />
            ) : nutritionData?.mealPlan ? (
              Object.keys(nutritionData.mealPlan).map((mealName) => {
                const meal = nutritionData.mealPlan[mealName];
                const status = meal.status || 'Pending';

                const mealLabels = {
                  Breakfast: 'Breakfast',
                  MorningSnack: 'Morning Snack',
                  Lunch: 'Lunch',
                  PreWorkout: 'Pre Workout',
                  PostWorkout: 'Post Workout',
                  Dinner: 'Dinner',
                  BeforeBed: 'Before Bed'
                };

                return (
                  <View key={mealName} className="bg-secondary p-5 rounded-3xl mb-4 border border-gray-800">
                    <View className="flex-row justify-between items-center mb-3">
                      <View>
                        <Text className="text-muted text-[10px] font-bold uppercase tracking-wider">{mealLabels[mealName]}</Text>
                        <Text className="text-white text-lg font-black mt-0.5">{meal.foodName}</Text>
                      </View>
                      <View className={`border px-3 py-1.5 rounded-full flex-row items-center ${getStatusBadgeClass(status)}`}>
                        {getStatusIcon(status)}
                        <Text className={`font-bold text-xs ml-1.5 uppercase ${getStatusTextClass(status)}`}>{status}</Text>
                      </View>
                    </View>

                    <View className="bg-black/30 p-3 rounded-2xl mb-4 flex-row justify-between items-center border border-gray-900">
                      <View>
                        <Text className="text-muted text-[10px] font-bold uppercase">Portion</Text>
                        <Text className="text-primary font-bold text-sm mt-0.5">{meal.quantity}</Text>
                      </View>
                      <View className="flex-row space-x-3">
                        <View className="items-center">
                          <Text className="text-muted text-[8px] font-bold">CALS</Text>
                          <Text className="text-white font-bold text-xs mt-0.5">{meal.calories}</Text>
                        </View>
                        <View className="items-center">
                          <Text className="text-muted text-[8px] font-bold">PRO</Text>
                          <Text className="text-white font-bold text-xs mt-0.5">{meal.protein}g</Text>
                        </View>
                        <View className="items-center">
                          <Text className="text-muted text-[8px] font-bold">CARBS</Text>
                          <Text className="text-white font-bold text-xs mt-0.5">{meal.carbs}g</Text>
                        </View>
                        <View className="items-center">
                          <Text className="text-muted text-[8px] font-bold">FAT</Text>
                          <Text className="text-white font-bold text-xs mt-0.5">{meal.fats}g</Text>
                        </View>
                      </View>
                    </View>

                    <View className="flex-row justify-between">
                      <TouchableOpacity
                        onPress={() => handleUpdateMealStatus(mealName, 'Completed')}
                        className={`flex-1 mr-2 p-3 rounded-xl items-center border ${status === 'Completed' ? 'bg-[#39FF14] border-[#39FF14]' : 'bg-transparent border-gray-800'}`}
                      >
                        <Text className={`font-bold text-xs uppercase tracking-tighter ${status === 'Completed' ? 'text-black' : 'text-white'}`}>Completed</Text>
                      </TouchableOpacity>
                      <TouchableOpacity
                        onPress={() => handleUpdateMealStatus(mealName, 'Skipped')}
                        className={`flex-1 p-3 rounded-xl items-center border ${status === 'Skipped' ? 'bg-red-900 border-red-950' : 'bg-transparent border-gray-800'}`}
                      >
                        <Text className="text-white font-bold text-xs uppercase tracking-tighter">Skipped</Text>
                      </TouchableOpacity>
                    </View>
                  </View>
                );
              })
            ) : (
              <Text className="text-muted text-center py-6">Your customized portions will load shortly.</Text>
            )}

            {/* Supplements inside the nutrition section */}
            <View className="mt-4 mb-10">
              <Text className="text-white text-xl font-black mb-4">Recommended Supplements</Text>
              <ScrollView horizontal showsHorizontalScrollIndicator={false}>
                {(nutritionData?.supplements || ['Whey Protein', 'Creatine', 'Fish Oil', 'Pre-workout']).map((item, index) => (
                  <View key={index} className="bg-secondary p-4 rounded-3xl mr-3 border border-gray-800 w-36">
                    <View className="w-10 h-10 bg-primary/20 rounded-xl items-center justify-center mb-3">
                      <Dumbbell color="#39FF14" size={18} />
                    </View>
                    <Text className="text-white font-bold text-sm" numberOfLines={2}>{typeof item === 'string' ? item : item.name || item}</Text>
                    <Text className="text-muted text-[10px] mt-1 font-bold uppercase tracking-tighter">Daily Recommendation</Text>
                  </View>
                ))}
              </ScrollView>
            </View>

          </View>
        )}

        <View className="h-10" />
      </ScrollView>
    </SafeAreaView>
  );
};

export default TraineeDashboard;
