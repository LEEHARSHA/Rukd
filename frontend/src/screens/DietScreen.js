import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, TouchableOpacity, SafeAreaView, ActivityIndicator } from 'react-native';
import { ChevronLeft, Flame, Utensils, Clock, RefreshCw, ChefHat, Info } from 'lucide-react-native';
import useAuthStore from '../store/useAuthStore';
import axios from 'axios';

const API_URL = 'http://localhost:5000/api';

const DietScreen = ({ navigation }) => {
  const { token, user } = useAuthStore();
  const [loading, setLoading] = useState(true);
  const [dietData, setDietData] = useState(null);
  const [recipes, setRecipes] = useState([]);
  const [coachAssignment, setCoachAssignment] = useState(null);

  const fetchDiet = async () => {
    setLoading(true);
    try {
      const dashRes = await axios.get(`${API_URL}/trainee/dashboard`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setDietData(dashRes.data.diet);
      setCoachAssignment(dashRes.data.coachAssignment);

      const recipeRes = await axios.get(`${API_URL}/trainee/recipes`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setRecipes(recipeRes.data || []);
    } catch (err) {
      console.error('Error fetching diet:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDiet();
  }, []);

  const isPersonal = user?.trainingMode === 'PERSONAL_TRAINING';

  const renderCoachAssignedDiet = () => {
    const cd = coachAssignment?.diet;
    if (!cd) {
      return (
        <View className="bg-secondary p-8 rounded-3xl border border-gray-800 items-center py-12 mb-6">
          <Utensils color="#39FF14" size={48} opacity={0.5} />
          <Text className="text-white font-black text-lg mt-4 text-center">Diet Not Assigned Yet</Text>
          <Text className="text-muted text-sm mt-2 text-center">Your coach hasn't assigned a diet plan yet.</Text>
        </View>
      );
    }
    return (
      <View className="bg-secondary p-5 rounded-3xl border border-gray-800 mb-6">
        <View className="flex-row justify-between items-center mb-4">
          <Text className="text-primary font-bold text-xs uppercase tracking-widest">Coach Assigned Diet</Text>
          {cd.lastUpdated && (
            <Text className="text-muted text-[10px]">
              <Clock color="#666" size={10} /> {new Date(cd.lastUpdated).toLocaleDateString()}
            </Text>
          )}
        </View>
        <View className="flex-row justify-between mb-4">
          {[
            { label: 'Calories', value: cd.calories || 0, color: '#FF4500' },
            { label: 'Protein', value: `${cd.protein || 0}g`, color: '#39FF14' },
            { label: 'Carbs', value: `${cd.carbs || 0}g`, color: '#FFD700' },
            { label: 'Fats', value: `${cd.fats || 0}g`, color: '#00BFFF' }
          ].map((item) => (
            <View key={item.label} className="items-center w-[23%] bg-black/30 p-3 rounded-2xl border border-gray-900">
              <Text className="text-muted text-[8px] font-bold uppercase">{item.label}</Text>
              <Text className="text-white font-black text-lg mt-1" style={{ color: item.color }}>{item.value}</Text>
            </View>
          ))}
        </View>
        {cd.coachNotes ? (
          <View className="bg-black/30 p-4 rounded-2xl border border-gray-900">
            <Text className="text-muted text-[10px] font-bold uppercase mb-1">Coach Notes</Text>
            <Text className="text-white text-sm leading-5">{cd.coachNotes}</Text>
          </View>
        ) : null}
      </View>
    );
  };

  const renderRecipes = () => {
    if (!recipes.length) return null;
    const typeColors = {
      Breakfast: '#FFD700',
      Lunch: '#39FF14',
      Dinner: '#FF4500',
      Snack: '#00BFFF'
    };
    return (
      <View className="mb-6">
        <Text className="text-white text-xl font-black mb-4">Daily Meal Recommendations</Text>
        {recipes.map((recipe, idx) => (
          <View key={idx} className="bg-secondary p-5 rounded-3xl mb-4 border border-gray-800">
            <View className="flex-row justify-between items-center mb-3">
              <View className="flex-row items-center">
                <View className="bg-primary/20 p-2 rounded-xl mr-3" style={{ borderLeftColor: typeColors[recipe.type] || '#39FF14', borderLeftWidth: 3 }}>
                  <ChefHat color="#39FF14" size={18} />
                </View>
                <View>
                  <Text className="text-muted text-[10px] font-bold uppercase tracking-wider">{recipe.type}</Text>
                  <Text className="text-white text-lg font-black mt-0.5">{recipe.name}</Text>
                </View>
              </View>
            </View>

            <View className="flex-row justify-between mb-4 bg-black/30 p-3 rounded-2xl border border-gray-900">
              <View className="items-center">
                <Text className="text-muted text-[8px] font-bold">CALS</Text>
                <Text className="text-white font-bold text-sm">{recipe.calories}</Text>
              </View>
              <View className="items-center">
                <Text className="text-muted text-[8px] font-bold">PRO</Text>
                <Text className="text-white font-bold text-sm">{recipe.protein}g</Text>
              </View>
              <View className="items-center">
                <Text className="text-muted text-[8px] font-bold">CARBS</Text>
                <Text className="text-white font-bold text-sm">{recipe.carbs}g</Text>
              </View>
              <View className="items-center">
                <Text className="text-muted text-[8px] font-bold">FATS</Text>
                <Text className="text-white font-bold text-sm">{recipe.fats}g</Text>
              </View>
            </View>

            <Text className="text-muted text-[10px] font-bold uppercase mb-2">Ingredients</Text>
            {recipe.ingredients?.map((ing, i) => (
              <Text key={i} className="text-white text-xs ml-2 mb-1">• {ing}</Text>
            ))}

            <Text className="text-muted text-[10px] font-bold uppercase mt-3 mb-2">Instructions</Text>
            {recipe.steps?.map((step, i) => (
              <Text key={i} className="text-white text-xs ml-2 mb-1">{i + 1}. {step}</Text>
            ))}

            {recipe.prepTime && (
              <View className="flex-row items-center mt-3 bg-black/30 p-2 rounded-xl border border-gray-900 self-start">
                <Clock color="#39FF14" size={12} />
                <Text className="text-muted text-[10px] font-bold ml-1">{recipe.prepTime}</Text>
              </View>
            )}
          </View>
        ))}
      </View>
    );
  };

  const renderSupplements = () => {
    const sups = coachAssignment?.supplements;
    if (!sups || !sups.length) return null;
    return (
      <View className="mb-6">
        <Text className="text-white text-xl font-black mb-4">Supplements</Text>
        {sups.map((sup, idx) => (
          <View key={idx} className="bg-secondary p-5 rounded-3xl mb-3 border border-gray-800">
            <View className="flex-row items-center mb-2">
              <View className="bg-primary/20 p-2 rounded-xl mr-3">
                <Info color="#39FF14" size={18} />
              </View>
              <View className="flex-1">
                <Text className="text-white font-black text-lg">{sup.name}</Text>
                <Text className="text-muted text-xs">{sup.dosage} • {sup.timing}</Text>
              </View>
            </View>
            {sup.instructions ? (
              <Text className="text-white text-xs mt-2 leading-relaxed">{sup.instructions}</Text>
            ) : null}
          </View>
        ))}
      </View>
    );
  };

  return (
    <SafeAreaView className="flex-1 bg-black">
      <View className="flex-row justify-between items-center p-4 border-b border-gray-900 pt-6">
        <TouchableOpacity onPress={() => navigation.goBack()} className="bg-secondary p-3 rounded-full">
          <ChevronLeft color="white" size={20} />
        </TouchableOpacity>
        <Text className="text-white text-xl font-black">Diet & Nutrition</Text>
        <TouchableOpacity onPress={fetchDiet} className="bg-secondary p-3 rounded-full">
          <RefreshCw color="#39FF14" size={20} />
        </TouchableOpacity>
      </View>

      {loading ? (
        <View className="flex-1 justify-center items-center">
          <ActivityIndicator color="#39FF14" size="large" />
        </View>
      ) : (
        <ScrollView className="p-4">
          {isPersonal ? renderCoachAssignedDiet() : null}

          {renderRecipes()}

          {renderSupplements()}

          <View className="h-10" />
        </ScrollView>
      )}
    </SafeAreaView>
  );
};

export default DietScreen;
