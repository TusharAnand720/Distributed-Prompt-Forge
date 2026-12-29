package com.promptforge.intelligence_service.service;

import com.promptforge.intelligence_service.dto.usage.PlanLimitResponse;
import com.promptforge.intelligence_service.dto.usage.UsageTodayResponse;

public interface UsageService {
    UsageTodayResponse getTodayUsage(Long userId);

    PlanLimitResponse getCurrentSubscriptionLimitsOfUser(Long userId);

    void recordTokenUsage(Long userId, int token);
}
