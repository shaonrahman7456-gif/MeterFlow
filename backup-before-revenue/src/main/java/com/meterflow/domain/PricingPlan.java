package com.meterflow.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="pricing_plans")
public class PricingPlan {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String metric;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal unitPrice;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal freeAllowance;
 @Column(nullable=false) private String currency;
 @Column(nullable=false) private int version;
 protected PricingPlan(){}
 public PricingPlan(String name,String metric,BigDecimal unitPrice,BigDecimal freeAllowance,String currency,int version){
  this.name=name;this.metric=metric;this.unitPrice=unitPrice;this.freeAllowance=freeAllowance;this.currency=currency;this.version=version;
 }
 public Long getId(){return id;} public String getName(){return name;} public String getMetric(){return metric;}
 public BigDecimal getUnitPrice(){return unitPrice;} public BigDecimal getFreeAllowance(){return freeAllowance;}
 public String getCurrency(){return currency;} public int getVersion(){return version;}
}
