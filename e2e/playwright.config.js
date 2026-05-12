module.exports = {
  testDir: './playwright',
  timeout: 30000,
  use: {
    baseURL: process.env.LMS_BASE_URL || 'http://localhost:4200',
    trace: 'retain-on-failure'
  }
};

