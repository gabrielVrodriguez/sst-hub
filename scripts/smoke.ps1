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

Write-Host 'Smoke test passed.'
