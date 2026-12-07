package com.controltower.backend.measurements;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import com.controltower.backend.auth.AppUserPrincipal;
import com.controltower.backend.auth.UserRole;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessMeasurementControllerTests {
	private final UUID userId = UUID.randomUUID();
	private final UUID fileId = UUID.randomUUID();
	private final UUID processId = UUID.randomUUID();

	@Autowired private MockMvc mockMvc;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private MeterRegistry meterRegistry;

	@BeforeEach
	void setUp() {
		Instant now = Instant.now();
		jdbc.update("""
				insert into app_users
				(id, username, password_hash, display_name, role, active, created_at)
				values (?, ?, ?, ?, 'OPERATOR', true, ?)
				""", userId, "measurement-operator-" + userId, "not-used", "Measurement operator", now);
		jdbc.update("""
				insert into uploaded_files
				(id, original_name, stored_name, size_bytes, mime_type, sha256, uploaded_by,
				 uploaded_at, storage_path, validation_status)
				values (?, 'measurement.csv', ?, 10, 'text/csv', ?, ?, ?, ?, 'VALIDATED')
				""", fileId, fileId + ".csv", "0".repeat(64), userId, now, "test/" + fileId);
		jdbc.update("""
				insert into business_processes
				(id, file_id, created_by, status, started_at, description)
				values (?, ?, ?, 'IN_PROGRESS', ?, 'Measurement test')
				""", processId, fileId, userId, now);
	}

	@AfterEach
	void tearDown() {
		jdbc.update("delete from process_measurements where process_id = ?", processId);
		jdbc.update("delete from business_processes where id = ?", processId);
		jdbc.update("delete from uploaded_files where id = ?", fileId);
		jdbc.update("delete from app_users where id = ?", userId);
	}

	@Test
	void storesReturnsAndRecordsCommittedMeasurement() throws Exception {
		AppUserPrincipal principal = new AppUserPrincipal(
				userId, "measurement-operator", "not-used", "Measurement operator",
				UserRole.OPERATOR, Set.of(), true);

		mockMvc.perform(post("/api/v1/processes/{processId}/measurements", processId)
				.with(user(principal))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":42.5}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.processId").value(processId.toString()))
				.andExpect(jsonPath("$.metric").value("completion.percent"))
				.andExpect(jsonPath("$.value").value(42.5))
				.andExpect(jsonPath("$.unit").value("percent"));

		mockMvc.perform(get("/api/v1/processes/{processId}/measurements", processId)
				.with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].value").value(42.5));

		var summary = meterRegistry.find("business.process.measurement")
				.tag("metric", "completion.percent")
				.tag("unit", "percent")
				.summary();
		assertThat(summary).isNotNull();
		assertThat(summary.count()).isGreaterThanOrEqualTo(1);
	}

	@Test
	void rejectsOutOfRangeMeasurement() throws Exception {
		AppUserPrincipal principal = new AppUserPrincipal(
				userId, "measurement-operator", "not-used", "Measurement operator",
				UserRole.OPERATOR, Set.of(), true);

		mockMvc.perform(post("/api/v1/processes/{processId}/measurements", processId)
				.with(user(principal))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"value\":101}"))
				.andExpect(status().isBadRequest());
	}
}
