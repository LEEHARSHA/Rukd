import React, { useState } from 'react';
import { View, Text, TextInput, TouchableOpacity, ActivityIndicator, KeyboardAvoidingView, Platform } from 'react-native';
import useAuthStore from '../store/useAuthStore';
import { ChevronLeft } from 'lucide-react-native';

const TrainerLoginScreen = ({ navigation }) => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const { loginTrainer, isLoading, error } = useAuthStore();

  const handleLogin = () => {
    loginTrainer(email, password);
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

        <Text className="text-white text-3xl font-bold mb-2">Welcome Back, <Text className="text-primary">Coach</Text></Text>
        <Text className="text-muted mb-8">Login to manage your trainees and plans.</Text>

        <View className="space-y-4">
          <View>
            <Text className="text-white mb-2 ml-1">Email Address</Text>
            <TextInput
              className="bg-secondary p-4 rounded-2xl text-white border border-gray-800 focus:border-primary"
              placeholder="coach@example.com"
              placeholderTextColor="#666"
              value={email}
              onChangeText={setEmail}
              autoCapitalize="none"
              keyboardType="email-address"
            />
          </View>

          <View>
            <Text className="text-white mb-2 ml-1">Password</Text>
            <TextInput
              className="bg-secondary p-4 rounded-2xl text-white border border-gray-800 focus:border-primary"
              placeholder="••••••••"
              placeholderTextColor="#666"
              value={password}
              onChangeText={setPassword}
              secureTextEntry
            />
          </View>

          {error && <Text className="text-red-500 ml-1">{error}</Text>}

          <TouchableOpacity
            onPress={handleLogin}
            disabled={isLoading}
            className="bg-primary p-4 rounded-2xl items-center mt-4"
          >
            {isLoading ? (
              <ActivityIndicator color="black" />
            ) : (
              <Text className="text-black font-bold text-lg">LOGIN</Text>
            )}
          </TouchableOpacity>
        </View>

        <View className="mt-8 flex-row justify-center">
          <Text className="text-muted">Don't have an account? </Text>
          <TouchableOpacity>
            <Text className="text-primary font-bold">Register Gym</Text>
          </TouchableOpacity>
        </View>
      </View>
    </KeyboardAvoidingView>
  );
};

export default TrainerLoginScreen;
