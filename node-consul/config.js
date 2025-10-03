require('dotenv').config();

const config = {
  consul: {
    host: process.env.CONSUL_HOST || 'localhost',
    port: process.env.CONSUL_PORT || 8500,
    secure: process.env.CONSUL_SECURE === 'true' || false,
    token: process.env.CONSUL_TOKEN || null
  },

  service: {
    name: process.env.SERVICE_NAME || 'node-service',
    id: process.env.SERVICE_ID || `node-service-${Date.now()}`,
    port: process.env.SERVICE_PORT || 3000,
    address: process.env.SERVICE_ADDRESS || 'localhost',
    healthCheck: {
      path: process.env.HEALTH_CHECK_PATH || '/health',
      interval: process.env.HEALTH_CHECK_INTERVAL || '10s',
      timeout: process.env.HEALTH_CHECK_TIMEOUT || '5s',
      deregisterAfter: process.env.HEALTH_DEREGISTER_AFTER || '30s'
    },
    tags: (process.env.SERVICE_TAGS || 'nodejs,api').split(','),
    meta: {
      version: process.env.SERVICE_VERSION || '1.0.0',
      environment: process.env.NODE_ENV || 'development'
    }
  },

  server: {
    port: process.env.PORT || 3000,
    host: process.env.HOST || '0.0.0.0'
  },

  logging: {
    level: process.env.LOG_LEVEL || 'info',
    format: process.env.LOG_FORMAT || 'combined'
  },

  discovery: {
    serviceName: process.env.DISCOVERY_SERVICE_NAME || 'java-backend',
    retryAttempts: parseInt(process.env.DISCOVERY_RETRY_ATTEMPTS) || 3,
    retryDelay: parseInt(process.env.DISCOVERY_RETRY_DELAY) || 1000
  }
};

module.exports = config;