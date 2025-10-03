const consul = require('consul');
const axios = require('axios');
const winston = require('winston');
const config = require('./config');

// Initialize Consul client
const consulClient = new consul({
  host: config.consul.host,
  port: config.consul.port,
  secure: config.consul.secure,
  defaults: {
    token: config.consul.token
  }
});

// Setup logger
const logger = winston.createLogger({
  level: 'info',
  format: winston.format.combine(
    winston.format.timestamp(),
    winston.format.json()
  ),
  transports: [
    new winston.transports.Console(),
    new winston.transports.File({ filename: 'logs/client.log' })
  ]
});

class ServiceDiscoveryClient {
  constructor() {
    this.serviceCache = new Map();
    this.cacheTimeout = 30000; // 30 seconds
  }

  // Discover services with caching
  async discoverService(serviceName) {
    try {
      logger.info(`Discovering service: ${serviceName}`);

      // Check cache first
      const cached = this.serviceCache.get(serviceName);
      if (cached && (Date.now() - cached.timestamp) < this.cacheTimeout) {
        logger.info(`Using cached service info for: ${serviceName}`);
        return cached.services;
      }

      // Query Consul for service instances
      const services = await consulClient.health.service(serviceName);

      if (services.length === 0) {
        throw new Error(`Service '${serviceName}' not found`);
      }

      // Filter healthy services
      const healthyServices = services.filter(service =>
        service.Checks.every(check => check.Status === 'passing')
      );

      if (healthyServices.length === 0) {
        throw new Error(`No healthy instances found for service: ${serviceName}`);
      }

      // Extract service information
      const serviceInfo = healthyServices.map(service => ({
        id: service.Service.ID,
        name: service.Service.Service,
        address: service.Service.Address,
        port: service.Service.Port,
        tags: service.Service.Tags,
        meta: service.Service.Meta
      }));

      // Cache the result
      this.serviceCache.set(serviceName, {
        services: serviceInfo,
        timestamp: Date.now()
      });

      logger.info(`Found ${serviceInfo.length} healthy instances for service: ${serviceName}`);
      return serviceInfo;

    } catch (error) {
      logger.error(`Service discovery failed for ${serviceName}:`, error.message);
      throw error;
    }
  }

  // Get a specific service instance (round-robin)
  async getServiceInstance(serviceName) {
    const services = await this.discoverService(serviceName);

    if (services.length === 0) {
      throw new Error(`No instances available for service: ${serviceName}`);
    }

    // Simple round-robin (in production, use consistent hashing)
    const instanceIndex = Math.floor(Date.now() / 1000) % services.length;
    const instance = services[instanceIndex];

    logger.info(`Selected service instance: ${instance.name} at ${instance.address}:${instance.port}`);
    return instance;
  }

  // Call a service with retry logic
  async callService(serviceName, path, options = {}) {
    const maxRetries = config.discovery.retryAttempts;
    const retryDelay = config.discovery.retryDelay;

    for (let attempt = 1; attempt <= maxRetries; attempt++) {
      try {
        const instance = await this.getServiceInstance(serviceName);
        const url = `http://${instance.address}:${instance.port}/${path}`;

        logger.info(`Calling service (${attempt}/${maxRetries}): ${serviceName} at ${url}`);

        const response = await axios({
          method: options.method || 'GET',
          url: url,
          data: options.data,
          headers: {
            'Content-Type': 'application/json',
            'User-Agent': 'NodeConsulClient/1.0.0',
            ...options.headers
          },
          timeout: options.timeout || 5000
        });

        logger.info(`Service call successful: ${serviceName} - Status: ${response.status}`);
        return {
          status: response.status,
          data: response.data,
          instance: instance
        };

      } catch (error) {
        logger.warn(`Service call attempt ${attempt}/${maxRetries} failed for ${serviceName}:`, error.message);

        if (attempt === maxRetries) {
          throw new Error(`Service call failed after ${maxRetries} attempts: ${error.message}`);
        }

        // Wait before retry
        await new Promise(resolve => setTimeout(resolve, retryDelay));
      }
    }
  }

  // Watch for service changes
  watchService(serviceName, callback) {
    logger.info(`Setting up watch for service: ${serviceName}`);

    const watcher = consulClient.watch({
      method: consulClient.health.service,
      options: { service: serviceName }
    });

    watcher.on('change', (services) => {
      logger.info(`Service ${serviceName} changed, ${services.length} instances`);
      callback(services);
    });

    watcher.on('error', (error) => {
      logger.error(`Watch error for service ${serviceName}:`, error);
    });

    return watcher;
  }

  // Clear service cache
  clearCache() {
    this.serviceCache.clear();
    logger.info('Service cache cleared');
  }
}

// Example usage and testing
async function demonstrateServiceDiscovery() {
  const client = new ServiceDiscoveryClient();

  try {
    logger.info('=== Node.js Consul Service Discovery Demo ===');

    // 1. Discover available services
    logger.info('\n1. Discovering services...');
    const services = await consulClient.catalog.services();
    logger.info('Available services:', Object.keys(services));

    // 2. Get service instances
    logger.info('\n2. Getting service instances...');
    const instances = await client.discoverService('node-service');
    logger.info(`Found ${instances.length} instances`);

    // 3. Call service health endpoint
    logger.info('\n3. Calling service health endpoint...');
    const healthResponse = await client.callService('node-service', 'health');
    logger.info('Health response:', healthResponse.data);

    // 4. Call service info endpoint
    logger.info('\n4. Calling service info endpoint...');
    const infoResponse = await client.callService('node-service', 'api/info');
    logger.info('Info response:', infoResponse.data);

    // 5. Demonstrate service watching
    logger.info('\n5. Setting up service watcher...');
    const watcher = client.watchService('node-service', (services) => {
      logger.info(`Service changed! ${services.length} instances available`);
    });

    // Stop watching after 30 seconds
    setTimeout(() => {
      watcher.end();
      logger.info('Stopped watching service');
    }, 30000);

  } catch (error) {
    logger.error('Demo failed:', error.message);
  }
}

// Run demo if this file is executed directly
if (require.main === module) {
  demonstrateServiceDiscovery();
}

module.exports = ServiceDiscoveryClient;