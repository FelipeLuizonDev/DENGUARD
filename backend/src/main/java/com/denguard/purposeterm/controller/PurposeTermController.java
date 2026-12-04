package com.denguard.purposeterm.controller;

import com.denguard.purposeterm.dto.PurposeTermResponse;
import com.denguard.purposeterm.service.PurposeTermService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rota pública do termo de finalidade (RNF09).
 */
@RestController
public class PurposeTermController {

    private final PurposeTermService purposeTermService;

    public PurposeTermController(PurposeTermService purposeTermService) {
        this.purposeTermService = purposeTermService;
    }

    @GetMapping("/api/public/purpose-term")
    public PurposeTermResponse current() {
        return purposeTermService.current();
    }
}
