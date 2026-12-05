package com.sudokode.shared.adapter.in.web;

import java.time.Clock;
import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public class SystemPingController {

    private final Clock clock;

    public SystemPingController(Clock clock) {
        this.clock = clock;
    }

    @GetMapping("/ping")
    public ResponseEntity<SystemPingResponse> ping() {
        return ResponseEntity.ok(new SystemPingResponse("ok", "sudokode-backend", Instant.now(clock)));
    }

    public record SystemPingResponse(String status, String service, Instant timestampUtc) {}
}
