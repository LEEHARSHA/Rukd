import React, { useState } from 'react';
import { View, Text, TextInput, TouchableOpacity, ScrollView, ActivityIndicator, Alert } from 'react-native';
import { ChevronLeft, Calendar, User, Ruler, Weight, Target, Clock } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import API_URL from '../store/api';
import axios from 'axios';

const CreateTraineeScreen = ({ navigation }) => {
  const { token } = useAuthStore();
  const [loading, setLoading] = useState(false);
  const [formData, setFormData] = useState({
    name: '',
    dob: '',
    gender: 'Male',
    height: '',
    weight: '',
    goal: 'Bulk',
    expiryDays: '30'
  });

  const handleCreate = async () => {
    if (!formData.name || !formData.dob || !formData.height || !formData.weight) {
      Alert.alert('Error', 'Please fill all fields');
      return;
    }

    setLoading(true);
    try {
      const response = await axios.post(`${API_URL}/trainer/trainees`, formData, {
        headers: { Authorization: `Bearer ${token}` }
      });
      Alert.alert(
        'Success',
        `Trainee Created!\nAuthorization Code: ${response.data.code}`,
        [{ text: 'OK', onPress: () => navigation.goBack() }]
      );
    } catch (error) {
      Alert.alert('Error', error.response?.data?.message || 'Failed to create trainee');
    } finally {
      setLoading(false);
    }
  };

  const InputField = ({ label, value, onChangeText, placeholder, icon: Icon, keyboardType = 'default' }) => (
    <View className="mb-4">
      <Text className="text-white mb-2 ml-1">{label}</Text>
      <View className="flex-row items-center bg-secondary rounded-2xl border border-gray-800 px-4">
        <Icon color="#39FF14" size={20} opacity={0.6} />
        <TextInput
          className="flex-1 p-4 text-white"
          placeholder={placeholder}
          placeholderTextColor="#666"
          value={value}
          onChangeText={onChangeText}
          keyboardType={keyboardType}
        />
      </View>
    </View>
  );

  const SelectOption = ({ label, options, currentValue, onSelect }) => (
    <View className="mb-4">
      <Text className="text-white mb-2 ml-1">{label}</Text>
      <View className="flex-row flex-wrap">
        {options.map((option) => (
          <TouchableOpacity
            key={option}
            onPress={() => onSelect(option)}
            className={`mr-2 mb-2 px-4 py-2 rounded-full border ${
              currentValue === option ? 'bg-primary border-primary' : 'bg-secondary border-gray-800'
            }`}
          >
            <Text className={currentValue === option ? 'text-black font-bold' : 'text-white'}>
              {option}
            </Text>
          </TouchableOpacity>
        ))}
      </View>
    </View>
  );

  return (
    <ScrollView className="flex-1 bg-black">
      <View className="p-6 pt-12">
        <TouchableOpacity onPress={() => navigation.goBack()} className="mb-6">
          <ChevronLeft color="white" size={30} />
        </TouchableOpacity>

        <Text className="text-white text-3xl font-bold mb-6">Onboard <Text className="text-primary">New Trainee</Text></Text>

        <InputField
          label="Full Name"
          icon={User}
          placeholder="John Doe"
          value={formData.name}
          onChangeText={(val) => setFormData({...formData, name: val})}
        />

        <InputField
          label="Date of Birth (YYYY-MM-DD)"
          icon={Calendar}
          placeholder="1995-05-20"
          value={formData.dob}
          onChangeText={(val) => setFormData({...formData, dob: val})}
        />

        <SelectOption
          label="Gender"
          options={['Male', 'Female', 'Other']}
          currentValue={formData.gender}
          onSelect={(val) => setFormData({...formData, gender: val})}
        />

        <View className="flex-row justify-between">
          <View className="w-[48%]">
            <InputField
              label="Height (cm)"
              icon={Ruler}
              placeholder="175"
              keyboardType="numeric"
              value={formData.height}
              onChangeText={(val) => setFormData({...formData, height: val})}
            />
          </View>
          <View className="w-[48%]">
            <InputField
              label="Weight (kg)"
              icon={Weight}
              placeholder="70"
              keyboardType="numeric"
              value={formData.weight}
              onChangeText={(val) => setFormData({...formData, weight: val})}
            />
          </View>
        </View>

        <SelectOption
          label="Goal"
          options={['Bulk', 'Cut', 'Recomposition', 'Fat Loss']}
          currentValue={formData.goal}
          onSelect={(val) => setFormData({...formData, goal: val})}
        />

        <SelectOption
          label="Access Duration"
          options={['30', '90', '365']}
          currentValue={formData.expiryDays}
          onSelect={(val) => setFormData({...formData, expiryDays: val})}
        />

        <TouchableOpacity
          onPress={handleCreate}
          disabled={loading}
          className="bg-primary p-5 rounded-2xl items-center mt-6 mb-10"
        >
          {loading ? (
            <ActivityIndicator color="black" />
          ) : (
            <Text className="text-black font-bold text-lg">GENERATE AUTHORIZATION CODE</Text>
          )}
        </TouchableOpacity>
      </View>
    </ScrollView>
  );
};

export default CreateTraineeScreen;
