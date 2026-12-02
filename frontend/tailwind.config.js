/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#EEF6FB',
          100: '#D9EAF5',
          500: '#245A81',
          600: '#1E4C6D',
          700: '#17365D',
          900: '#10243D',
        },
        mint: '#2F8F83',
        canvas: '#F5F7FA',
        ink: '#17212B',
        muted: '#61707D',
        line: '#E3E8ED',
      },
      boxShadow: {
        card: '0 1px 2px rgba(16, 36, 61, 0.04), 0 8px 24px rgba(16, 36, 61, 0.04)',
      },
    },
  },
  plugins: [],
}
