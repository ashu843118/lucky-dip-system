package com.assignment.luckydip.service;

import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.exception.ResourceNotFoundException;
import com.assignment.luckydip.repository.LuckyDipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LuckyDipLookupService {

    private final LuckyDipRepository luckyDipRepository;

    public LuckyDip getLuckyDipOrThrow(Long luckyDipId) {
        return luckyDipRepository.findById(luckyDipId)
                .orElseThrow(() -> new ResourceNotFoundException("Lucky dip not found with id: " + luckyDipId));
    }
}
