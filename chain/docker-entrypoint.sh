#!/usr/bin/env bash
set -euo pipefail

contract_env_file="${CHAIN_CONTRACT_ENV_FILE:-/chain-state/contract.env}"
rm -f "${contract_env_file}"

npm run node &
node_pid="$!"

cleanup() {
  kill "${node_pid}" 2>/dev/null || true
}
trap cleanup EXIT

echo "Waiting for Hardhat RPC..."
until node -e "fetch('http://127.0.0.1:8545',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({jsonrpc:'2.0',method:'eth_chainId',params:[],id:1})}).then(r=>process.exit(r.ok?0:1)).catch(()=>process.exit(1))"; do
  if ! kill -0 "${node_pid}" 2>/dev/null; then
    echo "Hardhat node exited before RPC became ready" >&2
    exit 1
  fi
  sleep 1
done

CHAIN_RPC_URL="${CHAIN_RPC_URL:-http://127.0.0.1:8545}" \
CHAIN_CONTRACT_ENV_FILE="${contract_env_file}" \
npm run deploy

trap - EXIT
wait "${node_pid}"
