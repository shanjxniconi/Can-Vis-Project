package com.canvis.service.core.dao.dbcImport;

import com.canvis.service.core.entity.dbcImport.DbcImport;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface IDbcImportDao extends JpaRepository<DbcImport, Long>,
    JpaSpecificationExecutor<DbcImport> {

  Optional<DbcImport> findByBrandAndFileHash(String brand, String fileHash);
}
