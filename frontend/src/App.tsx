import { Navigate, Route, Routes } from 'react-router-dom'

import { AppShell } from '@/components/layout/AppShell'
import { CompaniesPage } from '@/features/companies/CompaniesPage'
import { CompanyDetailPage } from '@/features/companies/CompanyDetailPage'
import { NewCompanyPage } from '@/features/companies/NewCompanyPage'
import { EmployeeDetailPage } from '@/features/employees/EmployeeDetailPage'
import { EmployeesPage } from '@/features/employees/EmployeesPage'
import { NewEmployeePage } from '@/features/employees/NewEmployeePage'
import { HomePage } from '@/features/home/HomePage'
import { SystemStatusPage } from '@/features/system-status/SystemStatusPage'

export default function App() {
  return (
    <AppShell>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/empresas" element={<CompaniesPage />} />
        <Route path="/empresas/nova" element={<NewCompanyPage />} />
        <Route path="/empresas/:id" element={<CompanyDetailPage />} />
        <Route path="/funcionarios" element={<EmployeesPage />} />
        <Route path="/funcionarios/novo" element={<NewEmployeePage />} />
        <Route path="/funcionarios/:id" element={<EmployeeDetailPage />} />
        <Route path="/status" element={<SystemStatusPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AppShell>
  )
}
