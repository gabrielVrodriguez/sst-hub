package com.ssthub.adapters.inbound.rest;

import com.ssthub.adapters.inbound.rest.company.CompanyResponse;
import com.ssthub.adapters.inbound.rest.employee.EmployeeListItem;
import com.ssthub.adapters.inbound.rest.employee.EmployeeRequest;
import com.ssthub.adapters.inbound.rest.employee.EmployeeResponse;
import com.ssthub.application.employee.EmployeeCommand;
import com.ssthub.application.employee.EmployeeSummary;
import com.ssthub.application.employee.EmployeeWithCompany;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegistryDtoMappingTest {

    private static final Company COMPANY = Company.restore(1L, Cnpj.parse("12ABC34501DE35"), "Alfa Ltda", null);
    private static final Cpf CPF = Cpf.parse("52998224725");

    @Test
    @DisplayName("company response formats the CNPJ")
    void companyResponse() {
        CompanyResponse response = CompanyResponse.from(COMPANY);

        assertEquals("12.ABC.345/01DE-35", response.getCnpj());
        assertEquals("Alfa Ltda", response.getLegalName());
    }

    @Test
    @DisplayName("employee detail exposes the full formatted CPF and the company name")
    void employeeDetail() {
        Employee employee = Employee.restore(5L, 1L, CPF, new EmployeeDetails("Ana Souza",
                LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Soldadora", "Produção", null));

        EmployeeResponse response = EmployeeResponse.from(new EmployeeWithCompany(employee, COMPANY));

        assertEquals("529.982.247-25", response.getCpf());
        assertEquals("Alfa Ltda", response.getCompanyLegalName());
    }

    @Test
    @DisplayName("employee list items only carry the masked CPF")
    void employeeListItem() {
        EmployeeListItem item = EmployeeListItem.from(new EmployeeSummary(5L, "Ana Souza", CPF, 1L, "Alfa Ltda",
                "Soldadora", "Produção", null, LocalDate.of(2020, 1, 6)));

        assertEquals("***.982.247-**", item.getMaskedCpf());
    }

    @Test
    @DisplayName("employee request maps to the command with all details")
    void employeeRequest() {
        EmployeeRequest request = new EmployeeRequest();
        request.setCompanyId(1L);
        request.setCpf("529.982.247-25");
        request.setFullName("Ana Souza");
        request.setBirthDate(LocalDate.of(1990, 5, 10));
        request.setAdmissionDate(LocalDate.of(2020, 1, 6));
        request.setJobTitle("Soldadora");
        request.setDepartment("Produção");

        EmployeeCommand command = request.toCommand();

        assertEquals(1L, command.getCompanyId());
        assertEquals("Soldadora", command.getDetails().getJobTitle());
        assertEquals(LocalDate.of(2020, 1, 6), command.getDetails().getAdmissionDate());
    }
}
