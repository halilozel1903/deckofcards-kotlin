#!/usr/bin/env bash
# Captures README screenshots of the sample app on a running emulator.
# The sample opens each scene from the `scene` extra and plays it against the live Deck of Cards API: a real shoe,
# real draws and the API's own card images. Each scene logs when its API calls are done and every card image on
# screen has loaded; a scene that shows an error or does not finish fails the run. Every capture is also checked for
# the expected text and for a blank image. There is no offline fallback.
#
#   bash scripts/screenshots.sh tablet   # pixel_tablet in landscape: the table with the history and discard pile
#   bash scripts/screenshots.sh phone    # pixel_7: a round in play, a finished round, the piles demo
set -euo pipefail
source "$(dirname "$0")/screenshot-lib.sh"

device="${1:-phone}"

# The text each scene must show; the capture fails without it. None of these appear on an error screen.
expected_text() {
  case "$1" in
    table) echo "Stand" ;;
    result) echo "New round" ;;
    piles) echo "south" ;;
    tablet) echo "Discard pile" ;;
  esac
}

install_sample
set_night_mode light
if [ "$device" = tablet ]; then
  ensure_landscape
  fresh_launch --es scene tablet
  wait_for_scene tablet 240
  capture "tablet-table" "$(expected_text tablet)"
else
  for scene in table result piles; do
    fresh_launch --es scene "$scene"
    wait_for_scene "$scene"
    capture "phone-$scene" "$(expected_text "$scene")"
  done
fi
