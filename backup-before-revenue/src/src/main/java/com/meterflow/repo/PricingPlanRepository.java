package com.meterflow.repo;
import com.meterflow.domain.PricingPlan; import org.springframework.data.jpa.repository.JpaRepository;
public interface PricingPlanRepository extends JpaRepository<PricingPlan,Long>{}
