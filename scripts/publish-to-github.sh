#!/usr/bin/env bash
set -euo pipefail

# EcoTrack – Publish to GitHub helper
# Purpose: Replace the remote GitHub repository codebase with the current local version.
# IMPORTANT: This script will force push the current branch to the remote repository.
# Use with caution. Review the remote and branch before executing.

# Usage examples:
#   ./scripts/publish-to-github.sh                # uses default remote + current branch
#   GITHUB_REMOTE_URL=git@github.com:jmcastellanojimenez/ecotrack.git ./scripts/publish-to-github.sh
#   ./scripts/publish-to-github.sh main          # push current HEAD to main
#   DRY_RUN=1 ./scripts/publish-to-github.sh     # show what would happen

REMOTE_NAME="origin"
DEFAULT_REMOTE_URL="git@github.com:jmcastellanojimenez/ecotrack.git"
BRANCH_TO_PUSH="${1:-}"
DRY_RUN="${DRY_RUN:-0}"

# Determine current branch if not provided
if [[ -z "${BRANCH_TO_PUSH}" ]]; then
  if git rev-parse --abbrev-ref HEAD >/dev/null 2>&1; then
    BRANCH_TO_PUSH="$(git rev-parse --abbrev-ref HEAD)"
  else
    echo "[ERROR] Unable to determine current branch. Provide a branch explicitly."
    exit 1
  fi
fi

# Ensure git repo
if ! git rev-parse --git-dir >/dev/null 2>&1; then
  echo "[ERROR] This directory is not a git repository."
  exit 1
fi

# Validate working tree cleanliness (optional)
if [[ -n "$(git status --porcelain)" ]]; then
  echo "[WARN] There are uncommitted changes. Commit or stash before publishing."
fi

# Ensure remote exists or set it
if git remote get-url "$REMOTE_NAME" >/dev/null 2>&1; then
  REMOTE_URL_CURRENT="$(git remote get-url "$REMOTE_NAME")"
else
  REMOTE_URL_CURRENT=""
fi

REMOTE_URL_DESIRED="${GITHUB_REMOTE_URL:-$REMOTE_URL_CURRENT}"
if [[ -z "$REMOTE_URL_DESIRED" ]]; then
  REMOTE_URL_DESIRED="$DEFAULT_REMOTE_URL"
fi

if [[ "$REMOTE_URL_CURRENT" != "$REMOTE_URL_DESIRED" ]]; then
  echo "[INFO] Setting $REMOTE_NAME to $REMOTE_URL_DESIRED"
  if [[ "$DRY_RUN" == "1" ]]; then
    echo "git remote remove $REMOTE_NAME || true"
    echo "git remote add $REMOTE_NAME $REMOTE_URL_DESIRED"
  else
    git remote remove $REMOTE_NAME >/dev/null 2>&1 || true
    git remote add $REMOTE_NAME "$REMOTE_URL_DESIRED"
  fi
else
  echo "[INFO] Remote $REMOTE_NAME already set to $REMOTE_URL_CURRENT"
fi

# Show summary
echo "[INFO] Ready to force push branch '$BRANCH_TO_PUSH' to '$REMOTE_NAME' ($REMOTE_URL_DESIRED)"

echo "[INFO] Commands to be executed:"
echo "  git fetch $REMOTE_NAME --prune"
echo "  git push $REMOTE_NAME $BRANCH_TO_PUSH:$BRANCH_TO_PUSH --force-with-lease"

if [[ "$DRY_RUN" == "1" ]]; then
  echo "[DRY_RUN] Skipping execution."
  exit 0
fi

# Execute
git fetch "$REMOTE_NAME" --prune

git push "$REMOTE_NAME" "$BRANCH_TO_PUSH:$BRANCH_TO_PUSH" --force-with-lease

echo "[SUCCESS] Pushed '$BRANCH_TO_PUSH' to '$REMOTE_NAME' ($REMOTE_URL_DESIRED) with force-with-lease."