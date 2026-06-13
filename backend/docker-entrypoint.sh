#!/usr/bin/env bash
set -euo pipefail

if [ "${CHAIN_MODE:-mock}" = "web3j" ]; then
  contract_env_file="${CHAIN_CONTRACT_ENV_FILE:-/chain-state/contract.env}"
  echo "Waiting for contract address file: ${contract_env_file}"
  until [ -s "${contract_env_file}" ]; do
    sleep 1
  done

  set -a
  # shellcheck disable=SC1090
  . "${contract_env_file}"
  set +a

  if [ -z "${CHAIN_CONTRACT_ADDRESS:-}" ]; then
    echo "CHAIN_CONTRACT_ADDRESS is empty in ${contract_env_file}" >&2
    exit 1
  fi
  echo "Using deployed contract: ${CHAIN_CONTRACT_ADDRESS}"
fi

exec java ${JAVA_OPTS:-} -jar /app/app.jar
