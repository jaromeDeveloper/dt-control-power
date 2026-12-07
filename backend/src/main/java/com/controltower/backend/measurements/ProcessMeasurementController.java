package com.controltower.backend.measurements;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import com.controltower.backend.auth.AppUserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/processes/{processId}/measurements")
public class ProcessMeasurementController {
	private final ProcessMeasurementService service;

	ProcessMeasurementController(ProcessMeasurementService service) {
		this.service = service;
	}

	@GetMapping
	public List<ProcessMeasurementResponse> findCompletionHistory(@PathVariable UUID processId) {
		return service.findCompletionHistory(processId);
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'SUPERVISOR')")
	public ProcessMeasurementResponse recordCompletion(
			@PathVariable UUID processId,
			@Valid @RequestBody RecordMeasurementRequest request,
			@AuthenticationPrincipal AppUserPrincipal principal) {
		return service.recordCompletion(processId, request.value(), principal);
	}

	public record RecordMeasurementRequest(
			@NotNull @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2)
			BigDecimal value) { }
}
