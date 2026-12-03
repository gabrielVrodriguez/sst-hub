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

echo "Smoke test passed."
