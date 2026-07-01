import React, { useState } from 'react';
import { View, Text, TextInput, TouchableOpacity, ActivityIndicator, KeyboardAvoidingView, Platform } from 'react-native';
import useAuthStore from '../store/useAuthStore';
import { ChevronLeft, Lock } from 'lucide-react-native';

const TraineeLoginScreen = ({ navigation }) => {
  const [code, setCode] = useState('');
  const { loginTrainee, isLoading, error } = useAuthStore();

  const handleLogin = () => {
    if (code.trim().length === 0) return;
    loginTrainee(code.toUpperCase());
  };

  return (
    <KeyboardAvoidingView
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
      className="flex-1 bg-black"
    >
      <View className="p-6 pt-12">
        <TouchableOpacity onPress={() => navigation.goBack()} className="mb-8">
          <ChevronLeft color="white" size={30} />
        </TouchableOpacity>

        <Text className="text-white text-3xl font-bold mb-2">Access <Text className="text-primary">Your Plan</Text></Text>
        <Text className="text-muted mb-8">Enter the unique authorization code provided by your trainer.</Text>

        <View className="space-y-6">
          <View>
            <Text className="text-white mb-3 ml-1">Authorization Code</Text>
            <View className="relative">
                <TextInput
                className="bg-secondary p-5 rounded-2xl text-white border border-gray-800 focus:border-primary text-center text-2xl font-bold tracking-widest uppercase"
                placeholder="ANUP-XXXX-XXXX"
                placeholderTextColor="#444"
                value={code}
                onChangeText={setCode}
                autoCapitalize="characters"
                maxLength={14}
                />
                <View className="absolute left-4 top-5">
                    <Lock color="#39FF14" size={20} opacity={0.5} />
                </View>
            </View>
          </View>

          {error && (
            <View className="bg-red-900/20 p-3 rounded-lg border border-red-900">
                <Text className="text-red-500 text-center">{error}</Text>
            </View>
          )}

          <TouchableOpacity
            onPress={handleLogin}
            disabled={isLoading || code.length < 5}
            className={`p-5 rounded-2xl items-center mt-4 ${code.length < 5 ? 'bg-gray-800' : 'bg-primary'}`}
          >
            {isLoading ? (
              <ActivityIndicator color="black" />
            ) : (
              <Text className={`font-bold text-lg ${code.length < 5 ? 'text-gray-500' : 'text-black'}`}>UNLOCK DASHBOARD</Text>
            )}
          </TouchableOpacity>
        </View>

        <View className="mt-12 items-center">
            <Text className="text-muted text-center">No code? Contact your personal trainer to get authorized access to Anup Fitness.</Text>
        </View>
      </View>
    </KeyboardAvoidingView>
  );
};

export default TraineeLoginScreen;
