package com.panalbit.panalsuite.repository;

import com.panalbit.panalsuite.model.TicketEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<TicketEntity, String> {
}
