<#
.SYNOPSIS
    Smoke test against a running SST Hub stack (Windows PowerShell 5.1+).

.DESCRIPTION
    Checks that backend health is 200/UP (waits up to 120 s for startup), that the clinic WSDL
    is published, that getExamResult returns the synthetic FIT result for CLN-1001, that a company
    and an employee can be registered and found, that an exam can be scheduled and performed, that
    a slow clinic answers 503 without changing the exam, that a FIT clinic result completes it, and
    that its ASO is issued once with an integration event that the outbox dispatcher delivers
    (the simulated target is set to NORMAL).
    Safe to rerun.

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

# 6. Clinic result: a slow clinic answers 503 and leaves the exam pending; a FIT result completes it.
#    Simulated references are unique per run, so the script can run repeatedly.
$examUrl = "$api/exams/$($pending.items[0].id)"
$runId = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

function Set-ClinicReference([int]$version, [string]$reference) {
    $body = @{ version = $version; clinicReference = $reference } | ConvertTo-Json -Compress
    (Invoke-RestMethod -Uri "$examUrl/clinic-reference" -Method Put -ContentType 'application/json' -Body $body -TimeoutSec 15).version
}

$version = Set-ClinicReference (Invoke-RestMethod -Uri $examUrl -TimeoutSec 15).version "SIM-$runId-SLOW"
$status = 0
$errorBody = ''
try {
    Invoke-WebRequest -Uri "$examUrl/request-result" -Method Post -UseBasicParsing -TimeoutSec 15 -ContentType 'application/json' `
        -Body (@{ version = $version } | ConvertTo-Json -Compress) | Out-Null
} catch [System.Net.WebException] {
    $status = [int]$_.Exception.Response.StatusCode
    $errorBody = $_.ErrorDetails.Message
}
if ($status -ne 503 -or $errorBody -notmatch '"code":"CLINIC_UNAVAILABLE"') { Fail "slow clinic did not return 503 CLINIC_UNAVAILABLE (HTTP $status)" }
$after = Invoke-RestMethod -Uri $examUrl -TimeoutSec 15
if ($after.status -ne 'RESULT_PENDING' -or $after.version -ne $version) { Fail 'exam changed after the clinic failure' }
if ($after.clinicRequests[0].outcome -ne 'UNAVAILABLE') { Fail 'failed clinic request was not logged' }
Pass 'slow clinic returned 503 CLINIC_UNAVAILABLE and the exam stayed pending (attempt logged)'

$version = Set-ClinicReference $version "SIM-$runId-FIT"
$result = Invoke-RestMethod -Uri "$examUrl/request-result" -Method Post -ContentType 'application/json' `
    -Body (@{ version = $version } | ConvertTo-Json -Compress) -TimeoutSec 15
if ($result.outcome -ne 'COMPLETED' -or $result.exam.status -ne 'COMPLETED' -or $result.exam.result.conclusion -ne 'FIT') {
    Fail "exam not completed with a FIT result (outcome $($result.outcome))"
}
Pass 'clinic result FIT recorded and the exam completed'

# 7. ASO: issuing it for the completed exam records an ASO_ISSUED event; a second issuance is refused.
$aso = Invoke-RestMethod -Uri "$examUrl/aso" -Method Post -TimeoutSec 15
if ($aso.conclusion -ne 'FIT' -or $aso.event.eventType -ne 'ASO_ISSUED') { Fail "unexpected ASO (conclusion $($aso.conclusion))" }
$status = 0
try {
    Invoke-WebRequest -Uri "$examUrl/aso" -Method Post -UseBasicParsing -TimeoutSec 15 | Out-Null
} catch [System.Net.WebException] {
    $status = [int]$_.Exception.Response.StatusCode
}
if ($status -ne 409) { Fail "second ASO issuance returned HTTP $status" }
Pass 'ASO issued with its ASO_ISSUED event; a second issuance is refused (409)'

# 8. Outbox: with the simulated target available, the dispatcher delivers the event (up to 30 s).
Invoke-RestMethod -Uri "$api/outbox/target" -Method Put -ContentType 'application/json' -Body '{"mode":"NORMAL"}' -TimeoutSec 15 | Out-Null
$processed = $false
for ($i = 0; $i -lt 30 -and -not $processed; $i++) {
    $processed = (Invoke-RestMethod -Uri "$api/asos/$($aso.id)" -TimeoutSec 15).event.status -eq 'PROCESSED'
    if (-not $processed) { Start-Sleep -Seconds 1 }
}
if (-not $processed) { Fail 'ASO event not processed within 30 s' }
Pass 'ASO_ISSUED event delivered by the outbox dispatcher (PROCESSED)'

Write-Host 'Smoke test passed.'
