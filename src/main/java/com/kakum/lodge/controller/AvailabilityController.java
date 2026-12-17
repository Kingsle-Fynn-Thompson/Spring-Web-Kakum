package com.kakum.lodge.controller;

import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.service.AvailabilityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cabins/{cabinId}/availability")
public class AvailabilityController {

    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) { this.service = service; }

    @GetMapping
    public AvailabilityResponse check(@PathVariable Long cabinId,
                                      @RequestParam(required = false) String from,
                                      @RequestParam(required = false) String to) {
        return service.check(cabinId, from, to);
    }
}