package com.tms.demo.faq;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tms.demo.faq.dto.FaqRequest;
import com.tms.demo.faq.dto.FaqResponse;

@Service
public class FaqService {

    private final FaqRepository faqRepository;

    public FaqService(FaqRepository faqRepository) {
        this.faqRepository = faqRepository;
    }

    // Create FAQ
    public FaqResponse createFaq(FaqRequest request) {

        Faq faq = new Faq();

        faq.setQuestion(request.getQuestion());
        faq.setAnswer(request.getAnswer());
        faq.setCategory(request.getCategory());

        return mapToResponse(faqRepository.save(faq));
    }

    // Get all active FAQs
    public List<FaqResponse> getActiveFaqs() {

        return faqRepository.findByIsActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get active FAQs by category
    public List<FaqResponse> getFaqsByCategory(String category) {

        return faqRepository.findByCategoryAndIsActiveTrue(category)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get all FAQs (Admin)
    public List<FaqResponse> getAllFaqs() {

        return faqRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Update FAQ
    @Transactional
    public FaqResponse updateFaq(Long id, FaqRequest request) {

        Faq faq = faqRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("FAQ not found"));

        faq.setQuestion(request.getQuestion());
        faq.setAnswer(request.getAnswer());
        faq.setCategory(request.getCategory());

        return mapToResponse(faq);
    }

    // Activate / Deactivate FAQ
    @Transactional
    public FaqResponse updateFaqStatus(Long id, Boolean isActive) {

        Faq faq = faqRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("FAQ not found"));

        faq.setIsActive(isActive);

        return mapToResponse(faq);
    }

    private FaqResponse mapToResponse(Faq faq) {

        FaqResponse response = new FaqResponse();

        response.setId(faq.getId());
        response.setQuestion(faq.getQuestion());
        response.setAnswer(faq.getAnswer());
        response.setCategory(faq.getCategory());
        response.setIsActive(faq.getIsActive());
        response.setCreatedAt(faq.getCreatedAt());
        response.setUpdatedAt(faq.getUpdatedAt());

        return response;
    }
}