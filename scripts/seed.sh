#!/usr/bin/env sh
# Synthetic seed data for a running SST Hub stack, created through the public REST API so every
# record goes through the domain rules, the SOAP clinic and the outbox (no SQL inserts).
#
#   scripts/seed.sh [base-url]                        default base-url: http://localhost:8080
#   docker compose --profile seed run --rm seed       same, from a container (no host tools needed)
#
# Creates 3 companies (one with an alphanumeric CNPJ), 8 employees and exams in every status:
# completed FIT/UNFIT with ASOs (their events are delivered by the dispatcher), awaiting result,
# scheduled with and without a clinic reference, cancelled, and one completed exam left without
# ASO for the demo. All documents and clinic references are fixed and synthetic, so a rerun
# finds what exists and creates nothing new.
set -eu

BASE_URL="${1:-${SEED_BASE_URL:-http://localhost:8080}}"
API="$BASE_URL/sst-hub-backend/api"
JSON='Content-Type: application/json; charset=utf-8'

fail() { echo "SEED FAILED: $1" >&2; exit 1; }
log() { echo "seed: $1"; }

# --- HTTP helpers -------------------------------------------------------------------------
# request METHOD PATH [BODY] -> sets CODE and BODY
request() {
  if [ $# -ge 3 ]; then
    response="$(curl -sS -w '\n%{http_code}' -X "$1" "$API$2" -H "$JSON" --data-binary "$3")" || fail "$1 $2 unreachable"
  else
    response="$(curl -sS -w '\n%{http_code}' -X "$1" "$API$2")" || fail "$1 $2 unreachable"
  fi
  CODE="$(printf '%s\n' "$response" | tail -n 1)"
  BODY="$(printf '%s\n' "$response" | sed '$d')"
}

# Value of a top-level numeric or string field in a JSON body (the API never nests these names).
number_of() { printf '%s' "$2" | sed -n "s/.*\"$1\":\([0-9][0-9]*\).*/\1/p" | head -n 1; }
string_of() { printf '%s' "$2" | sed -n "s/.*\"$1\":\"\([^\"]*\)\".*/\1/p" | head -n 1; }
# Id of the item of a page response requested with size=1 (empty when there is none).
first_id() { printf '%s' "$1" | grep -o '"id":[0-9]*' | head -n 1 | cut -d: -f2; }

day() { date -u -d "@$(( $(date -u +%s) + $1 * 86400 ))" +%F; }

# --- Wait for the stack -------------------------------------------------------------------
attempt=0
until [ "$(curl -s -o /dev/null -w '%{http_code}' "$API/health")" = "200" ]; do
  attempt=$((attempt + 1))
  [ "$attempt" -ge 40 ] && fail "backend health did not return 200 within 120 s ($API/health)"
  sleep 3
done
log "backend is up at $BASE_URL"

request PUT /outbox/target '{"mode":"NORMAL"}'
[ "$CODE" = "200" ] || fail "setting the integration target to NORMAL returned HTTP $CODE"

# --- Registry -----------------------------------------------------------------------------
# company LEGAL_NAME TRADE_NAME CNPJ -> COMPANY_ID
company() {
  request POST /companies "{\"legalName\":\"$1\",\"tradeName\":\"$2\",\"cnpj\":\"$3\"}"
  case "$CODE" in
    201) COMPANY_ID="$(number_of id "$BODY")" ;;
    409) request GET "/companies?q=$(printf '%s' "$3" | tr -cd 'A-Za-z0-9')&size=1"; COMPANY_ID="$(first_id "$BODY")" ;;
    *) fail "company $3 returned HTTP $CODE: $BODY" ;;
  esac
  [ -n "$COMPANY_ID" ] || fail "company $3 not found after registration"
}

# employee COMPANY_ID CPF NAME BIRTH ADMISSION JOB DEPARTMENT -> EMPLOYEE_ID
employee() {
  request POST /employees "{\"companyId\":$1,\"cpf\":\"$2\",\"fullName\":\"$3\",\"birthDate\":\"$4\",\"admissionDate\":\"$5\",\"jobTitle\":\"$6\",\"department\":\"$7\"}"
  case "$CODE" in
    201) EMPLOYEE_ID="$(number_of id "$BODY")" ;;
    409) request GET "/employees?companyId=$1&q=$2&size=1"; EMPLOYEE_ID="$(first_id "$BODY")" ;;
    *) fail "employee $2 returned HTTP $CODE: $BODY" ;;
  esac
  [ -n "$EMPLOYEE_ID" ] || fail "employee $2 not found after registration"
}

# --- Exams --------------------------------------------------------------------------------
# exam EMPLOYEE_ID TYPE DAYS_AHEAD REFERENCE(or -) TARGET [ASO]
#   TARGET: SCHEDULED | RESULT_PENDING | COMPLETED | CANCELLED; ASO=aso issues the ASO when completed.
# Finds the employee's exam of that type (or schedules it) and advances it only as far as needed.
exam() {
  employee_id="$1"; type="$2"; days="$3"; reference="$4"; target="$5"; want_aso="${6:-}"
  request GET "/exams?employeeId=$employee_id&type=$type&size=1"
  exam_id="$(first_id "$BODY")"
  if [ -z "$exam_id" ]; then
    reference_field=""
    [ "$reference" != "-" ] && reference_field=",\"clinicReference\":\"$reference\""
    request POST /exams "{\"employeeId\":$employee_id,\"examType\":\"$type\",\"scheduledDate\":\"$(day "$days")\"$reference_field}"
    [ "$CODE" = "201" ] || fail "scheduling $type for employee $employee_id returned HTTP $CODE: $BODY"
    exam_id="$(number_of id "$BODY")"
  fi
  request GET "/exams/$exam_id"
  status="$(string_of status "$BODY")"
  version="$(number_of version "$BODY")"

  if [ "$target" = "CANCELLED" ] && [ "$status" = "SCHEDULED" ]; then
    request POST "/exams/$exam_id/cancel" "{\"version\":$version,\"reason\":\"Funcionário transferido para outra unidade (dado sintético).\"}"
    [ "$CODE" = "200" ] || fail "cancelling exam $exam_id returned HTTP $CODE: $BODY"
    status=CANCELLED
  fi
  if [ "$status" = "SCHEDULED" ] && { [ "$target" = "RESULT_PENDING" ] || [ "$target" = "COMPLETED" ]; }; then
    request POST "/exams/$exam_id/performed" "{\"version\":$version}"
    [ "$CODE" = "200" ] || fail "registering exam $exam_id as performed returned HTTP $CODE: $BODY"
    status=RESULT_PENDING; version="$(number_of version "$BODY")"
  fi
  if [ "$status" = "RESULT_PENDING" ] && { [ "$target" = "COMPLETED" ] || [ "$reference" != "-" ]; }; then
    request GET "/exams/$exam_id"
    if ! printf '%s' "$BODY" | grep -q '"outcome":"PENDING"' || [ "$target" = "COMPLETED" ]; then
      request POST "/exams/$exam_id/request-result" "{\"version\":$(number_of version "$BODY")}"
      [ "$CODE" = "200" ] || fail "requesting the result of exam $exam_id returned HTTP $CODE: $BODY"
      printf '%s' "$BODY" | grep -q '"outcome":"COMPLETED"' && status=COMPLETED
    fi
  fi
  if [ "$want_aso" = "aso" ] && [ "$status" = "COMPLETED" ]; then
    request GET "/exams/$exam_id"
    if [ -z "$(number_of asoId "$BODY")" ]; then
      request POST "/exams/$exam_id/aso"
      [ "$CODE" = "201" ] || fail "issuing the ASO of exam $exam_id returned HTTP $CODE: $BODY"
    fi
  fi
  [ "$status" = "$target" ] || fail "exam $exam_id ($type) is $status, expected $target"
  log "exam $exam_id $type -> $status${want_aso:+ + ASO}"
}

company "Metalúrgica Horizonte Ltda" "Horizonte Metais" "48291736000192"; horizonte="$COMPANY_ID"
company "Construtora Vale Verde S.A." "Vale Verde" "SD.HB2.7K5/0001-27"; vale_verde="$COMPANY_ID"
company "Logística Aurora Ltda" "Aurora Log" "73051894000112"; aurora="$COMPANY_ID"
log "companies: $horizonte, $vale_verde, $aurora"

employee "$horizonte" 28491357637 "Mariana Costa Ribeiro" 1988-04-12 2019-03-04 "Soldadora" "Produção"; mariana="$EMPLOYEE_ID"
employee "$horizonte" 61520739877 "Rafael Almeida Souza" 1992-09-30 2021-07-12 "Operador de empilhadeira" "Logística interna"; rafael="$EMPLOYEE_ID"
employee "$horizonte" 90372615406 "Beatriz Nogueira Lima" 1985-01-22 2016-02-01 "Técnica de segurança do trabalho" "SESMT"; beatriz="$EMPLOYEE_ID"
employee "$vale_verde" 14785296364 "Carlos Eduardo Pires" 1979-06-05 2012-08-20 "Mestre de obras" "Obras"; carlos="$EMPLOYEE_ID"
employee "$vale_verde" 35804671901 "Juliana Martins Rocha" 1995-11-17 2023-01-09 "Engenheira civil" "Projetos"; juliana="$EMPLOYEE_ID"
employee "$vale_verde" 72639184555 "Thiago Ferreira Santos" 1990-03-28 2018-05-14 "Eletricista" "Manutenção"; thiago="$EMPLOYEE_ID"
employee "$aurora" 51963028759 "Fernanda Oliveira Gomes" 1993-08-09 2020-10-05 "Motorista" "Frota"; fernanda="$EMPLOYEE_ID"
employee "$aurora" 84027513690 "Lucas Barbosa Teixeira" 1998-12-03 2024-02-19 "Auxiliar de armazém" "Armazém"; lucas="$EMPLOYEE_ID"
log "employees: 8"

exam "$mariana" ADMISSION 0 SIM-SEED01-FIT COMPLETED aso
exam "$rafael" PERIODIC 0 SIM-SEED02-UNFIT COMPLETED aso
exam "$carlos" PERIODIC 0 SIM-SEED03-FIT COMPLETED aso
exam "$juliana" RETURN_TO_WORK 0 SIM-SEED04-PENDING RESULT_PENDING
exam "$beatriz" PERIODIC 5 SIM-SEED05-FIT SCHEDULED
exam "$thiago" DISMISSAL 7 - SCHEDULED
exam "$fernanda" PERIODIC 3 - CANCELLED
exam "$lucas" RISK_CHANGE 0 SIM-SEED08-FIT COMPLETED

# Let the outbox dispatcher deliver the ASO events (it runs every 2 s).
attempt=0
while :; do
  request GET /outbox/summary
  [ "$(number_of PENDING "$BODY")" = "0" ] && [ "$(number_of PROCESSING "$BODY")" = "0" ] && break
  attempt=$((attempt + 1))
  [ "$attempt" -ge 30 ] && fail "integration events still pending after 30 s: $BODY"
  sleep 1
done
log "outbox: $BODY"
echo "Seed completed: 3 companies, 8 employees, exams in every status, 3 ASOs."
