package com.meterflow.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="usage_events", uniqueConstraints=@UniqueConstraint(columnNames="idempotencyKey"))
public class UsageEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long customerId;
 @Column(nullable=false) private String metric;
 @Column(nullable=false, precision=19,scale=4) private BigDecimal quantity;
 @Column(nullable=false) private Instant occurredAt;
 @Column(nullable=false,unique=true) private String idempotencyKey;
 private boolean billed=false;
 protected UsageEvent(){}
 public UsageEvent(Long customerId,String metric,BigDecimal quantity,Instant occurredAt,String key){
  this.customerId=customerId;this.metric=metric;this.quantity=quantity;this.occurredAt=occurredAt;this.idempotencyKey=key;
 }
 public Long getId(){return id;} public Long getCustomerId(){return customerId;} public String getMetric(){return metric;}
 public BigDecimal getQuantity(){return quantity;} public Instant getOccurredAt(){return occurredAt;}
 public boolean isBilled(){return billed;} public void markBilled(){billed=true;}
}
