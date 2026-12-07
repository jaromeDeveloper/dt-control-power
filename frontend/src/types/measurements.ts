export interface ProcessMeasurement {
  id: string
  processId: string
  metric: 'completion.percent'
  value: number
  unit: 'percent'
  recordedBy: string
  recordedAt: string
}

export function isProcessMeasurementList(
  value: unknown,
): value is ProcessMeasurement[] {
  return Array.isArray(value) && value.every(isProcessMeasurement)
}

export function isProcessMeasurement(value: unknown): value is ProcessMeasurement {
  if (typeof value !== 'object' || value === null) return false
  const candidate = value as Record<string, unknown>
  return (
    typeof candidate.id === 'string' &&
    typeof candidate.processId === 'string' &&
    candidate.metric === 'completion.percent' &&
    typeof candidate.value === 'number' &&
    candidate.unit === 'percent' &&
    typeof candidate.recordedBy === 'string' &&
    typeof candidate.recordedAt === 'string'
  )
}
