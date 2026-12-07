package com.controltower.backend.measurements;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProcessMeasurementRepository extends JpaRepository<ProcessMeasurement, UUID> {
	List<ProcessMeasurement> findByProcess_IdAndTypeOrderByRecordedAtDesc(
			UUID processId, MeasurementType type, Pageable pageable);
}
