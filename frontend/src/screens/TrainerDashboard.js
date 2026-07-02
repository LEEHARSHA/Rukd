import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView, Dimensions } from 'react-native';
import { Users, Activity, Plus, Search, Bell, Settings, TrendingUp, DollarSign } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import API_URL from '../store/api';
import axios from 'axios';

const { width } = Dimensions.get('window');

const TrainerDashboard = ({ navigation }) => {
  const { user, token, logout } = useAuthStore();
  const [trainees, setTrainees] = useState([]);

  useEffect(() => {
    const fetchTrainees = async () => {
      try {
        const response = await axios.get(`${API_URL}/trainer/trainees`, {
          headers: { Authorization: `Bearer ${token}` }
        });
        setTrainees(response.data);
      } catch (error) {
        console.error(error);
      }
    };
    fetchTrainees();
  }, [token]);

  const StatCard = ({ title, value, icon: Icon, color }) => (
    <View className="bg-secondary p-5 rounded-3xl mb-4 w-[48%] border border-gray-800">
      <View className="flex-row justify-between items-start mb-2">
        <View className={`p-2 rounded-xl bg-${color}/20`}>
          <Icon color={color} size={20} />
        </View>
      </View>
      <Text className="text-muted text-sm">{title}</Text>
      <Text className="text-white text-2xl font-bold">{value}</Text>
    </View>
  );

  return (
    <SafeAreaView className="flex-1 bg-black">
      <ScrollView className="p-4">
        {/* Header */}
        <View className="flex-row justify-between items-center mb-8 mt-4">
          <View>
            <Text className="text-muted text-lg">Hello,</Text>
            <Text className="text-white text-2xl font-bold">Coach {user?.name}</Text>
          </View>
          <View className="flex-row space-x-3">
            <TouchableOpacity className="bg-secondary p-3 rounded-full border border-gray-800">
              <Bell color="white" size={20} />
            </TouchableOpacity>
            <TouchableOpacity
                onPress={logout}
                className="bg-secondary p-3 rounded-full border border-gray-800"
            >
              <Settings color="white" size={20} />
            </TouchableOpacity>
          </View>
        </View>

        {/* Quick Stats */}
        <View className="flex-row flex-wrap justify-between">
          <StatCard title="Total Trainees" value={trainees.length} icon={Users} color="#39FF14" />
          <StatCard title="Active Today" value="12" icon={Activity} color="#39FF14" />
          <StatCard title="Total Revenue" value="$4,250" icon={DollarSign} color="#39FF14" />
          <StatCard title="Growth" value="+15%" icon={TrendingUp} color="#39FF14" />
        </View>

        {/* Actions */}
        <View className="mt-6 mb-8">
            <TouchableOpacity
                onPress={() => navigation.navigate('CreateTrainee')}
                className="bg-primary p-5 rounded-2xl flex-row items-center justify-center"
            >
                <Plus color="black" size={24} strokeWidth={3} />
                <Text className="text-black font-bold text-lg ml-2">ADD NEW TRAINEE</Text>
            </TouchableOpacity>
        </View>

        {/* Trainee List Section */}
        <View className="flex-row justify-between items-center mb-4">
            <Text className="text-white text-xl font-bold">Recent Trainees</Text>
            <TouchableOpacity className="flex-row items-center">
                <Search color="#39FF14" size={20} />
                <Text className="text-primary ml-1">Search</Text>
            </TouchableOpacity>
        </View>

        {trainees.length === 0 ? (
            <View className="bg-secondary/50 p-10 rounded-3xl border border-dashed border-gray-800 items-center">
                <Text className="text-muted text-center">No trainees yet. Click the button above to start onboarding.</Text>
            </View>
        ) : (
            trainees.map((trainee) => (
                <TouchableOpacity
                  key={trainee._id}
                  onPress={() => navigation.navigate('TraineeDetail', { traineeId: trainee._id })}
                  className="bg-secondary p-4 rounded-2xl mb-3 flex-row items-center border border-gray-800"
                >
                    <View className="w-12 h-12 rounded-full bg-primary/20 items-center justify-center mr-4">
                        <Text className="text-primary font-bold text-lg">{trainee.name.charAt(0)}</Text>
                    </View>
                    <View className="flex-1">
                        <Text className="text-white font-semibold text-lg">{trainee.name}</Text>
                        <Text className="text-muted text-sm">{(trainee.fitnessGoal || 'No goal').replace(/_/g, ' ')} • {trainee.weight || 0}kg</Text>
                    </View>
                    <View className="items-end">
                         <View className={`px-3 py-1 rounded-full ${trainee.isActive ? 'bg-green-900/30' : 'bg-red-900/30'}`}>
                            <Text className={trainee.isActive ? 'text-green-500 text-xs' : 'text-red-500 text-xs'}>
                                {trainee.isActive ? 'Active' : 'Inactive'}
                            </Text>
                        </View>
                        <Text className="text-muted text-xs mt-1">Code: {trainee.authorizationCode}</Text>
                    </View>
                </TouchableOpacity>
            ))
        )}

        <View className="h-10" />
      </ScrollView>
    </SafeAreaView>
  );
};

export default TrainerDashboard;
