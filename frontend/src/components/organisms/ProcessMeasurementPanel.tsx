import { useEffect, useState, type FormEvent } from 'react'
import { measurementsApi } from '../../api/measurementsApi'
import { useAuth } from '../../app/authContext'
import type { ProcessMeasurement } from '../../types/measurements'
import { formatUtcDate } from '../../utils/format'
import { Button } from '../atoms/Button'

type MeasurementsState =
  | { status: 'loading'; data: ProcessMeasurement[]; message: string }
  | { status: 'ready'; data: ProcessMeasurement[]; message: string }
  | { status: 'error'; data: ProcessMeasurement[]; message: string }

export function ProcessMeasurementPanel({ processId }: { processId: string }) {
  const auth = useAuth()
  const [state, setState] = useState<MeasurementsState>({
    status: 'loading',
    data: [],
    message: '',
  })
  const [reload, setReload] = useState(0)
  const [value, setValue] = useState('')
  const [isSaving, setIsSaving] = useState(false)
  const [saveMessage, setSaveMessage] = useState('')
  const [saveFailed, setSaveFailed] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    void measurementsApi
      .list(processId, controller.signal)
      .then((data) => setState({ status: 'ready', data, message: '' }))
      .catch((error: unknown) => {
        if (error instanceof DOMException && error.name === 'AbortError') return
        setState({
          status: 'error',
          data: [],
          message:
            error instanceof Error
              ? error.message
              : 'No fue posible cargar las mediciones.',
        })
      })
    return () => controller.abort()
  }, [processId, reload])

  const isReadOnly =
    auth.status !== 'authenticated' || auth.user.role === 'AUDITOR'

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const numericValue = Number(value)
    if (!Number.isFinite(numericValue) || numericValue < 0 || numericValue > 100) {
      setSaveFailed(true)
      setSaveMessage('Captura un porcentaje entre 0 y 100.')
      return
    }

    setIsSaving(true)
    setSaveMessage('')
    setSaveFailed(false)
    try {
      await measurementsApi.record(processId, numericValue)
      setValue('')
      setSaveMessage('Medición guardada y publicada para observabilidad.')
      setState((current) => ({ ...current, status: 'loading' }))
      setReload((current) => current + 1)
    } catch (error) {
      setSaveFailed(true)
      setSaveMessage(
        error instanceof Error
          ? error.message
          : 'No fue posible guardar la medición.',
      )
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <section className="data-card" aria-labelledby="measurements-title">
      <div className="data-card-heading">
        <div>
          <p className="label">Dato monitorizable</p>
          <h2 id="measurements-title">Avance del proceso</h2>
        </div>
        {state.status !== 'loading' && (
          <Button
            variant="secondary"
            type="button"
            onClick={() => {
              setState((current) => ({ ...current, status: 'loading' }))
              setReload((current) => current + 1)
            }}
          >
            Actualizar
          </Button>
        )}
      </div>

      {!isReadOnly && (
        <form className="measurement-form" onSubmit={(event) => void handleSubmit(event)}>
          <label className="field">
            <span className="field-label">Avance (%)</span>
            <input
              type="number"
              min="0"
              max="100"
              step="0.01"
              inputMode="decimal"
              value={value}
              onChange={(event) => setValue(event.target.value)}
              required
              aria-describedby="measurement-help"
            />
          </label>
          <Button type="submit" disabled={isSaving}>
            {isSaving ? 'Guardando…' : 'Registrar medición'}
          </Button>
          <p id="measurement-help" className="field-hint">
            Se guarda en PostgreSQL y se emite como métrica sólo al confirmar la transacción.
          </p>
        </form>
      )}

      {saveMessage && (
        <p className={saveFailed ? 'form-error' : 'form-success'} role="status">
          {saveMessage}
        </p>
      )}

      <div aria-live="polite">
        {state.status === 'loading' && <p>Cargando mediciones…</p>}
        {state.status === 'error' && (
          <div className="error-panel" role="alert">
            <p>{state.message}</p>
          </div>
        )}
      </div>

      {state.status === 'ready' && state.data.length === 0 && (
        <p className="empty-state">Todavía no existen mediciones.</p>
      )}

      {state.status === 'ready' && state.data.length > 0 && (
        <MeasurementChart measurements={state.data} />
      )}
    </section>
  )
}

function MeasurementChart({ measurements }: { measurements: ProcessMeasurement[] }) {
  const width = 700
  const height = 240
  const padding = 32
  const usableWidth = width - padding * 2
  const usableHeight = height - padding * 2
  const points = measurements.map((measurement, index) => {
    const x =
      measurements.length === 1
        ? width / 2
        : padding + (index / (measurements.length - 1)) * usableWidth
    const y = padding + (1 - measurement.value / 100) * usableHeight
    return { x, y, measurement }
  })
  const last = measurements.at(-1)

  return (
    <figure className="measurement-chart">
      <figcaption>
        <strong>{last?.value.toLocaleString('es-MX')}%</strong>
        <span>Último valor · {last ? formatUtcDate(last.recordedAt) : '—'}</span>
      </figcaption>
      <svg
        viewBox={`0 0 ${width} ${height}`}
        role="img"
        aria-labelledby="measurement-chart-title measurement-chart-description"
      >
        <title id="measurement-chart-title">Historial de avance del proceso</title>
        <desc id="measurement-chart-description">
          Serie cronológica de porcentajes de avance entre cero y cien.
        </desc>
        {[0, 25, 50, 75, 100].map((tick) => {
          const y = padding + (1 - tick / 100) * usableHeight
          return (
            <g key={tick}>
              <line className="chart-grid-line" x1={padding} x2={width - padding} y1={y} y2={y} />
              <text className="chart-axis-label" x={4} y={y + 4}>{tick}%</text>
            </g>
          )
        })}
        {points.length > 1 && (
          <polyline
            className="chart-line"
            points={points.map(({ x, y }) => `${x},${y}`).join(' ')}
          />
        )}
        {points.map(({ x, y, measurement }) => (
          <circle key={measurement.id} className="chart-point" cx={x} cy={y} r="5">
            <title>{`${measurement.value}% · ${formatUtcDate(measurement.recordedAt)}`}</title>
          </circle>
        ))}
      </svg>
      <ol className="visually-hidden">
        {measurements.map((measurement) => (
          <li key={measurement.id}>
            {measurement.value}% registrado por {measurement.recordedBy} el{' '}
            {formatUtcDate(measurement.recordedAt)}
          </li>
        ))}
      </ol>
    </figure>
  )
}
