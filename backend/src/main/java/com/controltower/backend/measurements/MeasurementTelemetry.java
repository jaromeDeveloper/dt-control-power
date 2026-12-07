package com.controltower.backend.measurements;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;

@Component
class MeasurementTelemetry {
	private static final Logger LOGGER = LoggerFactory.getLogger(MeasurementTelemetry.class);
	private final MeterRegistry meterRegistry;

	MeasurementTelemetry(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	void onRecorded(MeasurementRecordedEvent event) {
		DistributionSummary.builder("business.process.measurement")
				.description("Committed business process measurements")
				.baseUnit(event.type().unit())
				.tag("metric", event.type().metricName())
				.tag("unit", event.type().unit())
				.register(meterRegistry)
				.record(event.value().doubleValue());

		LOGGER.atInfo()
				.addKeyValue("event.name", "business.measurement_recorded")
				.addKeyValue("process.id", event.processId())
				.addKeyValue("measurement.metric", event.type().metricName())
				.addKeyValue("measurement.value", event.value())
				.addKeyValue("measurement.unit", event.type().unit())
				.addKeyValue("measurement.recorded_at", event.recordedAt())
				.log("Business process measurement committed");
	}
}
