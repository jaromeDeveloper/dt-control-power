package com.controltower.backend.measurements;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import com.controltower.backend.auth.AppUser;
import com.controltower.backend.auth.AppUserPrincipal;
import com.controltower.backend.common.error.RequestValidationException;
import com.controltower.backend.common.error.ResourceNotFoundException;
import com.controltower.backend.processes.BusinessProcess;
import com.controltower.backend.processes.BusinessProcessRepository;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcessMeasurementService {
	private static final int MAX_POINTS = 50;
	private final EntityManager entityManager;
	private final BusinessProcessRepository processes;
	private final ProcessMeasurementRepository measurements;
	private final ApplicationEventPublisher events;

	ProcessMeasurementService(EntityManager entityManager,
			BusinessProcessRepository processes,
			ProcessMeasurementRepository measurements,
			ApplicationEventPublisher events) {
		this.entityManager = entityManager;
		this.processes = processes;
		this.measurements = measurements;
		this.events = events;
	}

	@Transactional(readOnly = true)
	public List<ProcessMeasurementResponse> findCompletionHistory(UUID processId) {
		if (!processes.existsById(processId)) {
			throw new ResourceNotFoundException("Business process");
		}
		List<ProcessMeasurement> newestFirst = measurements
				.findByProcess_IdAndTypeOrderByRecordedAtDesc(
						processId, MeasurementType.COMPLETION_PERCENT, PageRequest.of(0, MAX_POINTS));
		List<ProcessMeasurement> chronological = new ArrayList<>(newestFirst);
		Collections.reverse(chronological);
		return chronological.stream().map(ProcessMeasurementResponse::from).toList();
	}

	@Transactional
	public ProcessMeasurementResponse recordCompletion(
			UUID processId, BigDecimal requestedValue, AppUserPrincipal principal) {
		BigDecimal value = normalize(requestedValue);
		BusinessProcess process = processes.findById(processId)
				.orElseThrow(() -> new ResourceNotFoundException("Business process"));
		AppUser actor = entityManager.getReference(AppUser.class, principal.id());
		ProcessMeasurement measurement = measurements.save(new ProcessMeasurement(
				process, MeasurementType.COMPLETION_PERCENT, value, actor));
		measurements.flush();
		events.publishEvent(new MeasurementRecordedEvent(
				processId, measurement.getType(), measurement.getValue(), measurement.getRecordedAt()));
		return ProcessMeasurementResponse.from(measurement);
	}

	private BigDecimal normalize(BigDecimal requestedValue) {
		if (requestedValue == null) {
			throw new RequestValidationException("Measurement value is required");
		}
		BigDecimal value = requestedValue.setScale(2, RoundingMode.HALF_UP);
		if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(new BigDecimal("100")) > 0) {
			throw new RequestValidationException("Measurement value must be between 0 and 100");
		}
		return value;
	}
}
