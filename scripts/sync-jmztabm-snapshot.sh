#!/usr/bin/env bash
#
# Copyright 2026 LIFS Tools Consortium.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# Brings the webapp's copies of jmzTab-m files up to date with the newest
# jmzTab-m SNAPSHOT of an engine line (default 2.1), as CI does in
# .github/workflows/jmztabm-snapshot-sync.yml:
#
#   - the list of error codes          server/src/main/resources/guidance/error-codes-<line>.json
#   - the mzTab-M OpenAPI description  server/src/main/resources/mztab-schemas/<line>.yml
#   - the default CV mapping           a new version mztab-m-<line>-default/<x.y+1.0>.xml
#                                      and its entry in validation-profiles/index.json
#   - the webapp's OpenAPI document    frontend/openapi/mztab-m-api.json (embeds the schema)
#
# It only rewrites files; review them with git diff, then run ./mvnw verify.
# Changes it cannot make (the shared CvMapping.xsd copy, teaching files that
# now get warnings, release notes) show up as test failures of ./mvnw verify.
#
# Usage: scripts/sync-jmztabm-snapshot.sh [line] [extra Maven arguments...]
#   e.g. scripts/sync-jmztabm-snapshot.sh 2.1 -Dmaven.repo.local=/tmp/m2
set -euo pipefail

cd "$(dirname "$0")/.."
line="${1:-2.1}"
shift || true
[[ "$line" =~ ^[0-9]+\.[0-9]+$ ]] || { echo "Not an engine line: '$line'" >&2; exit 2; }
[[ -d "engine-mztabm-$line" ]] || { echo "No engine module engine-mztabm-$line" >&2; exit 2; }

# -U fetches the newest SNAPSHOT; the copy tests rewrite instead of failing.
./mvnw -B -U "$@" -pl "engine-mztabm-$line" -am test \
  -Dtest='ErrorCodeListTest,WebappCopiesTest,CatalogCopyTest' -Dsurefire.failIfNoSpecifiedTests=false \
  -Derrorcodes.update=true -Dcopies.update=true -Dcatalog.update=true

# The webapp's OpenAPI document embeds the schema copies.
./mvnw -B "$@" -pl server -am test -Dfrontend.skip=true \
  -Dtest=OpenApiSpecExportTest -Dsurefire.failIfNoSpecifiedTests=false -Dopenapi.update=true
