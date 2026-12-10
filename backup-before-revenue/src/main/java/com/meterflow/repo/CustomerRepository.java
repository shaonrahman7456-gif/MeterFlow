package com.meterflow.repo;
import com.meterflow.domain.Customer; import org.springframework.data.jpa.repository.JpaRepository;
public interface CustomerRepository extends JpaRepository<Customer,Long>{}
