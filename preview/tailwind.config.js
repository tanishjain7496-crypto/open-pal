/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        ivory: "#FFFCF5",
        ink: "#17130F",
        taupe: "#82766A",
        warmYellow: "#FFD700",
        honeyAmber: "#FFAE00",
        marigold: "#FF8C00",
        sunset: "#FF6B35",
        apricot: "#FFB84C",
      },
      fontFamily: {
        sans: [
          "-apple-system",
          "BlinkMacSystemFont",
          '"SF Pro Display"',
          '"Plus Jakarta Sans"',
          '"Segoe UI"',
          "sans-serif",
        ],
      },
      boxShadow: {
        soft: "0 20px 50px -15px rgba(23, 19, 15, 0.08)",
        card: "0 8px 30px -8px rgba(23, 19, 15, 0.06)",
        warmGlow: "0 16px 40px -12px rgba(255, 140, 0, 0.22)",
      },
    },
  },
  plugins: [],
};
