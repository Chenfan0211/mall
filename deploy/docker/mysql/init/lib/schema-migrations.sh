#!/usr/bin/env bash
set -euo pipefail

SQL_FILE="${SQL_FILE:-/app-sql/mall.sql}"
MIGRATION_MANIFEST="${MIGRATION_MANIFEST:-/app-sql/migration-manifest.tsv}"

fail() {
  echo "SCHEMA_MIGRATION_FAILED: $*" >&2
  exit 1
}

require_sources() {
  [ -f "${SQL_FILE}" ] || fail "SQL source is missing: ${SQL_FILE}"
  [ -f "${MIGRATION_MANIFEST}" ] || fail "migration manifest is missing: ${MIGRATION_MANIFEST}"
}

checksum_stream() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum | awk '{print $1}'
  elif command -v shasum >/dev/null 2>&1; then
    shasum -a 256 | awk '{print $1}'
  else
    fail "sha256sum or shasum is required"
  fi
}

segment_body() {
  local version="$1"
  awk -v version="${version}" '
    {
      line=$0
      sub(/\r$/, "", line)
    }
    line == "-- MALL-MIGRATION-BEGIN: " version {
      begin_count++
      active=1
      next
    }
    line == "-- MALL-MIGRATION-END: " version {
      end_count++
      active=0
      next
    }
    active { print line }
    END {
      if (begin_count != 1 || end_count != 1 || active) exit 42
    }
  ' "${SQL_FILE}"
}

manifest_rows() {
  awk -F '\t' '
    {
      sub(/\r$/, "", $0)
    }
    /^[[:space:]]*#/ || /^[[:space:]]*$/ { next }
    NF != 2 { exit 43 }
    { print $1 "\t" $2 }
  ' "${MIGRATION_MANIFEST}"
}

verify_manifest() {
  require_sources

  local rows
  if ! rows="$(manifest_rows)"; then
    fail "migration manifest must contain tab-separated version and SHA-256 columns"
  fi
  [ -n "${rows}" ] || fail "migration manifest is empty"

  local manifest_order sql_order seen version expected actual
  manifest_order="$(printf '%s\n' "${rows}" | cut -f1)"
  sql_order="$(awk '
    {
      line=$0
      sub(/\r$/, "", line)
    }
    line ~ /^-- MALL-MIGRATION-BEGIN: / {
      sub(/^-- MALL-MIGRATION-BEGIN: /, "", line)
      print line
    }
  ' "${SQL_FILE}")"
  [ "${sql_order}" = "${manifest_order}" ] || \
    fail "manifest order does not match migration blocks in mall.sql"

  seen='|'
  while IFS=$'\t' read -r version expected; do
    [[ "${version}" =~ ^[A-Za-z0-9._-]+$ ]] || fail "invalid migration version: ${version}"
    [[ "${expected}" =~ ^[0-9a-fA-F]{64}$ ]] || fail "invalid checksum for migration ${version}"
    [[ "${seen}" != *"|${version}|"* ]] || fail "duplicate migration version: ${version}"
    seen="${seen}${version}|"
    if ! actual="$(segment_body "${version}" | checksum_stream)"; then
      fail "migration block is missing or malformed: ${version}"
    fi
    [ "${actual,,}" = "${expected,,}" ] || \
      fail "checksum mismatch for ${version}: expected ${expected}, got ${actual}"
  done <<< "${rows}"
}

command="${1:-verify}"
case "${command}" in
  verify)
    verify_manifest
    ;;
  extract)
    [ "$#" -eq 2 ] || fail "usage: schema-migrations.sh extract VERSION"
    verify_manifest
    segment_body "$2"
    ;;
  list)
    verify_manifest
    manifest_rows
    ;;
  latest)
    verify_manifest
    manifest_rows | tail -1
    ;;
  *)
    fail "unsupported command: ${command}"
    ;;
esac
