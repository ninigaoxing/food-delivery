#!/usr/bin/env bash
# FoodDelivery CI（Linux/macOS）：后端测试 + 前端单测/类型检查/构建
set -euo pipefail
export CI=true

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

cd "$ROOT/backend"
./mvnw -B test

cd "$ROOT/frontend/user"
pnpm install --frozen-lockfile --ignore-scripts
pnpm test
pnpm typecheck
pnpm build

echo "CI passed: backend tests + frontend test/typecheck/build"
