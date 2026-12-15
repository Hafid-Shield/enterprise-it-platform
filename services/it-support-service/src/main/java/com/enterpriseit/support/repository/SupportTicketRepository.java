package com.enterpriseit.support.repository;

import com.enterpriseit.support.dao.SupportTicket;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {
    List<SupportTicket> findAllByCompanyIdAndReporterIdOrderByCreatedAtDescIdAsc(UUID companyId, UUID reporterId);
    List<SupportTicket> findAllByCompanyIdAndTechnicianIdOrderByCreatedAtDescIdAsc(UUID companyId, UUID technicianId);
    List<SupportTicket> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SupportTicket> findByCompanyIdAndId(UUID companyId, UUID id);
}
