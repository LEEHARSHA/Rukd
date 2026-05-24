# RUKD Fitness Coach (LG Fitness)

Production-ready cross-platform fitness application for Trainers and Trainees.

## Tech Stack
- **Frontend**: React Native + Expo, NativeWind, Zustand, Reanimated
- **Backend**: Node.js + Express, MongoDB, JWT
- **Database**: MongoDB

## Features
- **Strict Role-Based Access**: Entirely different UI for Trainers and Trainees.
- **Verification Flow**: Trainers must be verified before onboarding trainees.
- **Auth Code System**: Trainees login via unique RUKD-XXXX-XXXX codes.
- **Access Control**: Trainers can revoke/suspend trainee access instantly.
- **Smart Dashboard**: Personalized workout and nutrition tracking.

## Setup Instructions

### Backend
1. `cd backend`
2. `npm install`
3. Create `.env` file:
   ```
   PORT=5000
   MONGO_URI=your_mongodb_uri
   JWT_SECRET=your_secret_key
   ```
4. `npm run dev`

### Frontend
1. `cd frontend`
2. `npm install`
3. Update `API_URL` in `src/store/useAuthStore.js` to your machine's IP.
4. `npx expo start`

## Project Structure
- `/backend`: Express API, Mongoose models, and controllers.
- `/frontend`: React Native Expo app with Tailwind CSS (NativeWind).
