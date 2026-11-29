package com.josef.sectorwatch.controller;

import com.josef.sectorwatch.model.PricesResponse;
import com.josef.sectorwatch.service.AppService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prices")
@RequiredArgsConstructor
public class AppController {
    private final AppService service;

    @GetMapping
    public PricesResponse prices() {
        return service.getCandles();
    }

    @PostMapping("/update")
    public PricesResponse update() {
        service.update();
        return service.getCandles();
    }
}
