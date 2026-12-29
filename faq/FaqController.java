
package com.tms.demo.faq;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.tms.demo.faq.dto.FaqRequest;
import com.tms.demo.faq.dto.FaqResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/faqs")
public class FaqController {

    private final FaqService faqService;

    public FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    // Create FAQ (Admin only)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public FaqResponse createFaq(
            @Valid @RequestBody FaqRequest request) {
        return faqService.createFaq(request);
    }

    // Get active FAQs
    @GetMapping
    public List<FaqResponse> getActiveFaqs() {
        return faqService.getActiveFaqs();
    }

    // Get active FAQs by category
    @GetMapping("/category/{category}")
    public List<FaqResponse> getFaqsByCategory(
            @PathVariable String category) {
        return faqService.getFaqsByCategory(category);
    }

    // Get all FAQs (Admin only)
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<FaqResponse> getAllFaqs() {
        return faqService.getAllFaqs();
    }

    // Update FAQ (Admin only)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FaqResponse updateFaq(
            @PathVariable Long id,
            @Valid @RequestBody FaqRequest request) {
        return faqService.updateFaq(id, request);
    }

    // Activate / Deactivate FAQ (Admin only)
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public FaqResponse updateFaqStatus(
            @PathVariable Long id,
            @RequestParam Boolean isActive) {
        return faqService.updateFaqStatus(id, isActive);
    }
}
