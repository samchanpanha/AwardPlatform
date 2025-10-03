#!/usr/bin/env python3
"""
Python Flask service with Consul service discovery
"""

import os
import sys
import json
import time
import signal
import logging
import threading
from datetime import datetime
from flask import Flask, jsonify, request
from flask_cors import CORS
import consul
import requests
from retrying import retry
import structlog
from config import Config

# Configure structured logging
structlog.configure(
    processors=[
        structlog.stdlib.filter_by_level,
        structlog.stdlib.add_logger_name,
        structlog.stdlib.add_log_level,
        structlog.stdlib.PositionalArgumentsFormatter(),
        structlog.processors.TimeStamper(fmt="iso"),
        structlog.processors.StackInfoRenderer(),
        structlog.processors.format_exc_info,
        structlog.processors.UnicodeDecoder(),
        structlog.processors.JSONRenderer()
    ],
    context_class=dict,
    logger_factory=structlog.stdlib.LoggerFactory(),
    wrapper_class=structlog.stdlib.BoundLogger,
    cache_logger_on_first_use=True,
)

logger = structlog.get_logger()

class ConsulServiceManager:
    """Manages service registration and discovery with Consul"""

    def __init__(self):
        self.consul_client = consul.Consul(
            host=Config.CONSUL_HOST,
            port=Config.CONSUL_PORT,
            token=Config.CONSUL_TOKEN,
            scheme=Config.CONSUL_SCHEME,
            verify=Config.CONSUL_VERIFY
        )
        self.service_id = Config.SERVICE_ID
        self.registered = False

    def register_service(self):
        """Register service with Consul"""
        try:
            # Check if service is already registered
            services = self.consul_client.agent.services()
            if self.service_id in services:
                logger.info("Service already registered", service_id=self.service_id)
                self.registered = True
                return

            service_definition = {
                "id": self.service_id,
                "name": Config.SERVICE_NAME,
                "address": Config.SERVICE_HOST,
                "port": Config.SERVICE_PORT,
                "tags": Config.SERVICE_TAGS,
                "meta": {
                    "version": Config.SERVICE_VERSION,
                    "environment": Config.SERVICE_ENVIRONMENT
                },
                "check": {
                    "http": f"http://{Config.SERVICE_HOST}:{Config.SERVICE_PORT}{Config.HEALTH_CHECK_PATH}",
                    "interval": Config.HEALTH_CHECK_INTERVAL,
                    "timeout": Config.HEALTH_CHECK_TIMEOUT,
                    "deregistercriticalserviceafter": Config.HEALTH_DEREGISTER_AFTER
                }
            }

            self.consul_client.agent.service.register(
                name=Config.SERVICE_NAME,
                service_id=self.service_id,
                address=Config.SERVICE_HOST,
                port=Config.SERVICE_PORT,
                tags=Config.SERVICE_TAGS,
                meta=service_definition["meta"],
                check=service_definition["check"]
            )

            self.registered = True
            logger.info("Service registered successfully",
                       service_id=self.service_id,
                       service_name=Config.SERVICE_NAME)

        except Exception as e:
            logger.error("Failed to register service", error=str(e))
            raise

    def deregister_service(self):
        """Deregister service from Consul"""
        try:
            if self.registered:
                self.consul_client.agent.service.deregister(self.service_id)
                logger.info("Service deregistered", service_id=self.service_id)
        except Exception as e:
            logger.error("Failed to deregister service", error=str(e))

    @retry(stop_max_attempt_number=3, wait_fixed=1000)
    def discover_service(self, service_name):
        """Discover healthy service instances"""
        try:
            # Get service health
            _, services = self.consul_client.health.service(service_name, passing=True)

            if not services:
                raise ValueError(f"No healthy instances found for service: {service_name}")

            # Extract service information
            instances = []
            for service in services:
                instances.append({
                    "id": service["Service"]["ID"],
                    "name": service["Service"]["Service"],
                    "address": service["Service"]["Address"],
                    "port": service["Service"]["Port"],
                    "tags": service["Service"]["Tags"],
                    "meta": service["Service"]["Meta"]
                })

            logger.info("Service discovery successful",
                       service=service_name,
                       instances=len(instances))

            return instances

        except Exception as e:
            logger.error("Service discovery failed", service=service_name, error=str(e))
            raise

    def get_service_instance(self, service_name):
        """Get a service instance (round-robin)"""
        instances = self.discover_service(service_name)

        if not instances:
            raise ValueError(f"No instances available for service: {service_name}")

        # Simple round-robin selection
        instance_index = int(time.time()) % len(instances)
        instance = instances[instance_index]

        logger.info("Selected service instance",
                   service=service_name,
                   instance=instance["id"])

        return instance

# Initialize Flask app
app = Flask(__name__)
CORS(app)

# Configure Flask
app.config['SECRET_KEY'] = Config.FLASK_SECRET_KEY

# Initialize Consul service manager
consul_manager = ConsulServiceManager()

@app.route('/health', methods=['GET'])
def health_check():
    """Health check endpoint"""
    return jsonify({
        "status": "healthy",
        "service": Config.SERVICE_NAME,
        "version": Config.SERVICE_VERSION,
        "timestamp": datetime.utcnow().isoformat(),
        "uptime": time.time()
    })

@app.route('/api/info', methods=['GET'])
def service_info():
    """Service information endpoint"""
    return jsonify({
        "service": Config.SERVICE_NAME,
        "version": Config.SERVICE_VERSION,
        "environment": Config.SERVICE_ENVIRONMENT,
        "consul_url": Config.get_consul_url(),
        "timestamp": datetime.utcnow().isoformat()
    })

@app.route('/api/discover/<service_name>', methods=['GET'])
def discover_service(service_name):
    """Discover service instances"""
    try:
        instances = consul_manager.discover_service(service_name)
        return jsonify({
            "service": service_name,
            "instances": instances,
            "total": len(instances)
        })
    except Exception as e:
        logger.error("Discovery request failed", service=service_name, error=str(e))
        return jsonify({"error": str(e)}), 500

@app.route('/api/call/<service_name>/<path>', methods=['GET', 'POST', 'PUT', 'DELETE'])
def call_service(service_name, path):
    """Call another service through service discovery"""
    try:
        # Get service instance
        instance = consul_manager.get_service_instance(service_name)
        service_url = f"http://{instance['address']}:{instance['port']}/{path}"

        # Prepare request
        headers = {
            'Content-Type': 'application/json',
            'User-Agent': f'PythonConsulClient/{Config.SERVICE_VERSION}'
        }

        # Forward the request
        response = requests.request(
            method=request.method,
            url=service_url,
            headers=headers,
            json=request.get_json() if request.is_json else None,
            params=request.args,
            timeout=Config.DISCOVERY_REQUEST_TIMEOUT
        )

        return jsonify({
            "service": service_name,
            "path": path,
            "status": response.status_code,
            "data": response.json() if response.headers.get('content-type', '').startswith('application/json') else response.text,
            "instance": instance
        })

    except Exception as e:
        logger.error("Service call failed", service=service_name, path=path, error=str(e))
        return jsonify({"error": str(e)}), 500

@app.errorhandler(404)
def not_found(error):
    return jsonify({"error": "Not found", "path": request.path}), 404

@app.errorhandler(500)
def internal_error(error):
    return jsonify({"error": "Internal server error", "message": str(error)}), 500

def signal_handler(signum, frame):
    """Handle shutdown signals"""
    logger.info("Received signal, shutting down gracefully", signal=signum)
    consul_manager.deregister_service()
    sys.exit(0)

def start_service():
    """Start the Flask service"""
    try:
        # Register service with Consul
        consul_manager.register_service()

        # Setup signal handlers
        signal.signal(signal.SIGTERM, signal_handler)
        signal.signal(signal.SIGINT, signal_handler)

        # Start Flask server
        logger.info("Starting Flask server",
                   host=Config.FLASK_HOST,
                   port=Config.FLASK_PORT)

        app.run(
            host=Config.FLASK_HOST,
            port=Config.FLASK_PORT,
            debug=Config.FLASK_DEBUG,
            use_reloader=False
        )

    except Exception as e:
        logger.error("Failed to start service", error=str(e))
        consul_manager.deregister_service()
        sys.exit(1)

if __name__ == '__main__':
    start_service()