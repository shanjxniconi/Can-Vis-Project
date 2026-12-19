package com.canvis.service.core.rest.dbcRule;

import com.canvis.service.core.dto.dbcRule.DbcRuleDto;
import com.canvis.service.core.dto.dbcRule.DbcRuleQuery;
import com.canvis.service.core.dto.dbcRule.DbcRuleRequest;
import com.canvis.service.core.service.dbcRule.DbcRuleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD API for decoded DBC rules. The servlet context-path /core is prefixed by the server. */
@RestController
@RequestMapping("/dbc")
public class DbcRuleController {

  private final DbcRuleService ruleService;

  public DbcRuleController(DbcRuleService ruleService) {
    this.ruleService = ruleService;
  }

  @GetMapping("/getRule/{uuid}")
  public DbcRuleDto getRule(@PathVariable String uuid) {
    return ruleService.getRule(uuid);
  }

  @GetMapping("/getRules")
  public List<DbcRuleDto> getRules(@RequestParam(required = false) String brand,
                                   @RequestParam(required = false) String msgName,
                                   @RequestParam(required = false) Integer canId,
                                   @RequestParam(required = false) String ruleName,
                                   @RequestParam(required = false) String transmitterName) {
    DbcRuleQuery query = new DbcRuleQuery(brand, msgName, canId, ruleName, transmitterName);
    return ruleService.getRules(query);
  }

  @PostMapping("/add")
  public DbcRuleDto add(@RequestBody DbcRuleRequest request) {
    return ruleService.add(request);
  }

  @PutMapping("/update/{uuid}")
  public DbcRuleDto update(@PathVariable String uuid, @RequestBody DbcRuleRequest request) {
    return ruleService.update(uuid, request);
  }

  @DeleteMapping("/delete/{uuid}")
  public ResponseEntity<String> delete(@PathVariable String uuid) {
    ruleService.delete(uuid);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).body("Deleted");
  }

  @DeleteMapping("/delete-batch")
  public ResponseEntity<String> deleteBatch(@RequestBody List<String> uuids) {
    ruleService.deleteBatch(uuids);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).body("Deleted");
  }
}
