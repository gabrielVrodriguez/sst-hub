import { Link } from 'react-router-dom'

import { PageHeader } from '@/components/layout/PageHeader'
import { SectionPanel } from '@/components/layout/SectionPanel'
import { Button } from '@/components/ui/button'

export function HomePage() {
  return (
    <>
      <PageHeader
        title="Visão geral"
        description="Gestão do fluxo de exames ocupacionais e emissão de ASO."
        breadcrumbs={[{ label: 'Início' }]}
      />
      <div className="grid gap-4 lg:grid-cols-2">
        <SectionPanel title="Fluxo operacional" description="Etapas que o SST Hub coordena.">
          <ol className="list-decimal space-y-1 pl-5 text-sm">
            <li>Cadastro de empresas e funcionários</li>
            <li>Agendamento de exames ocupacionais</li>
            <li>Resultado do exame via integração SOAP com a clínica</li>
            <li>Emissão do ASO</li>
            <li>Evento de integração processado de forma confiável (Outbox)</li>
          </ol>
        </SectionPanel>
        <SectionPanel title="Ambiente" description="Este ambiente usa exclusivamente dados sintéticos.">
          <p className="mb-3 text-sm text-muted-foreground">
            Confira se o backend, o banco de dados e a clínica parceira estão disponíveis.
          </p>
          <Button asChild size="sm">
            <Link to="/status">Ver status do sistema</Link>
          </Button>
        </SectionPanel>
      </div>
    </>
  )
}
