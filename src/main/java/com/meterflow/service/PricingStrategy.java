package com.meterflow.service;
import java.math.BigDecimal;
public interface PricingStrategy { BigDecimal calculate(BigDecimal quantity, BigDecimal unitPrice, BigDecimal freeAllowance); }
