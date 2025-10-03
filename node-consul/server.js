const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const morgan = require('morgan');
const consul = require('consul');
const winston = require('winston');
const axios = require('axios');
const config = require('./config');

// Initialize Express app
const app = express();
const PORT = config.server.port;

// Initialize Consul client
const consulClient = new consul({
  host: config.consul.host,
  port: config.consul.port,
  secure: config.consul.secure,
  defaults: {
    token: config.consul.token
  }
});

// Setup Winston logger
const logger = winston.createLogger({
  level: config.logging.level,
  format: winston.format.combine(
    winston.format.timestamp(),
    winston.format.errors({ stack: true }),
    winston.format.json()
  ),
  defaultMeta: { service: config.service.name },
  transports: [
    new winston.transports.File({ filename: 'logs/error.log', level: 'error' }),
    new winston.transports.File({ filename: 'logs/combined.log' }),
  ],
});

// Add console logging in development
if (process.env.NODE_ENV !== 'production') {
  logger.add(new winston.transports.Console({
    format: winston.format.simple(),
  }));
}

// Middleware
app.use(helmet());
app.use(cors());
app.use(morgan(config.logging.format));
app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// Health check endpoint
app.get('/health', (req, res) => {
  res.status(200).json({
    status: 'UP',
    service: config.service.name,
    timestamp: new Date().toISOString(),
    uptime: process.uptime(),
    version: config.service.meta.version
  });
});

// API endpoints
app.get('/api/info', (req, res) => {
  res.json({
    service: config.service.name,
    version: config.service.meta.version,
    environment: config.service.meta.environment,
    timestamp: new Date().toISOString()
  });
});

// Service discovery endpoint
app.get('/api/discover/:serviceName', async (req, res) => {
  try {
    const { serviceName } = req.params;

    logger.info(`Discovering service: ${serviceName}`);

    // Get service instances from Consul
    const services = await consulClient.health.service(serviceName);

    if (services.length === 0) {
      return res.status(404).json({
        error: 'Service not found',
        service: serviceName
      });
    }

    // Extract healthy service instances
    const healthyServices = services.filter(service => service.Checks.every(check => check.Status === 'passing'));

    if (healthyServices.length === 0) {
      return res.status(503).json({
        error: 'No healthy instances found',
        service: serviceName
      });
    }

    // Return service information
    const serviceInfo = healthyServices.map(service => ({
      id: service.Service.ID,
      name: service.Service.Service,
      address: service.Service.Address,
      port: service.Service.Port,
      tags: service.Service.Tags,
      meta: service.Service.Meta
    }));

    res.json({
      service: serviceName,
      instances: serviceInfo,
      total: serviceInfo.length
    });

  } catch (error) {
    logger.error('Service discovery error:', error);
    res.status(500).json({
      error: 'Internal server error',
      message: error.message
    });
  }
});

// Call service endpoint
app.post('/api/call/:serviceName/:path(*)', async (req, res) => {
  try {
    const { serviceName, path } = req.params;
    const { method = 'GET', data } = req.body;

    logger.info(`Calling service: ${serviceName}/${path}`);

    // Discover service instances
    const services = await consulClient.health.service(serviceName);

    if (services.length === 0) {
      return res.status(404).json({
        error: 'Service not found',
        service: serviceName
      });
    }

    // Get the first healthy instance
    const healthyServices = services.filter(service => service.Checks.every(check => check.Status === 'passing'));

    if (healthyServices.length === 0) {
      return res.status(503).json({
        error: 'No healthy instances found',
        service: serviceName
      });
    }

    const service = healthyServices[0];
    const serviceUrl = `http://${service.Service.Address}:${service.Service.Port}/${path}`;

    // Make HTTP request to the service
    const response = await axios({
      method: method.toLowerCase(),
      url: serviceUrl,
      data: data,
      headers: {
        'Content-Type': 'application/json',
        'User-Agent': `${config.service.name}/${config.service.meta.version}`
      },
      timeout: 5000
    });

    res.json({
      service: serviceName,
      path: path,
      status: response.status,
      data: response.data
    });

  } catch (error) {
    logger.error('Service call error:', error);
    res.status(error.response?.status || 500).json({
      error: 'Service call failed',
      message: error.message,
      service: req.params.serviceName
    });
  }
});

// Error handling middleware
app.use((error, req, res, next) => {
  logger.error('Unhandled error:', error);
  res.status(500).json({
    error: 'Internal server error',
    message: error.message
  });
});

// 404 handler
app.use('*', (req, res) => {
  res.status(404).json({
    error: 'Not found',
    path: req.originalUrl,
    method: req.method
  });
});

// Service registration function
async function registerService() {
  try {
    const serviceDefinition = {
      id: config.service.id,
      name: config.service.name,
      address: config.service.address,
      port: config.service.port,
      tags: config.service.tags,
      meta: config.service.meta,
      check: {
        http: `http://${config.service.address}:${config.service.port}${config.service.healthCheck.path}`,
        interval: config.service.healthCheck.interval,
        timeout: config.service.healthCheck.timeout,
        deregistercriticalserviceafter: config.service.healthCheck.deregisterAfter
      }
    };

    await consulClient.agent.service.register(serviceDefinition);
    logger.info(`Service registered with Consul: ${config.service.name} (${config.service.id})`);

  } catch (error) {
    logger.error('Service registration failed:', error);
    process.exit(1);
  }
}

// Service deregistration function
async function deregisterService() {
  try {
    await consulClient.agent.service.deregister(config.service.id);
    logger.info(`Service deregistered from Consul: ${config.service.id}`);
  } catch (error) {
    logger.error('Service deregistration failed:', error);
  }
}

// Graceful shutdown
process.on('SIGTERM', async () => {
  logger.info('SIGTERM received, shutting down gracefully');
  await deregisterService();
  process.exit(0);
});

process.on('SIGINT', async () => {
  logger.info('SIGINT received, shutting down gracefully');
  await deregisterService();
  process.exit(0);
});

// Start server
async function startServer() {
  try {
    // Register service with Consul
    await registerService();

    // Start HTTP server
    app.listen(PORT, config.server.host, () => {
      logger.info(`${config.service.name} listening on ${config.server.host}:${PORT}`);
      logger.info(`Health check available at http://${config.service.address}:${PORT}/health`);
    });

  } catch (error) {
    logger.error('Failed to start server:', error);
    process.exit(1);
  }
}

// Handle unhandled promise rejections
process.on('unhandledRejection', (reason, promise) => {
  logger.error('Unhandled Rejection at:', promise, 'reason:', reason);
  process.exit(1);
});

// Start the server
startServer();

module.exports = app;