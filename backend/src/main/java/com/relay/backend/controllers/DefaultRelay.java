package com.relay.backend.controllers;

import com.relay.backend.exception.NotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
public class DefaultRelay {

    @GetMapping("/relay/{flag}")
    public String GetRelayMethod(@PathVariable String flag) {
        if (Objects.equals(flag, "custom")) {
            throw new NotFoundException("Testing custom Exception handler");
        } else if (Objects.equals(flag, "fallback")) {
            throw new RuntimeException("Testing fallback exception handler");
        }

        return "All good";
    }
}
