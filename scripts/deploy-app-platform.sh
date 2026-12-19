#!/bin/bash
# Starts a DigitalOcean App Platform deployment (which pulls the freshly pushed
# Docker Hub image) and waits until it is live. Run by CircleCI after the image push.
#
# Needs, as CircleCI project environment variables:
#   DIGITALOCEAN_ACCESS_TOKEN  API token with App read/create/update scopes
#   DO_APP_ID                  the app's ID (from its dashboard URL: /apps/<id>)
# Optional: DO_API_URL (default https://api.digitalocean.com), DEPLOY_TIMEOUT_SECONDS (default 900),
#           POLL_SECONDS (default 10)

set -euo pipefail

: "${DIGITALOCEAN_ACCESS_TOKEN:?Set DIGITALOCEAN_ACCESS_TOKEN in the CircleCI project settings}"
: "${DO_APP_ID:?Set DO_APP_ID in the CircleCI project settings}"
API="${DO_API_URL:-https://api.digitalocean.com}/v2/apps/${DO_APP_ID}"
TIMEOUT="${DEPLOY_TIMEOUT_SECONDS:-900}"
POLL="${POLL_SECONDS:-10}"

# Prints the response body; on an HTTP error also echoes DigitalOcean's message to stderr and fails.
api() {
  local body
  if ! body=$(curl --silent --show-error --fail-with-body \
    -H "Authorization: Bearer ${DIGITALOCEAN_ACCESS_TOKEN}" \
    -H "Content-Type: application/json" "$@"); then
    echo "DigitalOcean API call failed: ${body}" >&2
    return 1
  fi
  echo "${body}"
}

response=$(api -X POST -d '{"force_build": true}' "${API}/deployments")
deployment_id=$(jq -r '.deployment.id' <<<"${response}")
echo "Started deployment ${deployment_id}"

deadline=$((SECONDS + TIMEOUT))
while true; do
  response=$(api "${API}/deployments/${deployment_id}")
  phase=$(jq -r '.deployment.phase' <<<"${response}")
  echo "Phase: ${phase}"
  case "${phase}" in
    ACTIVE)
      echo "Deployment ${deployment_id} is live"
      exit 0
      ;;
    ERROR | CANCELED | SUPERSEDED)
      echo "Deployment ${deployment_id} ended in ${phase}; see the app's Activity tab in DigitalOcean" >&2
      exit 1
      ;;
  esac
  if ((SECONDS >= deadline)); then
    echo "Gave up waiting after ${TIMEOUT}s (last phase ${phase})" >&2
    exit 1
  fi
  sleep "${POLL}"
done
