package com.controltower.backend.measurements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProcessMeasurementResponse(
		UUID id,
		UUID processId,
		String metric,
		BigDecimal value,
		String unit,
		String recordedBy,
		Instant recordedAt) {

	static ProcessMeasurementResponse from(ProcessMeasurement measurement) {
		return new ProcessMeasurementResponse(
				measurement.getId(),
				measurement.getProcess().getId(),
				measurement.getType().metricName(),
				measurement.getValue(),
				measurement.getUnit(),
				measurement.getRecordedBy().getUsername(),
				measurement.getRecordedAt());
	}
}
