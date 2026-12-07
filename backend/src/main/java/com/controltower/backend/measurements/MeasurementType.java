package com.controltower.backend.measurements;

public enum MeasurementType {
	COMPLETION_PERCENT("completion.percent", "percent");

	private final String metricName;
	private final String unit;

	MeasurementType(String metricName, String unit) {
		this.metricName = metricName;
		this.unit = unit;
	}

	public String metricName() { return metricName; }
	public String unit() { return unit; }
}
