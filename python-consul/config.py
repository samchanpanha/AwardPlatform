import os
from dotenv import load_dotenv

# Load environment variables
load_dotenv()

class Config:
    # Consul Configuration
    CONSUL_HOST = os.getenv('CONSUL_HOST', 'localhost')
    CONSUL_PORT = int(os.getenv('CONSUL_PORT', 8500))
    CONSUL_TOKEN = os.getenv('CONSUL_TOKEN')
    CONSUL_SCHEME = os.getenv('CONSUL_SCHEME', 'http')
    CONSUL_VERIFY = os.getenv('CONSUL_VERIFY', 'false').lower() == 'true'

    # Service Configuration
    SERVICE_NAME = os.getenv('SERVICE_NAME', 'python-service')
    SERVICE_ID = os.getenv('SERVICE_ID', f'python-service-{os.getpid()}')
    SERVICE_HOST = os.getenv('SERVICE_HOST', 'localhost')
    SERVICE_PORT = int(os.getenv('SERVICE_PORT', 5000))

    # Health Check Configuration
    HEALTH_CHECK_PATH = os.getenv('HEALTH_CHECK_PATH', '/health')
    HEALTH_CHECK_INTERVAL = os.getenv('HEALTH_CHECK_INTERVAL', '10s')
    HEALTH_CHECK_TIMEOUT = os.getenv('HEALTH_CHECK_TIMEOUT', '5s')
    HEALTH_DEREGISTER_AFTER = os.getenv('HEALTH_DEREGISTER_AFTER', '30s')

    # Service Metadata
    SERVICE_TAGS = os.getenv('SERVICE_TAGS', 'python,api,flask').split(',')
    SERVICE_VERSION = os.getenv('SERVICE_VERSION', '1.0.0')
    SERVICE_ENVIRONMENT = os.getenv('ENVIRONMENT', 'development')

    # Flask Configuration
    FLASK_HOST = os.getenv('FLASK_HOST', '0.0.0.0')
    FLASK_PORT = int(os.getenv('FLASK_PORT', 5000))
    FLASK_DEBUG = os.getenv('FLASK_DEBUG', 'false').lower() == 'true'
    FLASK_SECRET_KEY = os.getenv('FLASK_SECRET_KEY', 'dev-secret-key-change-in-production')

    # Logging Configuration
    LOG_LEVEL = os.getenv('LOG_LEVEL', 'INFO')
    LOG_FORMAT = os.getenv('LOG_FORMAT', '%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    # Service Discovery Configuration
    DISCOVERY_SERVICE_NAME = os.getenv('DISCOVERY_SERVICE_NAME', 'java-backend')
    DISCOVERY_RETRY_ATTEMPTS = int(os.getenv('DISCOVERY_RETRY_ATTEMPTS', 3))
    DISCOVERY_RETRY_DELAY = float(os.getenv('DISCOVERY_RETRY_DELAY', 1.0))
    DISCOVERY_REQUEST_TIMEOUT = float(os.getenv('DISCOVERY_REQUEST_TIMEOUT', 5.0))

    # Circuit Breaker Configuration
    CIRCUIT_BREAKER_FAILURE_THRESHOLD = int(os.getenv('CIRCUIT_BREAKER_FAILURE_THRESHOLD', 5))
    CIRCUIT_BREAKER_RECOVERY_TIMEOUT = int(os.getenv('CIRCUIT_BREAKER_RECOVERY_TIMEOUT', 60))

    @classmethod
    def get_consul_url(cls):
        """Get the full Consul URL"""
        return f"{cls.CONSUL_SCHEME}://{cls.CONSUL_HOST}:{cls.CONSUL_PORT}"

    @classmethod
    def get_service_url(cls):
        """Get the service URL"""
        return f"http://{cls.SERVICE_HOST}:{cls.SERVICE_PORT}"

    @classmethod
    def is_development(cls):
        """Check if running in development mode"""
        return cls.SERVICE_ENVIRONMENT.lower() == 'development'

    @classmethod
    def is_production(cls):
        """Check if running in production mode"""
        return cls.SERVICE_ENVIRONMENT.lower() == 'production'