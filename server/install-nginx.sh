#!/bin/sh
# Adds the PvP duel server's routes (/pvp/ and the privacy policy's /privacy, see nginx-pvp.conf and PVP.md)
# to the scores.preferansmaster.com site on the VPS. Run it with sudo, from where it was uploaded (again
# after nginx-pvp.conf changes: the snippet is copied every time, the site's config is edited only once):
#   ssh -t aac-vps "sudo sh ~/MagicDuelPvp/install-nginx.sh"
# The site's config is backed up first, and put back if nginx doesn't accept the change.
set -e
site=/etc/nginx/sites-available/scores.conf
here=$(dirname "$0")
cp "$here/nginx-pvp.conf" /etc/nginx/snippets/magicduel-pvp.conf
backup=""
if ! grep -q "snippets/magicduel-pvp.conf" "$site"; then
    backup="/root/scores.conf.bak-$(date +%Y%m%d-%H%M%S)"
    cp "$site" "$backup"
    # Just before the site's first "location / {".
    sed -i '0,/^    location \/ {/s//    include snippets\/magicduel-pvp.conf;\n\n    location \/ {/' "$site"
fi
if nginx -t; then
    systemctl reload nginx
    echo "PvP route is on: https://scores.preferansmaster.com/pvp/health"
    echo "Privacy policy: https://scores.preferansmaster.com/privacy"
else
    [ -n "$backup" ] && cp "$backup" "$site"
    echo "nginx refused the change; the site's config is back as it was." >&2
    exit 1
fi
