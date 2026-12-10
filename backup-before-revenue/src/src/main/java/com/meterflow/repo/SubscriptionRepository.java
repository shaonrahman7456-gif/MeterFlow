package com.meterflow.repo;
import com.meterflow.domain.Subscription; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface SubscriptionRepository extends JpaRepository<Subscription,Long>{ Optional<Subscription> findFirstByCustomerIdAndStatusOrderByIdDesc(Long customerId,String status); }
