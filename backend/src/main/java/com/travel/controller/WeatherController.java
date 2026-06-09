package com.travel.controller;

import com.travel.common.Result;
import com.travel.service.WeatherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/weather")
public class WeatherController {

    @Autowired
    private WeatherService weatherService;

    @GetMapping("/now")
    public Result<Map<String, Object>> getCurrentWeather(@RequestParam String city) {
        return Result.success(weatherService.getCurrentWeather(city));
    }

    @GetMapping("/forecast")
    public Result<List<Map<String, Object>>> getForecast(@RequestParam String city) {
        return Result.success(weatherService.getForecast3d(city));
    }

    @GetMapping("/air")
    public Result<Map<String, Object>> getAirQuality(@RequestParam String city) {
        return Result.success(weatherService.getAirQuality(city));
    }

    @GetMapping("/full")
    public Result<Map<String, Object>> getFullWeather(@RequestParam String city) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("current", weatherService.getCurrentWeather(city));
        result.put("forecast", weatherService.getForecast3d(city));
        result.put("air", weatherService.getAirQuality(city));
        return Result.success(result);
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        return Result.success(weatherService.getWeatherStats());
    }

    @PostMapping("/cache/clear")
    public Result<String> clearCache() {
        weatherService.clearCache();
        return Result.success("缓存已清除");
    }
}
