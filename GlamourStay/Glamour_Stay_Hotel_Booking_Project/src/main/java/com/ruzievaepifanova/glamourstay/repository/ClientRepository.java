package com.ruzievaepifanova.glamourstay.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.ruzievaepifanova.glamourstay.model.entity.Client;

public interface ClientRepository extends JpaRepository<Client, Long> {
    boolean existsByEmailIgnoreCase(String email);
}
