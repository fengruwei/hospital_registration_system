#!/bin/sh
set -eu

default_config=/etc/alertmanager/alertmanager.yml
webhook_template=/etc/alertmanager/alertmanager-webhook.yml.template
rendered_config=/tmp/alertmanager.yml

if [ -n "${ALERT_WEBHOOK_URL:-}" ]; then
  escaped_url=$(printf '%s' "$ALERT_WEBHOOK_URL" | sed 's/[&|]/\\&/g')
  sed "s|__ALERT_WEBHOOK_URL__|$escaped_url|g" "$webhook_template" > "$rendered_config"
else
  cp "$default_config" "$rendered_config"
fi

exec /bin/alertmanager --config.file="$rendered_config" "$@"
