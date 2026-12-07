package com.meterflow.service;
import org.springframework.stereotype.Component; import java.math.BigDecimal;
@Component
public class PerUnitPricingStrategy implements PricingStrategy {
 public BigDecimal calculate(BigDecimal quantity,BigDecimal unitPrice,BigDecimal freeAllowance){
  BigDecimal billable=quantity.subtract(freeAllowance).max(BigDecimal.ZERO);
  return billable.multiply(unitPrice);
 }
}
