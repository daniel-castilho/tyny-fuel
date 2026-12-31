#!/usr/bin/env bash
# Architecture boundary gate — domain/ must stay pure Kotlin (AGENTS.md rule 1).
#
# Usage:
#   bash scripts/check-boundaries.sh              # check the real domain package
#   bash scripts/check-boundaries.sh --self-test  # prove the gate catches violations
#
# Exit codes: 0 = PASS (0 violations) | 1 = FAIL (violations found) | 2 = usage/config error
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DOMAIN_DIR="$ROOT/app/src/main/java/com/danielcastilho/tinyfuel/domain"
PATTERN='import (android\.|androidx\.compose|androidx\.room|androidx\.camera|com\.google\.android\.gms)'

check_dir() {
    local dir="$1"
    if [ ! -d "$dir" ]; then
        echo "FAIL: directory not found: $dir"
        return 2
    fi
    local matches
    matches="$(grep -rEn "$PATTERN" "$dir" --include='*.kt' --include='*.java' 2>/dev/null || true)"
    if [ -n "$matches" ]; then
        local count
        count="$(printf '%s\n' "$matches" | grep -c .)"
        echo "FAIL: forbidden imports in domain/ ($count violation(s)):"
        echo "$matches"
        echo "domain/ must stay pure Kotlin — no android.*, Compose, Room, CameraX or Play Services."
        return 1
    fi
    echo "PASS: 0 violations in $dir"
    return 0
}

self_test() {
    local tmp rc_bad rc_good
    tmp="$(mktemp -d)"
    trap 'rm -rf "$tmp"' RETURN
    mkdir -p "$tmp/bad" "$tmp/good"
    printf 'package fixture\n\nimport android.os.Bundle\n\nclass Bad\n' > "$tmp/bad/Bad.kt"
    printf 'package fixture\n\nclass Good(val km: Int)\n' > "$tmp/good/Good.kt"

    echo "--- self-test: planted violation (must FAIL) ---"
    check_dir "$tmp/bad"; rc_bad=$?
    echo "--- self-test: pure Kotlin (must PASS) ---"
    check_dir "$tmp/good"; rc_good=$?

    if [ "$rc_bad" -eq 1 ] && [ "$rc_good" -eq 0 ]; then
        echo "SELF-TEST PASS: gate catches violations and accepts clean code"
        return 0
    fi
    echo "SELF-TEST FAIL: rc_bad=$rc_bad (expected 1), rc_good=$rc_good (expected 0)"
    return 1
}

case "${1:-}" in
    --self-test)
        self_test
        ;;
    -h|--help)
        echo "Usage: bash scripts/check-boundaries.sh [--self-test]"
        ;;
    "")
        check_dir "$DOMAIN_DIR"
        ;;
    *)
        echo "Unknown argument: $1" >&2
        echo "Usage: bash scripts/check-boundaries.sh [--self-test]" >&2
        exit 2
        ;;
esac
