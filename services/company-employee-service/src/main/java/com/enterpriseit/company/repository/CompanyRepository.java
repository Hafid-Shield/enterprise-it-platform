package com.enterpriseit.company.repository;

import com.enterpriseit.company.dao.Company;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

}
