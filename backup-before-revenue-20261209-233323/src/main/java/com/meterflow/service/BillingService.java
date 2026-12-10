package com.meterflow.service;

import com.meterflow.domain.*;
import com.meterflow.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Service
public class BillingService {

    private final UsageEventRepository events;
    private final SubscriptionRepository subscriptions;
    private final PricingPlanRepository plans;
    private final InvoiceRepository invoices;
    private final PricingStrategy pricing;

    public BillingService(
            UsageEventRepository e,
            SubscriptionRepository s,
            PricingPlanRepository p,
            InvoiceRepository i,
            PricingStrategy ps) {
        events = e;
        subscriptions = s;
        plans = p;
        invoices = i;
        pricing = ps;
    }

    @Transactional
    public Invoice bill(Long customerId, String periodKey, BigDecimal taxRate) {

        if (customerId == null || periodKey == null || taxRate == null) {
            throw new IllegalArgumentException("Customer, period and tax rate are required");
        }

        if (taxRate.compareTo(BigDecimal.ZERO) < 0 ||
                taxRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 1");
        }

        if (invoices.existsByCustomerIdAndPeriodKey(customerId, periodKey)) {
            throw new IllegalStateException(
                    "Invoice already exists for this customer and period");
        }

        YearMonth month = YearMonth.parse(periodKey);

        Instant start = month.atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Instant end = month.plusMonths(1)
                .atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Subscription sub = subscriptions
                .findFirstByCustomerIdAndStatusOrderByIdDesc(customerId, "ACTIVE")
                .orElseThrow(() ->
                        new IllegalArgumentException("No active subscription for customer"));

        PricingPlan plan = plans.findById(sub.getPlanId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Pricing plan not found"));

        List<UsageEvent> billableEvents =
                events.findByCustomerIdAndMetricAndBilledFalseAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                        customerId,
                        plan.getMetric(),
                        start,
                        end
                );

        BigDecimal quantity = billableEvents.stream()
                .map(UsageEvent::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal subtotal = pricing.calculate(
                quantity,
                plan.getUnitPrice(),
                plan.getFreeAllowance()
        ).setScale(2, RoundingMode.HALF_UP);

        BigDecimal tax = subtotal.multiply(taxRate)
                .setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = invoices.save(
                new Invoice(customerId, periodKey, subtotal, tax, plan.getCurrency())
        );

        billableEvents.forEach(UsageEvent::markBilled);
        events.saveAll(billableEvents);

        return invoice;
    }
}
