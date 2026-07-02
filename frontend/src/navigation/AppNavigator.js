import React from 'react';
import { NavigationContainer } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import useAuthStore from '../store/useAuthStore';

// Screens
import SplashScreen from '../screens/SplashScreen';
import TrainerLoginScreen from '../screens/TrainerLoginScreen';
import TraineeLoginScreen from '../screens/TraineeLoginScreen';
import TrainerDashboard from '../screens/TrainerDashboard';
import TraineeDashboard from '../screens/TraineeDashboard';
import TrainerVerificationScreen from '../screens/TrainerVerificationScreen';
import CreateTraineeScreen from '../screens/CreateTraineeScreen';
import OnboardingScreen from '../screens/OnboardingScreen';
import WorkoutScreen from '../screens/WorkoutScreen';
import ExerciseScreen from '../screens/ExerciseScreen';
import DietScreen from '../screens/DietScreen';
import TraineeDetailScreen from '../screens/TraineeDetailScreen';

const Stack = createNativeStackNavigator();

const AppNavigator = () => {
  const { user, token } = useAuthStore();

  return (
    <NavigationContainer>
      <Stack.Navigator screenOptions={{ headerShown: false }}>
        {!token ? (
          <>
            <Stack.Screen name="Splash" component={SplashScreen} />
            <Stack.Screen name="TrainerLogin" component={TrainerLoginScreen} />
            <Stack.Screen name="TraineeLogin" component={TraineeLoginScreen} />
          </>
        ) : (
          <>
            {user?.role === 'trainer' ? (
              <>
                {user?.status === 'Pending' ? (
                   <Stack.Screen name="TrainerVerification" component={TrainerVerificationScreen} />
                ) : (
                  <>
                    <Stack.Screen name="TrainerDashboard" component={TrainerDashboard} />
                    <Stack.Screen name="CreateTrainee" component={CreateTraineeScreen} />
                    <Stack.Screen name="TraineeDetail" component={TraineeDetailScreen} />
                  </>
                )}
              </>
            ) : (
              <>
                {user?.trainingMode === 'SELF_GUIDED' && !user?.onboardingCompleted ? (
                  <Stack.Screen name="Onboarding" component={OnboardingScreen} />
                ) : (
                  <>
                    <Stack.Screen name="TraineeDashboard" component={TraineeDashboard} />
                    <Stack.Screen name="WorkoutScreen" component={WorkoutScreen} />
                    <Stack.Screen name="ExerciseScreen" component={ExerciseScreen} />
                    <Stack.Screen name="DietScreen" component={DietScreen} />
                  </>
                )}
              </>
            )}
          </>
        )}
      </Stack.Navigator>
    </NavigationContainer>
  );
};

export default AppNavigator;
