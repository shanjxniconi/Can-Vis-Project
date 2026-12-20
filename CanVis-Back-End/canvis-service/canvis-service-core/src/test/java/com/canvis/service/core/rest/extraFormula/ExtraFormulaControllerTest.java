package com.canvis.service.core.rest.extraFormula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.canvis.service.core.dto.extraFormula.ExtraFormulaDto;
import com.canvis.service.core.dto.extraFormula.ExtraFormulaRequest;
import com.canvis.service.core.service.extraFormula.ExtraFormulaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class ExtraFormulaControllerTest {

  @Mock
  private ExtraFormulaService formulaService;

  @InjectMocks
  private ExtraFormulaController controller;

  @Test
  void exposesAllFiveOperationsAndNoContentDelete() {
    ExtraFormulaDto dto = ExtraFormulaDto.of().uuid("formula-uuid").ruleUuid("rule-uuid")
        .formula("x").build();
    ExtraFormulaRequest request = new ExtraFormulaRequest("rule-uuid", "x", "desc");
    when(formulaService.create(request)).thenReturn(dto);
    when(formulaService.getByUuid("formula-uuid")).thenReturn(dto);
    when(formulaService.getByRuleUuid("rule-uuid")).thenReturn(dto);
    when(formulaService.update("formula-uuid", request)).thenReturn(dto);

    assertSame(dto, controller.add(request));
    assertSame(dto, controller.get("formula-uuid"));
    assertSame(dto, controller.getByRuleUuid("rule-uuid"));
    assertSame(dto, controller.update("formula-uuid", request));

    ResponseEntity<String> deleted = controller.delete("formula-uuid");
    assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());
    verify(formulaService).delete("formula-uuid");
  }
}
