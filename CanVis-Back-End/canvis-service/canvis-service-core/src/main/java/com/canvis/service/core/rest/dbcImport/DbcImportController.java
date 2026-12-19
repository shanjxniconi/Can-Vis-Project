package com.canvis.service.core.rest.dbcImport;

import com.canvis.service.core.dto.dbcImport.DbcImportResponse;
import com.canvis.service.core.service.dbcImport.DbcImportService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Upload/parse API for DBC files. The servlet context-path /core is prefixed by the server. */
@RestController
@RequestMapping("/dbc")
public class DbcImportController {

  private final DbcImportService importService;

  public DbcImportController(DbcImportService importService) {
    this.importService = importService;
  }

  @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public DbcImportResponse upload(@RequestParam String brand,
                                  @RequestParam("file") MultipartFile file,
                                  @RequestParam(defaultValue = "false") boolean overwriteManual) {
    return importService.importDbc(brand, file, overwriteManual);
  }
}
