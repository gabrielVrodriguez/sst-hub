#!/usr/bin/env sh
# Smoke test against a running SST Hub stack.
#
#   scripts/smoke.sh [base-url]        default base-url: http://localhost:8080
#
# Checks: backend health is 200/UP (waits up to 120 s for startup), the clinic WSDL is
# published, and getExamResult returns the synthetic FIT result for CLN-1001.
set -eu

BASE_URL="${1:-http://localhost:8080}"
HEALTH_URL="$BASE_URL/sst-hub-backend/api/health"
SOAP_URL="$BASE_URL/legacy-soap-provider/ClinicResultService"

fail() { echo "FAIL: $1" >&2; exit 1; }
pass() { echo "PASS: $1"; }

# 1. Health: 200 with overall status UP.
attempt=0
until [ "$(curl -s -o /dev/null -w '%{http_code}' "$HEALTH_URL")" = "200" ]; do
  attempt=$((attempt + 1))
  [ "$attempt" -ge 24 ] && fail "health did not return 200 within 120 s: $(curl -s "$HEALTH_URL")"
  sleep 5
done
curl -s "$HEALTH_URL" | grep -q '"status":"UP"' || fail "health body is not UP"
pass "backend health is UP ($HEALTH_URL)"

# 2. WSDL published.
curl -fs "$SOAP_URL?wsdl" | grep -q 'getExamResult' || fail "WSDL not reachable at $SOAP_URL?wsdl"
pass "clinic WSDL published"

# 3. getExamResult for a known synthetic reference.
ENVELOPE='<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:clin="urn:ssthub:clinic:v1"><soapenv:Body><clin:getExamResult><clin:clinicReference>CLN-1001</clin:clinicReference></clin:getExamResult></soapenv:Body></soapenv:Envelope>'
RESPONSE="$(curl -fs -H 'Content-Type: text/xml; charset=utf-8' -H 'SOAPAction: "urn:ssthub:clinic:v1:getExamResult"' -d "$ENVELOPE" "$SOAP_URL")" \
  || fail "getExamResult call failed"
echo "$RESPONSE" | grep -q 'resultStatus>COMPLETED<' || fail "unexpected getExamResult status: $RESPONSE"
echo "$RESPONSE" | grep -q 'professionalConclusion>FIT<' || fail "unexpected getExamResult conclusion: $RESPONSE"
pass "getExamResult(CLN-1001) returned COMPLETED/FIT"

# 4. Registry: register a company and an employee (201, or 409 when the script already ran), then find them.
API="$BASE_URL/sst-hub-backend/api"
JSON='Content-Type: application/json'
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/companies" -H "$JSON"   -d '{"legalName":"Smoke Test Industria Ltda","cnpj":"SS.T00.000/0001-40"}')
[ "$code" = "201" ] || [ "$code" = "409" ] || fail "company registration returned HTTP $code"
COMPANIES="$(curl -fs "$API/companies?q=SST00000000140")" || fail "company search failed"
COMPANY_ID="$(echo "$COMPANIES" | sed -n 's/.*"id":\([0-9][0-9]*\).*/\1/p')"
[ -n "$COMPANY_ID" ] || fail "registered company not found by CNPJ: $COMPANIES"
pass "company registered and found by alphanumeric CNPJ (id $COMPANY_ID)"

code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/employees" -H "$JSON"   -d "{\"companyId\":$COMPANY_ID,\"cpf\":\"390.533.447-05\",\"fullName\":\"Smoke Test Worker\",\"birthDate\":\"1990-01-15\",\"admissionDate\":\"2024-03-01\",\"jobTitle\":\"Operator\",\"department\":\"Production\"}")
[ "$code" = "201" ] || [ "$code" = "409" ] || fail "employee registration returned HTTP $code"
EMPLOYEES="$(curl -fs "$API/employees?companyId=$COMPANY_ID&q=390533")" || fail "employee search failed"
echo "$EMPLOYEES" | grep -q '"maskedCpf":"\*\*\*.533.447-\*\*"' || fail "employee not found or CPF not masked: $EMPLOYEES"
pass "employee registered and found with masked CPF"

# 5. Exams: schedule a periodic exam (409 when one is already open), register it as performed.
EMPLOYEE_ID="$(echo "$EMPLOYEES" | sed -n 's/.*"id":\([0-9][0-9]*\).*/\1/p')"
EXAM_DATE="$(date -d '+30 days' +%F 2>/dev/null || date -v+30d +%F)"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/exams" -H "$JSON"   -d "{\"employeeId\":$EMPLOYEE_ID,\"examType\":\"PERIODIC\",\"scheduledDate\":\"$EXAM_DATE\"}")
[ "$code" = "201" ] || [ "$code" = "409" ] || fail "exam scheduling returned HTTP $code"
SCHEDULED="$(curl -fs "$API/exams?employeeId=$EMPLOYEE_ID&type=PERIODIC&status=SCHEDULED")" || fail "exam search failed"
EXAM_ID="$(echo "$SCHEDULED" | sed -n 's/.*"id":\([0-9][0-9]*\).*/\1/p')"
if [ -n "$EXAM_ID" ]; then
  VERSION="$(curl -fs "$API/exams/$EXAM_ID" | sed -n 's/.*"version":\([0-9][0-9]*\).*/\1/p')"
  curl -fs -o /dev/null -X POST "$API/exams/$EXAM_ID/performed" -H "$JSON" -d "{\"version\":$VERSION}"     || fail "registering the exam as performed failed"
fi
curl -fs "$API/exams?employeeId=$EMPLOYEE_ID&type=PERIODIC&status=RESULT_PENDING" | grep -q '"totalItems":1'   || fail "periodic exam is not awaiting its result"
pass "exam scheduled and registered as performed (awaiting result)"

echo "Smoke test passed."
