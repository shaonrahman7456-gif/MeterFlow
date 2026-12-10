package com.meterflow.repo;

import com.meterflow.domain.UsageEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;

public interface UsageEventRepository extends JpaRepository<UsageEvent, Long> {

    boolean existsByIdempotencyKey(String key);

    List<UsageEvent> findByCustomerIdAndBilledFalse(Long customerId);

    List<UsageEvent> findByCustomerIdAndMetricAndBilledFalseAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
            Long customerId,
            String metric,
            Instant start,
            Instant end
    );
}
