#!/bin/sh
# The core component library is edited in one place, the resource the type checker and the
# engines load. The website and the template GUI each keep a copy of it, which this script writes.
#
#   sh scripts/sync-component-library.sh           write the copies
#   sh scripts/sync-component-library.sh --check   fail if a copy differs from the library
set -e
cd "$(dirname "$0")/.."

library=core/java/src/main/resources/phylospec-core-component-library.json
copies="website/src/lib/assets/core-components.json tools/phylospec-template-gui/app/core-components.json"

status=0
for copy in $copies; do
    if [ "$1" = "--check" ]; then
        if ! cmp -s "$library" "$copy"; then
            echo "$copy differs from $library"
            status=1
        fi
    else
        cp "$library" "$copy"
    fi
done

if [ "$status" != 0 ]; then
    echo "Edit $library only, then run: sh scripts/sync-component-library.sh"
fi
exit $status
