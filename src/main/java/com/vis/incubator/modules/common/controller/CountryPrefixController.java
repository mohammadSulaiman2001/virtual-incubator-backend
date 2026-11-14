package com.vis.incubator.modules.common.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.common.dto.CountryPrefixDto;
import com.vis.incubator.modules.common.service.CountryPrefixService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/common", "/api/v1/common"})
public class CountryPrefixController {

    private final CountryPrefixService countryPrefixService;

    public CountryPrefixController(CountryPrefixService countryPrefixService) {
        this.countryPrefixService = countryPrefixService;
    }

    /**
     * Endpoint returning complete list of countries and their international phone dialing prefixes
     * with names in English and Arabic.
     * GET /api/common/country-prefixes
     */
    @GetMapping("/country-prefixes")
    public ResponseEntity<ApiResponse<List<CountryPrefixDto>>> getCountryPrefixes() {
        List<CountryPrefixDto> prefixes = countryPrefixService.getAllCountryPrefixes();
        return ResponseEntity.ok(ApiResponse.success("Country dialing prefixes retrieved successfully", prefixes));
    }
}
