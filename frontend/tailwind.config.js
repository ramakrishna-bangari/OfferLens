export default {
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#070B16',
          900: '#0B1020',
          800: '#121931',
          700: '#1B2547',
        },
        brand: {
          indigo: '#6366F1',
          teal: '#14B8A6',
          danger: '#EF4444',
          warn: '#F59E0B',
        },
      },
    },
  },
  plugins: [],
};
