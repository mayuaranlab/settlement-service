package com.tms.settlement.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SettlementConfirmRequest {

    @NotBlank(message = "Custodian reference is required")
    private String custodianReference;
}
