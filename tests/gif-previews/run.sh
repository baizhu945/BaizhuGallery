#!/usr/bin/env bash
set -euo pipefail
here=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
repo=$(cd -- "$here/../.." && pwd)
work=$(mktemp -d "${TMPDIR:-/tmp}/gif-previews.XXXXXXXX")
cleanup() {
    python3 - "$work" <<'PY'
import shutil
import sys
shutil.rmtree(sys.argv[1])
PY
}
trap cleanup EXIT
helper="$repo/app/src/main/kotlin/org/fossifymigration/baizhu/gallery/helpers"
timeout 60s kotlinc "$helper/GifPreviewPayload.kt" "$here/GifPreviewPayloadTest.kt" -include-runtime -d "$work/tests.jar"
timeout --kill-after=1s 5s java -jar "$work/tests.jar"
