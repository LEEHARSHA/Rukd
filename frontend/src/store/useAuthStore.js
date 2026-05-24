import { create } from 'zustand';
import axios from 'axios';
import AsyncStorage from '@react-native-async-storage/async-storage';

const API_URL = 'http://localhost:5000/api'; // Change to your IP for physical devices

const useAuthStore = create((set) => ({
  user: null,
  token: null,
  isLoading: false,
  error: null,

  loginTrainer: async (email, password) => {
    set({ isLoading: true, error: null });
    try {
      const response = await axios.post(`${API_URL}/auth/trainer/login`, { email, password });
      const { token, ...user } = response.data;
      await AsyncStorage.setItem('token', token);
      set({ user, token, isLoading: false });
    } catch (error) {
      set({ error: error.response?.data?.message || 'Login failed', isLoading: false });
    }
  },

  loginTrainee: async (code) => {
    set({ isLoading: true, error: null });
    try {
      const response = await axios.post(`${API_URL}/auth/trainee/login`, { code });
      const { token, ...user } = response.data;
      await AsyncStorage.setItem('token', token);
      set({ user, token, isLoading: false });
    } catch (error) {
      set({ error: error.response?.data?.message || 'Invalid code', isLoading: false });
    }
  },

  logout: async () => {
    await AsyncStorage.removeItem('token');
    set({ user: null, token: null });
  },

  loadToken: async () => {
    const token = await AsyncStorage.getItem('token');
    if (token) {
      // Potentially verify token or fetch user profile
      set({ token });
    }
  }
}));

export default useAuthStore;
