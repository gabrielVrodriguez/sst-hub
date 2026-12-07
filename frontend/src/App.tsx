import { Navigate, Route, Routes } from 'react-router-dom'

import { AppShell } from '@/components/layout/AppShell'
import { DemoModeProvider } from '@/demo/DemoModeProvider'
import { AsoDetailPage } from '@/features/asos/AsoDetailPage'
import { AsosPage } from '@/features/asos/AsosPage'
import { CompaniesPage } from '@/features/companies/CompaniesPage'
import { CompanyDetailPage } from '@/features/companies/CompanyDetailPage'
import { NewCompanyPage } from '@/features/companies/NewCompanyPage'
import { EmployeeDetailPage } from '@/features/employees/EmployeeDetailPage'
import { EmployeesPage } from '@/features/employees/EmployeesPage'
import { NewEmployeePage } from '@/features/employees/NewEmployeePage'
import { ExamDetailPage } from '@/features/exams/ExamDetailPage'
import { ExamsPage } from '@/features/exams/ExamsPage'
import { ScheduleExamPage } from '@/features/exams/ScheduleExamPage'
import { HomePage } from '@/features/home/HomePage'
import { IntegrationPage } from '@/features/outbox/IntegrationPage'
import { SystemStatusPage } from '@/features/system-status/SystemStatusPage'

export default function App() {
  return (
    <DemoModeProvider>
      <AppShell>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/empresas" element={<CompaniesPage />} />
          <Route path="/empresas/nova" element={<NewCompanyPage />} />
          <Route path="/empresas/:id" element={<CompanyDetailPage />} />
          <Route path="/funcionarios" element={<EmployeesPage />} />
          <Route path="/funcionarios/novo" element={<NewEmployeePage />} />
          <Route path="/funcionarios/:id" element={<EmployeeDetailPage />} />
          <Route path="/exames" element={<ExamsPage />} />
          <Route path="/exames/novo" element={<ScheduleExamPage />} />
          <Route path="/exames/:id" element={<ExamDetailPage />} />
          <Route path="/asos" element={<AsosPage />} />
          <Route path="/asos/:id" element={<AsoDetailPage />} />
          <Route path="/integracao" element={<IntegrationPage />} />
          <Route path="/status" element={<SystemStatusPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AppShell>
    </DemoModeProvider>
  )
}
