<#
.SYNOPSIS
    Smoke test against a running SST Hub stack (Windows PowerShell 5.1+).

.DESCRIPTION
    Checks that backend health is 200/UP (waits up to 120 s for startup), that the clinic WSDL
    is published, and that getExamResult returns the synthetic FIT result for CLN-1001.

.EXAMPLE
    .\scripts\smoke.ps1
    .\scripts\smoke.ps1 -BaseUrl http://localhost:8080
#>
param(
    [string]$BaseUrl = 'http://localhost:8080'
)

$ErrorActionPreference = 'Stop'
$healthUrl = "$BaseUrl/sst-hub-backend/api/health"
$soapUrl = "$BaseUrl/legacy-soap-provider/ClinicResultService"

function Fail([string]$message) {
    Write-Host "FAIL: $message" -ForegroundColor Red
    exit 1
}

function Pass([string]$message) {
    Write-Host "PASS: $message" -ForegroundColor Green
}

function Get-Status([string]$url) {
    try {
        return (Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 15).StatusCode
    } catch [System.Net.WebException] {
        if ($_.Exception.Response) { return [int]$_.Exception.Response.StatusCode }
        return 0
    }
}

# 1. Health: 200 with overall status UP.
$attempt = 0
while ((Get-Status $healthUrl) -ne 200) {
    $attempt++
    if ($attempt -ge 24) { Fail "health did not return 200 within 120 s ($healthUrl)" }
    Start-Sleep -Seconds 5
}
$health = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 15
if ($health.status -ne 'UP') { Fail "health body is not UP" }
Pass "backend health is UP ($healthUrl)"

# 2. WSDL published.
$wsdl = Invoke-WebRequest -Uri "$soapUrl`?wsdl" -UseBasicParsing -TimeoutSec 15
if ($wsdl.Content -notmatch 'getExamResult') { Fail "WSDL not reachable at $soapUrl?wsdl" }
Pass "clinic WSDL published"

# 3. getExamResult for a known synthetic reference.
$envelope = '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:clin="urn:ssthub:clinic:v1"><soapenv:Body><clin:getExamResult><clin:clinicReference>CLN-1001</clin:clinicReference></clin:getExamResult></soapenv:Body></soapenv:Envelope>'
$response = Invoke-WebRequest -Uri $soapUrl -Method Post -UseBasicParsing -TimeoutSec 15 `
    -ContentType 'text/xml; charset=utf-8' `
    -Headers @{ SOAPAction = '"urn:ssthub:clinic:v1:getExamResult"' } `
    -Body $envelope
if ($response.Content -notmatch 'resultStatus>COMPLETED<') { Fail "unexpected getExamResult status: $($response.Content)" }
if ($response.Content -notmatch 'professionalConclusion>FIT<') { Fail "unexpected getExamResult conclusion: $($response.Content)" }
Pass "getExamResult(CLN-1001) returned COMPLETED/FIT"

# 4. Registry: register a company and an employee (201, or 409 when the script already ran), then find them.
$api = "$BaseUrl/sst-hub-backend/api"

function Invoke-Register([string]$url, [hashtable]$body) {
    try {
        Invoke-WebRequest -Uri $url -Method Post -UseBasicParsing -TimeoutSec 15 `
            -ContentType 'application/json; charset=utf-8' -Body ($body | ConvertTo-Json -Compress) | Out-Null
    } catch [System.Net.WebException] {
        $status = [int]$_.Exception.Response.StatusCode
        if ($status -ne 409) { Fail "registration at $url returned HTTP $status" }
    }
}

Invoke-Register "$api/companies" @{ legalName = 'Smoke Test Industria Ltda'; cnpj = 'SS.T00.000/0001-40' }
$companies = Invoke-RestMethod -Uri "$api/companies?q=SST00000000140" -TimeoutSec 15
if ($companies.totalItems -lt 1) { Fail 'registered company not found by CNPJ' }
$companyId = $companies.items[0].id
Pass "company registered and found by alphanumeric CNPJ (id $companyId)"

Invoke-Register "$api/employees" @{
    companyId = $companyId; cpf = '390.533.447-05'; fullName = 'Smoke Test Worker'
    birthDate = '1990-01-15'; admissionDate = '2024-03-01'; jobTitle = 'Operator'; department = 'Production'
}
$employees = Invoke-RestMethod -Uri "$api/employees?companyId=$companyId&q=390533" -TimeoutSec 15
if ($employees.totalItems -lt 1 -or $employees.items[0].maskedCpf -ne '***.533.447-**') { Fail 'employee not found or CPF not masked' }
Pass 'employee registered and found with masked CPF'

# 5. Exams: schedule a periodic exam (409 when one is already open), register it as performed.
$employeeId = $employees.items[0].id
Invoke-Register "$api/exams" @{ employeeId = $employeeId; examType = 'PERIODIC'; scheduledDate = (Get-Date).AddDays(30).ToString('yyyy-MM-dd') }
$scheduled = Invoke-RestMethod -Uri "$api/exams?employeeId=$employeeId&type=PERIODIC&status=SCHEDULED" -TimeoutSec 15
if ($scheduled.totalItems -ge 1) {
    $exam = Invoke-RestMethod -Uri "$api/exams/$($scheduled.items[0].id)" -TimeoutSec 15
    Invoke-RestMethod -Uri "$api/exams/$($exam.id)/performed" -Method Post -ContentType 'application/json' `
        -Body (@{ version = $exam.version } | ConvertTo-Json -Compress) -TimeoutSec 15 | Out-Null
}
$pending = Invoke-RestMethod -Uri "$api/exams?employeeId=$employeeId&type=PERIODIC&status=RESULT_PENDING" -TimeoutSec 15
if ($pending.totalItems -ne 1) { Fail 'periodic exam is not awaiting its result' }
Pass 'exam scheduled and registered as performed (awaiting result)'

Write-Host 'Smoke test passed.'
