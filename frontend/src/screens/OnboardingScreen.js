import React, { useState } from 'react';
import { View, Text, TextInput, TouchableOpacity, ScrollView, SafeAreaView, ActivityIndicator, Alert } from 'react-native';
import { ChevronLeft, ChevronRight, User, Ruler, Weight, Target, Apple, DollarSign, Activity as ActivityIcon, Dumbbell } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import axios from 'axios';

const OnboardingScreen = ({ navigation }) => {
  const { token, user } = useAuthStore();
  const [step, setStep] = useState(1);
  const [loading, setLoading] = useState(false);
  const [formData, setFormData] = useState({
    age: '',
    gender: 'Male',
    height: '',
    weight: '',
    activityLevel: 'Sedentary',
    fitnessGoal: 'FAT_LOSS',
    dietType: 'Vegetarian',
    budgetType: 'Low Budget',
    experienceLevel: 'Beginner',
    trainingDays: 3,
    equipmentType: 'Gym Access',
    injuries: ''
  });

  const API_URL = 'http://localhost:5000/api'; // Replace with IP for physical devices if needed

  const handleNext = () => {
    if (step === 1) {
      if (!formData.age || !formData.height || !formData.weight) {
        Alert.alert('Details Required', 'Please enter your age, height, and weight to calculate your biometrics.');
        return;
      }
      setStep(2);
    } else if (step === 2) {
      setStep(3);
    }
  };

  const handleBack = () => {
    if (step > 1) {
      setStep(step - 1);
    }
  };

  const handleSubmit = async () => {
    setLoading(true);
    try {
      // 1. Update Profile (Marks as onboarded, saves all biometrics & preferences)
      await axios.put(`${API_URL}/trainee/profile`, {
        ...formData,
        trainingMode: 'SELF_GUIDED'
      }, {
        headers: { Authorization: `Bearer ${token}` }
      });

      // 2. Fetch/Initialize the dynamic nutrition plan
      await axios.get(`${API_URL}/trainee/nutrition/dashboard`, {
        headers: { Authorization: `Bearer ${token}` }
      });

      // 3. Fetch/Initialize the dynamic workout program
      await axios.get(`${API_URL}/trainee/workout/dashboard`, {
        headers: { Authorization: `Bearer ${token}` }
      });

      Alert.alert(
        'Onboarding Complete!',
        'Your AI-Powered Dynamic Workout & Nutrition Plans have been successfully calibrated.',
        [{ text: 'UNLEASH MY POTENTIAL', onPress: () => {
          // Update the auth store user status so navigation updates
          if (useAuthStore.getState().user) {
            useAuthStore.setState({
              user: { ...useAuthStore.getState().user, onboardingCompleted: true, isOnboarded: true, trainingMode: 'SELF_GUIDED' }
            });
          }
        }}]
      );
    } catch (error) {
      console.error(error);
      Alert.alert('Error', error.response?.data?.message || 'Failed to complete onboarding');
    } finally {
      setLoading(false);
    }
  };

  const InputField = ({ label, value, onChangeText, placeholder, icon: Icon, keyboardType = 'default' }) => (
    <View className="mb-6">
      <Text className="text-white/60 mb-2 ml-1 text-sm font-semibold uppercase tracking-wider">{label}</Text>
      <View className="flex-row items-center bg-secondary rounded-2xl border border-gray-800 px-4 focus:border-primary">
        <Icon color="#39FF14" size={20} opacity={0.6} />
        <TextInput
          className="flex-1 p-4 text-white font-bold"
          placeholder={placeholder}
          placeholderTextColor="#444"
          value={value}
          onChangeText={onChangeText}
          keyboardType={keyboardType}
        />
      </View>
    </View>
  );

  const SelectOption = ({ label, options, currentValue, onSelect, valueMapper = (val) => val }) => (
    <View className="mb-6">
      <Text className="text-white/60 mb-3 ml-1 text-sm font-semibold uppercase tracking-wider">{label}</Text>
      <View className="flex-row flex-wrap">
        {options.map((option) => {
          const isSelected = currentValue === option;
          return (
            <TouchableOpacity
              key={option}
              onPress={() => onSelect(option)}
              className={`mr-3 mb-3 px-5 py-3 rounded-2xl border ${
                isSelected ? 'bg-primary border-primary' : 'bg-secondary border-gray-800'
              }`}
            >
              <Text className={`font-bold text-sm ${isSelected ? 'text-black' : 'text-white'}`}>
                {valueMapper(option)}
              </Text>
            </TouchableOpacity>
          );
        })}
      </View>
    </View>
  );

  return (
    <SafeAreaView className="flex-1 bg-black">
      <ScrollView contentContainerStyle={{ flexGrow: 1 }} className="p-6">
        
        {/* Top Navigation / Progress */}
        <View className="flex-row justify-between items-center mt-6 mb-8">
          {step > 1 ? (
            <TouchableOpacity onPress={handleBack} className="bg-secondary p-3 rounded-full border border-gray-800">
              <ChevronLeft color="white" size={20} />
            </TouchableOpacity>
          ) : (
            <View className="w-12 h-12" />
          )}
          <View className="flex-row space-x-2">
            {[1, 2, 3].map((s) => (
              <View
                key={s}
                className={`h-2 rounded-full ${s === step ? 'w-8 bg-primary' : 'w-2 bg-gray-800'}`}
              />
            ))}
          </View>
          <View className="w-12 h-12" />
        </View>

        {/* Title */}
        <View className="mb-8">
          <Text className="text-muted text-sm uppercase tracking-widest font-bold">Step {step} of 3</Text>
          <Text className="text-white text-3xl font-black mt-1">
            Let's build your <Text className="text-primary">AI Program</Text>
          </Text>
          <Text className="text-muted mt-2 text-sm">
            Provide your particulars so our dynamic engine can calibrate your macros and workout splits.
          </Text>
        </View>

        {/* STEP 1: BIOMETRICS */}
        {step === 1 && (
          <View className="flex-1 justify-center">
            <InputField
              label="Your Age"
              icon={User}
              placeholder="e.g. 25"
              keyboardType="numeric"
              value={formData.age}
              onChangeText={(val) => setFormData({ ...formData, age: val })}
            />

            <SelectOption
              label="Biological Gender"
              options={['Male', 'Female', 'Other']}
              currentValue={formData.gender}
              onSelect={(val) => setFormData({ ...formData, gender: val })}
            />

            <View className="flex-row justify-between">
              <View className="w-[47%]">
                <InputField
                  label="Height (cm)"
                  icon={Ruler}
                  placeholder="e.g. 175"
                  keyboardType="numeric"
                  value={formData.height}
                  onChangeText={(val) => setFormData({ ...formData, height: val })}
                />
              </View>
              <View className="w-[47%]">
                <InputField
                  label="Weight (kg)"
                  icon={Weight}
                  placeholder="e.g. 70"
                  keyboardType="numeric"
                  value={formData.weight}
                  onChangeText={(val) => setFormData({ ...formData, weight: val })}
                />
              </View>
            </View>
          </View>
        )}

        {/* STEP 2: TRAINING & GOALS */}
        {step === 2 && (
          <View className="flex-1 justify-center">
            <SelectOption
              label="Fitness Goal"
              options={['BULKING', 'CUTTING', 'FAT_LOSS', 'BODY_RECOMPOSITION']}
              currentValue={formData.fitnessGoal}
              valueMapper={(val) => val.replace('_', ' ')}
              onSelect={(val) => setFormData({ ...formData, fitnessGoal: val })}
            />

            <SelectOption
              label="Experience Level"
              options={['Beginner', 'Intermediate', 'Advanced']}
              currentValue={formData.experienceLevel}
              onSelect={(val) => setFormData({ ...formData, experienceLevel: val })}
            />

            <SelectOption
              label="Training Days Per Week"
              options={[3, 4, 5, 6]}
              currentValue={formData.trainingDays}
              valueMapper={(val) => `${val} Days`}
              onSelect={(val) => setFormData({ ...formData, trainingDays: val })}
            />

            <SelectOption
              label="Activity Level"
              options={['Sedentary', 'Lightly Active', 'Moderately Active', 'Very Active', 'Athlete']}
              currentValue={formData.activityLevel}
              onSelect={(val) => setFormData({ ...formData, activityLevel: val })}
            />
          </View>
        )}

        {/* STEP 3: PREFERENCES, EQUIPMENT & INJURIES */}
        {step === 3 && (
          <View className="flex-1 justify-center">
            <SelectOption
              label="Dietary Preference"
              options={['Vegetarian', 'Non Vegetarian', 'Eggitarian', 'Vegan']}
              currentValue={formData.dietType}
              onSelect={(val) => setFormData({ ...formData, dietType: val })}
            />

            <SelectOption
              label="Budget Type"
              options={['Low Budget', 'Medium Budget', 'Premium']}
              currentValue={formData.budgetType}
              onSelect={(val) => setFormData({ ...formData, budgetType: val })}
            />

            <SelectOption
              label="Equipment Availability"
              options={['Gym Access', 'Home Dumbbells', 'Resistance Bands', 'Bodyweight Only']}
              currentValue={formData.equipmentType}
              onSelect={(val) => setFormData({ ...formData, equipmentType: val })}
            />

            <InputField
              label="Injuries or Limitations (Optional)"
              icon={ActivityIcon}
              placeholder="e.g. Knee pain, Shoulder injury"
              value={formData.injuries}
              onChangeText={(val) => setFormData({ ...formData, injuries: val })}
            />
          </View>
        )}

        {/* Navigation Action Buttons */}
        <View className="mt-auto pt-6 mb-10">
          {step < 3 ? (
            <TouchableOpacity
              onPress={handleNext}
              className="bg-primary p-5 rounded-2xl flex-row justify-center items-center"
            >
              <Text className="text-black font-bold text-lg mr-2 uppercase">CONTINUE QUESTIONNAIRE</Text>
              <ChevronRight color="black" size={20} />
            </TouchableOpacity>
          ) : (
            <TouchableOpacity
              onPress={handleSubmit}
              disabled={loading}
              className="bg-primary p-5 rounded-2xl flex-row justify-center items-center"
            >
              {loading ? (
                <ActivityIndicator color="black" />
              ) : (
                <>
                  <Text className="text-black font-bold text-lg mr-2 uppercase">CALIBRATE AI COACH</Text>
                  <ActivityIcon color="black" size={20} />
                </>
              )}
            </TouchableOpacity>
          )}
        </View>

      </ScrollView>
    </SafeAreaView>
  );
};

export default OnboardingScreen;
