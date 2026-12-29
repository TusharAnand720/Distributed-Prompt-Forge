package com.promptforge.intelligence_service.service.impl;

import com.promptforge.intelligence_service.dto.usage.PlanLimitResponse;
import com.promptforge.intelligence_service.dto.usage.UsageTodayResponse;
import com.promptforge.intelligence_service.service.UsageService;
import org.springframework.stereotype.Service;

@Service
public class UsageServiceImpl implements UsageService {
    @Override
    public UsageTodayResponse getTodayUsage(Long userId) {
        return null;
    }

    @Override
    public PlanLimitResponse getCurrentSubscriptionLimitsOfUser(Long userId) {
        return null;
    }

    @Override
    public void recordTokenUsage(Long userId, int token) {
        
    }
}
