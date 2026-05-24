import React, { useEffect } from 'react';
import { View, Text, TouchableOpacity, Dimensions } from 'react-native';
import * as Animatable from 'react-native-animatable';
import { LinearGradient } from 'expo-linear-gradient';
import { ChevronRight } from 'lucide-react-native';

const { width, height } = Dimensions.get('window');

const SplashScreen = ({ navigation }) => {
  return (
    <View className="flex-1 bg-black">
      <View className="flex-[2] justify-center items-center">
        <Animatable.Image
          animation="bounceIn"
          duration={1500}
          source={{ uri: 'https://via.placeholder.com/150' }} // Replace with logo
          style={{ width: width * 0.4, height: width * 0.4 }}
          resizeMode="contain"
        />
        <Animatable.Text
          animation="fadeInUp"
          className="text-white text-4xl font-bold mt-4 tracking-widest"
        >
          RUKD <Text className="text-primary">FITNESS</Text>
        </Animatable.Text>
        <Animatable.Text
          animation="fadeInUp"
          delay={500}
          className="text-muted text-lg mt-2"
        >
          Your Elite Digital Coach
        </Animatable.Text>
      </View>

      <Animatable.View
        animation="fadeInUpBig"
        className="flex-1 bg-secondary rounded-t-[40px] p-8 justify-around"
      >
        <View>
          <Text className="text-white text-2xl font-semibold">Join the Elite</Text>
          <Text className="text-muted mt-2">Personalized training, nutrition, and coaching in your pocket.</Text>
        </View>

        <View className="space-y-4">
          <TouchableOpacity
            onPress={() => navigation.navigate('TraineeLogin')}
            className="bg-primary flex-row items-center justify-center p-4 rounded-2xl"
          >
            <Text className="text-black font-bold text-lg mr-2">I AM A TRAINEE</Text>
            <ChevronRight color="black" size={24} />
          </TouchableOpacity>

          <TouchableOpacity
            onPress={() => navigation.navigate('TrainerLogin')}
            className="border-2 border-primary items-center justify-center p-4 rounded-2xl"
          >
            <Text className="text-primary font-bold text-lg">TRAINER LOGIN</Text>
          </TouchableOpacity>
        </View>
      </Animatable.View>
    </View>
  );
};

export default SplashScreen;
