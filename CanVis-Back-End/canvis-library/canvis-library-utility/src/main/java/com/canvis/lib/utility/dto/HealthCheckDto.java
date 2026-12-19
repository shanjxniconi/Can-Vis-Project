package com.canvis.lib.utility.dto;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

import com.canvis.lib.utility.elum.HealthCheckStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"name", "details", "status"})
@JsonInclude(NON_NULL)
public record HealthCheckDto (
    @JsonProperty("name") String name,
    @JsonProperty("details") String details,
    @JsonProperty("status") HealthCheckStatus status
) {}
