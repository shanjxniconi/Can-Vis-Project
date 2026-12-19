package com.canvis.lib.utility.util.json;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import java.math.BigDecimal;

/**
 * Writes a {@link BigDecimal} in plain notation ({@code 0.000000001}) instead of
 * scientific notation ({@code 1E-9}). Explicit per-field so the API contract does
 * not depend on the host application's ObjectMapper configuration.
 */
public class PlainBigDecimalSerializer extends JsonSerializer<BigDecimal> {

  @Override
  public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider serializers)
      throws IOException {
    gen.writeNumber(value.toPlainString());
  }
}
