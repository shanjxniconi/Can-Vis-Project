package com.canvis.service.core.dao.dbcImport;

import com.canvis.service.core.entity.dbcImport.DbcImportEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface IDbcImportDao extends JpaRepository<DbcImportEntity, Long>,
    JpaSpecificationExecutor<DbcImportEntity> {

  Optional<DbcImportEntity> findByBrandAndFileHash(String brand, String fileHash);
}
