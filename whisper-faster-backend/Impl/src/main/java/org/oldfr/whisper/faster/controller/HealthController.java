package org.oldfr.whisper.faster.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.oldfr.whisper.faster.EndpointConstants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @Operation(summary = "Health-check")
    @GetMapping(EndpointConstants.HEALTH_HTTP)
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}


