package com.meterflow.repo;
import com.meterflow.domain.Invoice; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface InvoiceRepository extends JpaRepository<Invoice,Long>{ List<Invoice> findByCustomerIdOrderByCreatedAtDesc(Long customerId); boolean existsByCustomerIdAndPeriodKey(Long customerId,String periodKey); }
