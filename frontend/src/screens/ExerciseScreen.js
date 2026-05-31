import React from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView } from 'react-native';
import { ChevronLeft, Dumbbell, Clock, Target, Info } from 'lucide-react-native';

const ExerciseScreen = ({ navigation, route }) => {
  const { exercise } = route.params;

  const parseRestSeconds = (restTime) => {
    if (!restTime) return 90;
    const match = restTime.match(/(\d+)/);
    return match ? parseInt(match[1]) : 90;
  };

  const handleStartRest = () => {
    navigation.navigate('WorkoutScreen', {
      startRestTimer: parseRestSeconds(exercise.restTime)
    });
  };

  return (
    <SafeAreaView className="flex-1 bg-black">
      <View className="flex-row justify-between items-center p-4 border-b border-gray-900 pt-6">
        <TouchableOpacity onPress={() => navigation.goBack()} className="bg-secondary p-3 rounded-full">
          <ChevronLeft color="white" size={20} />
        </TouchableOpacity>
        <Text className="text-white text-lg font-black">Exercise Details</Text>
        <View className="w-10 h-10" />
      </View>

      <ScrollView className="p-4">
        {/* Image Placeholder — future-ready for exercise videos */}
        <View className="bg-secondary rounded-3xl border border-gray-800 h-52 items-center justify-center mb-6">
          <View className="bg-primary/10 p-6 rounded-full border border-primary/20">
            <Dumbbell color="#39FF14" size={48} />
          </View>
          <Text className="text-muted text-xs mt-3 uppercase tracking-widest font-bold">
            Video Coming Soon
          </Text>
        </View>

        <Text className="text-muted text-[10px] font-bold uppercase tracking-widest">
          {exercise.muscleGroup} • {exercise.exerciseType}
        </Text>
        <Text className="text-white text-3xl font-black mt-1 mb-6">{exercise.exerciseName}</Text>

        {/* Stats Grid */}
        <View className="flex-row flex-wrap justify-between mb-6">
          <View className="bg-secondary w-[48%] p-4 rounded-2xl border border-gray-800 mb-3">
            <Target color="#39FF14" size={18} />
            <Text className="text-muted text-[10px] font-bold uppercase mt-2">Sets</Text>
            <Text className="text-white text-2xl font-black">{exercise.sets}</Text>
          </View>
          <View className="bg-secondary w-[48%] p-4 rounded-2xl border border-gray-800 mb-3">
            <Target color="#39FF14" size={18} />
            <Text className="text-muted text-[10px] font-bold uppercase mt-2">Reps</Text>
            <Text className="text-white text-2xl font-black">{exercise.reps}</Text>
          </View>
          <View className="bg-secondary w-[48%] p-4 rounded-2xl border border-gray-800">
            <Clock color="#39FF14" size={18} />
            <Text className="text-muted text-[10px] font-bold uppercase mt-2">Rest Time</Text>
            <Text className="text-white text-2xl font-black">{exercise.restTime}</Text>
          </View>
          <View className="bg-secondary w-[48%] p-4 rounded-2xl border border-gray-800">
            <Dumbbell color="#39FF14" size={18} />
            <Text className="text-muted text-[10px] font-bold uppercase mt-2">Muscles</Text>
            <Text className="text-white text-lg font-black">{exercise.muscleGroup}</Text>
          </View>
        </View>

        {/* Instructions */}
        <View className="bg-secondary p-5 rounded-3xl border border-gray-800 mb-6">
          <View className="flex-row items-center mb-3">
            <Info color="#39FF14" size={18} />
            <Text className="text-white font-bold text-sm ml-2 uppercase tracking-wider">Instructions</Text>
          </View>
          <Text className="text-muted text-sm leading-6">{exercise.instructions}</Text>
        </View>

        {/* Rest Timer Quick Launch */}
        <Text className="text-white font-bold text-sm mb-3 uppercase tracking-wider">Rest Timer</Text>
        <View className="flex-row justify-between mb-10">
          {[30, 60, 90, 120].map((sec) => (
            <TouchableOpacity
              key={sec}
              onPress={() => navigation.navigate('WorkoutScreen', { startRestTimer: sec })}
              className="bg-secondary border border-gray-800 px-4 py-3 rounded-xl flex-1 mx-1 items-center"
            >
              <Text className="text-primary font-bold text-xs">{sec}s</Text>
            </TouchableOpacity>
          ))}
        </View>
      </ScrollView>
    </SafeAreaView>
  );
};

export default ExerciseScreen;
