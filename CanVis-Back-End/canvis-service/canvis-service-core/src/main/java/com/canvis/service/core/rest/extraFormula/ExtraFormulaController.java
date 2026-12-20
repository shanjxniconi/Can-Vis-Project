package com.canvis.service.core.rest.extraFormula;

import com.canvis.service.core.dto.extraFormula.ExtraFormulaDto;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import com.canvis.service.core.service.extraFormula.ExtraFormulaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** CRUD API for CV_EXTRA_FORMULA. The servlet context-path /core is prefixed by the server. */
@RestController
@RequestMapping("/dbc")
public class ExtraFormulaController {

  private final ExtraFormulaService formulaService;

  public ExtraFormulaController(ExtraFormulaService formulaService) {
    this.formulaService = formulaService;
  }

  @PostMapping("/extraFormula/add")
  public ExtraFormulaDto add(@RequestBody ExtraFormulaRequest request) {
    return formulaService.create(request);
  }

  @GetMapping("/extraFormula/get/{uuid}")
  public ExtraFormulaDto get(@PathVariable String uuid) {
    return formulaService.getByUuid(uuid);
  }

  @GetMapping("/getExtraFormulaByRuleUuid/{ruleUuid}")
  public ExtraFormulaDto getByRuleUuid(@PathVariable String ruleUuid) {
    return formulaService.getByRuleUuid(ruleUuid);
  }

  @PutMapping("/extraFormula/update/{uuid}")
  public ExtraFormulaDto update(@PathVariable String uuid, @RequestBody ExtraFormulaRequest request) {
    return formulaService.update(uuid, request);
  }

  @DeleteMapping("/extraFormula/delete/{uuid}")
  public ResponseEntity<String> delete(@PathVariable String uuid) {
    formulaService.delete(uuid);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).body("Deleted");
  }
}
