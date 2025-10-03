package com.award.common.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class DiscoveryService {

    private final DiscoveryClient discoveryClient;
    private final RestTemplate restTemplate;

    @Value("${service.discovery.type:eureka}")
    private String discoveryType;

    public DiscoveryService(DiscoveryClient discoveryClient, RestTemplate restTemplate) {
        this.discoveryClient = discoveryClient;
        this.restTemplate = restTemplate;
    }

    public List<ServiceInstance> getServiceInstances(String serviceId) {
        log.debug("Getting service instances for: {} using discovery type: {}", serviceId, discoveryType);
        return discoveryClient.getInstances(serviceId);
    }

    public Optional<ServiceInstance> getServiceInstance(String serviceId) {
        List<ServiceInstance> instances = getServiceInstances(serviceId);
        if (instances.isEmpty()) {
            log.warn("No instances found for service: {}", serviceId);
            return Optional.empty();
        }
        return Optional.of(instances.get(0));
    }

    public String getServiceUrl(String serviceId) {
        return getServiceInstance(serviceId)
                .map(instance -> instance.getUri().toString())
                .orElseThrow(() -> new RuntimeException("Service not found: " + serviceId));
    }

    public String getServiceUrl(String serviceId, String path) {
        String baseUrl = getServiceUrl(serviceId);
        return baseUrl + (path.startsWith("/") ? path : "/" + path);
    }

    public <T> T callService(String serviceId, String path, Class<T> responseType) {
        String url = getServiceUrl(serviceId, path);
        log.debug("Calling service: {} at URL: {}", serviceId, url);
        return restTemplate.getForObject(url, responseType);
    }

    public <T> T callServiceWithBody(String serviceId, String path, Object requestBody,
                                   Class<T> responseType, String httpMethod) {
        String url = getServiceUrl(serviceId, path);
        log.debug("Calling service: {} at URL: {} with method: {}", serviceId, url, httpMethod);

        if ("POST".equalsIgnoreCase(httpMethod)) {
            return restTemplate.postForObject(url, requestBody, responseType);
        } else if ("PUT".equalsIgnoreCase(httpMethod)) {
            restTemplate.put(url, requestBody);
            return null;
        } else {
            throw new UnsupportedOperationException("HTTP method not supported: " + httpMethod);
        }
    }
}