package com.meterflow.service;
import com.meterflow.domain.*; import com.meterflow.repo.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.*; import java.util.*;
@Service
public class BillingService {
 private final UsageEventRepository events; private final SubscriptionRepository subscriptions;
 private final PricingPlanRepository plans; private final InvoiceRepository invoices; private final PricingStrategy pricing;
 public BillingService(UsageEventRepository e,SubscriptionRepository s,PricingPlanRepository p,InvoiceRepository i,PricingStrategy ps){
  events=e;subscriptions=s;plans=p;invoices=i;pricing=ps;
 }
 @Transactional
 public Invoice bill(Long customerId,String periodKey,BigDecimal taxRate){
  if(invoices.existsByCustomerIdAndPeriodKey(customerId,periodKey)) throw new IllegalStateException("Invoice already exists for this customer and period");
  Subscription sub=subscriptions.findFirstByCustomerIdAndStatusOrderByIdDesc(customerId,"ACTIVE")
   .orElseThrow(()->new IllegalArgumentException("No active subscription for customer"));
  PricingPlan plan=plans.findById(sub.getPlanId()).orElseThrow();
  List<UsageEvent> pending=events.findByCustomerIdAndBilledFalse(customerId);
  BigDecimal quantity=pending.stream().filter(e->e.getMetric().equals(plan.getMetric()))
   .map(UsageEvent::getQuantity).reduce(BigDecimal.ZERO,BigDecimal::add);
  BigDecimal subtotal=pricing.calculate(quantity,plan.getUnitPrice(),plan.getFreeAllowance()).setScale(2,RoundingMode.HALF_UP);
  BigDecimal tax=subtotal.multiply(taxRate).setScale(2,RoundingMode.HALF_UP);
  Invoice invoice=invoices.save(new Invoice(customerId,periodKey,subtotal,tax,plan.getCurrency()));
  pending.forEach(UsageEvent::markBilled); events.saveAll(pending);
  return invoice;
 }
}
