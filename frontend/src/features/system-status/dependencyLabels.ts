/** Human-readable names for the dependencies reported by the backend health check. */
const labels: Record<string, { name: string; description: string }> = {
  database: { name: 'Banco de dados', description: 'MySQL via datasource SstHubDS' },
  clinicProvider: { name: 'Clínica parceira (SOAP)', description: 'Serviço legado de resultados de exames' },
}

export function dependencyLabel(key: string) {
  return labels[key] ?? { name: key, description: '' }
}
