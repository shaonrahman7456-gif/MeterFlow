package com.meterflow.service;
import org.junit.jupiter.api.Test; import java.math.BigDecimal; import static org.junit.jupiter.api.Assertions.*;
class PerUnitPricingStrategyTest {
 @Test void appliesFreeAllowance(){var s=new PerUnitPricingStrategy();assertEquals(new BigDecimal("45.00"),
  s.calculate(new BigDecimal("150"),new BigDecimal("0.50"),new BigDecimal("60")).setScale(2));}
 @Test void neverChargesNegativeUsage(){var s=new PerUnitPricingStrategy();assertEquals(BigDecimal.ZERO,
  s.calculate(new BigDecimal("10"),new BigDecimal("1"),new BigDecimal("20")));}
}
