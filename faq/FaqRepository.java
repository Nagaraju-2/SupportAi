package com.tms.demo.faq;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FaqRepository extends JpaRepository<Faq, Long> {

    // Get all active FAQs
    List<Faq> findByIsActiveTrue();

    // Get active FAQs by category
    List<Faq> findByCategoryAndIsActiveTrue(String category);
}