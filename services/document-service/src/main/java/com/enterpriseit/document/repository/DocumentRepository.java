package com.enterpriseit.document.repository;

import com.enterpriseit.document.dao.Document;
import java.time.OffsetDateTime;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    @Query("""
            SELECT d.id AS id, d.filename AS filename, d.createdAt AS createdAt
            FROM Document d WHERE d.companyId = :companyId ORDER BY d.createdAt DESC, d.id
            """)
    List<Metadata> listMetadata(UUID companyId);

    interface Metadata {
        UUID getId();
        String getFilename();
        OffsetDateTime getCreatedAt();
    }
    Optional<Document> findByCompanyIdAndId(UUID companyId, UUID id);
}
