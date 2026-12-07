package com.meterflow.service;

import com.meterflow.domain.*;
import com.meterflow.repo.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private UsageEventRepository events;

    @Mock
    private SubscriptionRepository subscriptions;

    @Mock
    private PricingPlanRepository plans;

    @Mock
    private InvoiceRepository invoices;

    @Mock
    private PricingStrategy pricing;

    @InjectMocks
    private BillingService billingService;

    private void setupActivePlan() {
        when(subscriptions.findFirstByCustomerIdAndStatusOrderByIdDesc(
                1L, "ACTIVE"))
                .thenReturn(Optional.of(new Subscription(1L, 1L)));

        when(plans.findById(1L))
                .thenReturn(Optional.of(new PricingPlan(
                        "API Starter",
                        "api_call",
                        new BigDecimal("0.50"),
                        new BigDecimal("100"),
                        "BDT",
                        1
                )));
    }

    @Test
    void shouldFilterUsageByBillingPeriodAndMetric() {

        setupActivePlan();

        Instant decemberEvent =
                Instant.parse("2026-12-15T10:00:00Z");

        UsageEvent apiEvent = new UsageEvent(
                1L, "api_call",
                new BigDecimal("150"),
                decemberEvent,
                "API-DEC-001"
        );

        UsageEvent otherMetric = new UsageEvent(
                1L, "storage_gb",
                new BigDecimal("50"),
                decemberEvent,
                "STORAGE-DEC-001"
        );

        when(events
                .findByCustomerIdAndMetricAndBilledFalseAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                        eq(1L),
                        eq("api_call"),
                        eq(Instant.parse("2026-12-01T00:00:00Z")),
                        eq(Instant.parse("2027-01-01T00:00:00Z"))
                ))
                .thenReturn(List.of(apiEvent));

        when(pricing.calculate(
                any(BigDecimal.class),
                any(BigDecimal.class),
                any(BigDecimal.class)
        )).thenReturn(new BigDecimal("25.00"));

        when(invoices.save(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        billingService.bill(
                1L, "2026-12", new BigDecimal("0.05")
        );

        assertTrue(apiEvent.isBilled());
        assertFalse(otherMetric.isBilled());

        verify(events).saveAll(List.of(apiEvent));

        verify(events).findByCustomerIdAndMetricAndBilledFalseAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                eq(1L),
                eq("api_call"),
                eq(Instant.parse("2026-12-01T00:00:00Z")),
                eq(Instant.parse("2027-01-01T00:00:00Z"))
        );
    }

    @Test
    void shouldCalculateInvoiceAndTaxCorrectly() {

        setupActivePlan();

        UsageEvent event = new UsageEvent(
                1L,
                "api_call",
                new BigDecimal("150"),
                Instant.parse("2026-12-15T10:00:00Z"),
                "API-TAX-001"
        );

        when(events
                .findByCustomerIdAndMetricAndBilledFalseAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                        anyLong(),
                        anyString(),
                        any(Instant.class),
                        any(Instant.class)
                ))
                .thenReturn(List.of(event));

        when(pricing.calculate(
                any(BigDecimal.class),
                any(BigDecimal.class),
                any(BigDecimal.class)
        )).thenReturn(new BigDecimal("25.00"));

        when(invoices.save(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Invoice invoice = billingService.bill(
                1L, "2026-12", new BigDecimal("0.05")
        );

        assertEquals(new BigDecimal("25.00"), invoice.getSubtotal());
        assertEquals(new BigDecimal("1.25"), invoice.getTax());
        assertEquals(new BigDecimal("26.25"), invoice.getTotal());
        assertEquals("BDT", invoice.getCurrency());
        assertEquals("FINAL", invoice.getStatus());
    }

    @Test
    void shouldRejectDuplicateInvoice() {

        when(invoices.existsByCustomerIdAndPeriodKey(1L, "2026-12"))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> billingService.bill(
                        1L, "2026-12", new BigDecimal("0.05")
                )
        );

        verifyNoInteractions(subscriptions, plans, events, pricing);
        verify(invoices, never()).save(any(Invoice.class));
    }

    @Test
    void shouldRejectBillingWithoutActiveSubscription() {

        when(invoices.existsByCustomerIdAndPeriodKey(1L, "2026-12"))
                .thenReturn(false);

        when(subscriptions.findFirstByCustomerIdAndStatusOrderByIdDesc(
                1L, "ACTIVE"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> billingService.bill(
                        1L, "2026-12", new BigDecimal("0.05")
                )
        );

        verify(invoices, never()).save(any(Invoice.class));
    }
}