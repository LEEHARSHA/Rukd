import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView, Dimensions, ImageBackground } from 'react-native';
import { Activity, Flame, Footprints, Droplets, Dumbbell, Utensils, ChevronRight, LogOut } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import axios from 'axios';

const { width } = Dimensions.get('window');

const TraineeDashboard = () => {
  const { user, token, logout } = useAuthStore();
  const [dashboardData, setDashboardData] = useState(null);

  useEffect(() => {
    const fetchDashboard = async () => {
      try {
        const response = await axios.get('http://localhost:5000/api/trainee/dashboard', {
          headers: { Authorization: `Bearer ${token}` }
        });
        setDashboardData(response.data);
      } catch (error) {
        console.error(error);
      }
    };
    fetchDashboard();
  }, [token]);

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

  return (
    <SafeAreaView className="flex-1 bg-black">
      <ScrollView className="p-4">
        {/* Header */}
        <View className="flex-row justify-between items-center mb-6 mt-4">
          <View>
            <Text className="text-muted">Welcome back,</Text>
            <Text className="text-white text-3xl font-bold">{user?.name}</Text>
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
            subValue="Goal: 10,000"
            icon={Footprints}
            color="#39FF14"
          />
          <ProgressRing
            label="Water"
            value={`${dashboardData?.progress?.waterIntake || '0'}L`}
            subValue="Goal: 3.5L"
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

        {/* Today's Workout Card */}
        <Text className="text-white text-xl font-bold mb-4 mt-2">Today's Session</Text>
        <TouchableOpacity className="bg-secondary rounded-3xl overflow-hidden mb-6 border border-gray-800">
            <ImageBackground
                source={{ uri: 'https://images.unsplash.com/photo-1534438327276-14e5300c3a48?q=80&w=1470&auto=format&fit=crop' }}
                className="h-40 justify-end p-5"
            >
                <View className="bg-black/60 absolute inset-0" />
                <View className="flex-row justify-between items-end">
                    <View>
                        <Text className="text-primary font-bold">STRENGTH TRAINING</Text>
                        <Text className="text-white text-2xl font-bold">Push Day (A)</Text>
                        <Text className="text-white/70">8 Exercises • 55 mins</Text>
                    </View>
                    <View className="bg-primary rounded-full p-2">
                        <ChevronRight color="black" size={24} />
                    </View>
                </View>
            </ImageBackground>
        </TouchableOpacity>

        {/* Nutrition Card */}
        <View className="bg-secondary p-5 rounded-3xl mb-6 border border-gray-800">
            <View className="flex-row justify-between items-center mb-4">
                <Text className="text-white text-xl font-bold">Nutrition Plan</Text>
                <Utensils color="#39FF14" size={20} />
            </View>
            <View className="flex-row justify-between mb-4">
                <View className="items-center">
                    <Text className="text-muted text-xs">PROTEIN</Text>
                    <Text className="text-white font-bold">{dashboardData?.diet?.macros?.protein || '180'}g</Text>
                </View>
                <View className="items-center">
                    <Text className="text-muted text-xs">CARBS</Text>
                    <Text className="text-white font-bold">{dashboardData?.diet?.macros?.carbs || '250'}g</Text>
                </View>
                <View className="items-center">
                    <Text className="text-muted text-xs">FATS</Text>
                    <Text className="text-white font-bold">{dashboardData?.diet?.macros?.fat || '70'}g</Text>
                </View>
            </View>
            <TouchableOpacity className="bg-gray-800 p-3 rounded-xl items-center">
                <Text className="text-white font-semibold">View Meal Plan</Text>
            </TouchableOpacity>
        </View>

        {/* Supplements */}
        <View className="mb-10">
            <Text className="text-white text-xl font-bold mb-4">Supplements</Text>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} className="flex-row">
                {['Whey Protein', 'Creatine', 'Fish Oil', 'Pre-workout'].map((item, index) => (
                    <View key={index} className="bg-secondary p-4 rounded-2xl mr-3 border border-gray-800 w-32">
                        <View className="w-10 h-10 bg-primary/20 rounded-lg items-center justify-center mb-2">
                            <Dumbbell color="#39FF14" size={20} />
                        </View>
                        <Text className="text-white font-bold">{item}</Text>
                        <Text className="text-muted text-xs">Daily</Text>
                    </View>
                ))}
            </ScrollView>
        </View>

        <View className="h-10" />
      </ScrollView>
    </SafeAreaView>
  );
};

export default TraineeDashboard;
