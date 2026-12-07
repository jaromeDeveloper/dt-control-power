package com.controltower.backend.measurements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

record MeasurementRecordedEvent(
		UUID processId,
		MeasurementType type,
		BigDecimal value,
		Instant recordedAt) { }
