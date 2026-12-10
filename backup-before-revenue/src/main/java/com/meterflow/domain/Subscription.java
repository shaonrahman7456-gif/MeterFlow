package com.meterflow.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="subscriptions")
public class Subscription {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long customerId;
 @Column(nullable=false) private Long planId;
 @Column(nullable=false) private String status;
 @Column(nullable=false) private Instant startedAt;
 protected Subscription(){}
 public Subscription(Long customerId,Long planId){this.customerId=customerId;this.planId=planId;this.status="ACTIVE";this.startedAt=Instant.now();}
 public Long getId(){return id;} public Long getCustomerId(){return customerId;} public Long getPlanId(){return planId;}
 public String getStatus(){return status;} public void setStatus(String s){status=s;}
}
