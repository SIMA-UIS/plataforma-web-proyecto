package com.proyectogrado.plataforma.simulation.Service;

import com.proyectogrado.plataforma.simulation.Model.SimulationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Service
public class CodeRedClientService {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public CodeRedClientService(RestTemplateBuilder builder,
                                @Value("${codered.api.base-url}") String baseUrl) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(15))
                .build();
        this.baseUrl = baseUrl;
    }

    public List<SimulationResult> getSimulationsByStudent(String studentId) {
        List<SimulationResult> results = restTemplate.exchange(
                baseUrl + "/api/simulacion/estudiante/{id}",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<SimulationResult>>() {},
                studentId
        ).getBody();
        return results != null ? results : Collections.emptyList();
    }
}
