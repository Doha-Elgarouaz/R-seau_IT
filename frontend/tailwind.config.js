/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
      colors: {
        emsi: {
          50: '#eef4ff',
          100: '#d9e6ff',
          200: '#bcd4ff',
          500: '#3b6df6',
          600: '#2451e6',
          700: '#1b3ec2',
        },
      },
    },
  },
  plugins: [],
}
