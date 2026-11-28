package com.josef.sectorwatch.controller;

import com.josef.sectorwatch.model.CandleDto;
import com.josef.sectorwatch.service.AppService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/prices")
@RequiredArgsConstructor
public class AppController {
    private final AppService service;

    @GetMapping
    public Map<String, List<CandleDto>> prices() {
        return service.getCandles();
    }

    @PostMapping("/update")
    public Map<String, List<CandleDto>> update() {
        service.update();
        return service.getCandles();
    }
}
