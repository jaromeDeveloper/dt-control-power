package com.controltower.backend.measurements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.controltower.backend.auth.AppUser;
import com.controltower.backend.processes.BusinessProcess;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "process_measurements")
public class ProcessMeasurement {
	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "process_id", nullable = false)
	private BusinessProcess process;
	@Enumerated(EnumType.STRING)
	@Column(name = "metric_key", length = 40, nullable = false)
	private MeasurementType type;
	@Column(name = "metric_value", precision = 5, scale = 2, nullable = false)
	private BigDecimal value;
	@Column(length = 20, nullable = false)
	private String unit;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recorded_by", nullable = false)
	private AppUser recordedBy;
	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	protected ProcessMeasurement() { }

	public ProcessMeasurement(BusinessProcess process, MeasurementType type,
			BigDecimal value, AppUser recordedBy) {
		this.id = UUID.randomUUID();
		this.process = process;
		this.type = type;
		this.value = value;
		this.unit = type.unit();
		this.recordedBy = recordedBy;
		this.recordedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public BusinessProcess getProcess() { return process; }
	public MeasurementType getType() { return type; }
	public BigDecimal getValue() { return value; }
	public String getUnit() { return unit; }
	public AppUser getRecordedBy() { return recordedBy; }
	public Instant getRecordedAt() { return recordedAt; }
}
