package com.canvis.service.core.converters.dbcImport;

import com.canvis.service.core.dto.dbcImport.DbcImportDto;
import com.canvis.service.core.entity.dbcImport.DbcImportEntity;

/** Entity -> DTO mapping for CV_DBC_IMPORT. */
public final class DbcImportConverter {

  private DbcImportConverter() {
  }

  public static DbcImportDto toDto(DbcImportEntity dbcImport) {
    if (dbcImport == null) {
      return null;
    }
    return DbcImportDto.of()
        .id(dbcImport.getId())
        .uuid(dbcImport.getUuid())
        .brand(dbcImport.getBrand())
        .fileName(dbcImport.getFileName())
        .fileHash(dbcImport.getFileHash())
        .ruleCount(dbcImport.getRuleCount())
        .importedAt(dbcImport.getImportedAt())
        .build();
  }
}
