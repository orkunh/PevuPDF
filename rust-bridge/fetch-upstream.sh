#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [[ -d pdfcraft ]]; then echo "Source already present"; exit 0; fi
git clone https://github.com/storytold/pdfcraft.git pdfcraft
printf '\nUpstream fetched. This v0.5 bridge does NOT yet link PdfCraft crates.\n'
