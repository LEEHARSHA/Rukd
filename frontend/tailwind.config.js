/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./App.{js,jsx,ts,tsx}", "./src/**/*.{js,jsx,ts,tsx}"],
  theme: {
    extend: {
      colors: {
        primary: "#39FF14", // Neon Green
        secondary: "#1A1A1A", // Charcoal
        background: "#000000", // Black
        surface: "#121212",
        text: "#FFFFFF",
        muted: "#A0A0A0",
      },
    },
  },
  plugins: [],
}
