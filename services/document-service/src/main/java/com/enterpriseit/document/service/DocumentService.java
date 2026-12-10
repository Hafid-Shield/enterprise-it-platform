package com.enterpriseit.document.service;

import com.enterpriseit.document.dao.Document;
import com.enterpriseit.document.dto.DocumentDtos.*;
import com.enterpriseit.document.repository.DocumentRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DocumentService {
    private final DocumentRepository records;
    private final DirectoryClient directory;

    public DocumentService(DocumentRepository records, DirectoryClient directory) {
        this.records = records;
        this.directory = directory;
    }

    @Transactional
    public View create(Create input) {
        directory.requireCompany(input.companyId());
        String filename = input.filename().strip();
        if (filename.codePoints().anyMatch(ch -> ch < 32 || ch == 127 || ch == '/' || ch == '\\')) {
            throw new ServiceFailure(ServiceFailure.Kind.INVALID, "Invalid filename");
        }
        byte[] bytes;
        try {
            bytes = java.util.Base64.getDecoder().decode(input.contentBase64());
        } catch (IllegalArgumentException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.INVALID, "Invalid Base64 content");
        }
        if (bytes.length == 0 || bytes.length > 1_048_576) {
            throw new ServiceFailure(ServiceFailure.Kind.INVALID, "Document must contain 1 byte to 1 MiB");
        }
        return view(records.save(new Document(UUID.randomUUID(), input.companyId(), filename, bytes, now())));
    }

    public List<View> list(UUID companyId) {
        return records.listMetadata(companyId).stream()
                .map(item -> new View(item.getId(), item.getFilename(), item.getCreatedAt())).toList();
    }

    public Download download(UUID companyId, UUID id) {
        Document document = records.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Document not found"));
        return new Download(document.getFilename(), document.getContent());
    }

    private static View view(Document item) {
        return new View(item.getId(), item.getFilename(), item.getCreatedAt());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
