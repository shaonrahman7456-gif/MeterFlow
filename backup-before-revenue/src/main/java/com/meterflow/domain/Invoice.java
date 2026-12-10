package com.meterflow.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="invoices",uniqueConstraints=@UniqueConstraint(columnNames={"customerId","periodKey"}))
public class Invoice {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long customerId;
 @Column(nullable=false) private String periodKey;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal subtotal;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal tax;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal total;
 @Column(nullable=false) private String currency;
 @Column(nullable=false) private String status="FINAL";
 @Column(nullable=false) private Instant createdAt=Instant.now();
 protected Invoice(){}
 public Invoice(Long customerId,String period,BigDecimal subtotal,BigDecimal tax,String currency){
  this.customerId=customerId;this.periodKey=period;this.subtotal=subtotal;this.tax=tax;this.total=subtotal.add(tax);this.currency=currency;
 }
 public Long getId(){return id;} public Long getCustomerId(){return customerId;} public String getPeriodKey(){return periodKey;}
 public BigDecimal getSubtotal(){return subtotal;} public BigDecimal getTax(){return tax;} public BigDecimal getTotal(){return total;}
 public String getCurrency(){return currency;} public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
}
