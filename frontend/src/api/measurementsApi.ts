import { apiRequest } from './client'
import {
  isProcessMeasurement,
  isProcessMeasurementList,
  type ProcessMeasurement,
} from '../types/measurements'

export const measurementsApi = {
  async list(
    processId: string,
    signal?: AbortSignal,
  ): Promise<ProcessMeasurement[]> {
    const payload = await apiRequest<unknown>(
      `/processes/${encodeURIComponent(processId)}/measurements`,
      { signal },
    )
    if (!isProcessMeasurementList(payload)) {
      throw new Error('El backend devolvió mediciones inválidas')
    }
    return payload
  },

  async record(
    processId: string,
    value: number,
  ): Promise<ProcessMeasurement> {
    const payload = await apiRequest<unknown>(
      `/processes/${encodeURIComponent(processId)}/measurements`,
      { method: 'POST', body: JSON.stringify({ value }) },
      { csrf: true },
    )
    if (!isProcessMeasurement(payload)) {
      throw new Error('El backend devolvió una medición inválida')
    }
    return payload
  },
}
