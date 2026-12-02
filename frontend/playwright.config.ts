import { defineConfig, devices } from '@playwright/test'

export default defineConfig({
  testDir: './runtime-tests',
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 60_000,
  expect: { timeout: 10_000 },
  reporter: [['list'], ['json', { outputFile: 'runtime-validation-results.json' }]],
  webServer: [
    {
      command: 'mvn -f ../backend/pom.xml spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"',
      url: 'http://localhost:8081/actuator/health',
      reuseExistingServer: true,
      timeout: 120_000,
      env: {
        GOOGLE_CLIENT_ID: '',
        GOOGLE_CLIENT_SECRET: '',
        RESEND_API_KEY: '',
      },
    },
    {
      command: 'npm run dev',
      url: 'http://localhost:5173',
      reuseExistingServer: true,
      timeout: 60_000,
      env: { VITE_API_URL: 'http://localhost:8081/api/v1' },
    },
  ],
  use: {
    baseURL: 'http://localhost:5173',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    ...devices['Desktop Chrome'],
  },
})
