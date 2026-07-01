const express = require('express');
const dotenv = require('dotenv');
const cors = require('cors');
const path = require('path');
const connectDB = require('./config/db');

// Load env vars
dotenv.config();

// Connect to database
connectDB();

const app = express();

// Body parser
app.use(express.json());

// Enable CORS
const corsOptions = {
  origin: process.env.ALLOWED_ORIGINS ? process.env.ALLOWED_ORIGINS.split(',') : '*',
  credentials: true,
  optionsSuccessStatus: 200
};
app.use(cors(corsOptions));

// Static uploads
app.use(
  '/uploads',
  express.static(
    path.join(__dirname, 'uploads')
  )
);

// Routes
app.use(
  '/api/auth',
  require('./routes/authRoutes')
);

app.use(
  '/api/trainer',
  require('./routes/trainerRoutes')
);

app.use(
  '/api/coach',
  require('./routes/coachRoutes')
);


app.use(
  '/api/trainee',
  require('./routes/traineeRoutes')
);

app.use(
  '/api/trainee/nutrition',
  require('./routes/nutritionRoutes')
);

app.use(
  '/api/trainee/workout',
  require('./routes/workoutRoutes')
);

app.use(
  '/api/admin',
  require('./routes/adminRoutes')
);

// Test route (Health check)
app.get('/', (req, res) => {
    res.json({
        status: "online",
        service: "Anup Fitness Backend"
    });
});

const PORT = process.env.PORT || 5000;

const server = app.listen(
    PORT,
    () => {
        console.log(
            `Server running on port ${PORT}`
        );
    }
);

// Add production error handling
// Handle uncaught exceptions
process.on('uncaughtException', (err) => {
    console.error(`Uncaught Exception: ${err.message}`);
    process.exit(1);
});

// Handle unhandled promise rejections
process.on('unhandledRejection', (err, promise) => {
    console.error(`Unhandled Promise Rejection: ${err.message}`);
});
