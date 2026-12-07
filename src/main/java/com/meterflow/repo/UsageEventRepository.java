package com.meterflow.repo;
import com.meterflow.domain.UsageEvent; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface UsageEventRepository extends JpaRepository<UsageEvent,Long>{
 boolean existsByIdempotencyKey(String key);
 List<UsageEvent> findByCustomerIdAndBilledFalse(Long customerId);
}
