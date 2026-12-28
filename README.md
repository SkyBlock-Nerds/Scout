# Scout

Scout polls configured URLs for changes and sends selected updates to Discord webhooks. It supports JSON endpoints, XML feeds, Hypixel forum threads, and status page data, and exposes Prometheus metrics.

## Watchers and handlers

Class names below are relative to `net.hypixel.nerdbot.scout`. Use fully qualified names in the config.

| Class | Purpose |
| --- | --- |
| `watcher.JsonURLWatcher` | Compares JSON values and passes changes to a data handler. |
| `watcher.XmlURLWatcher` | Watches XML content and passes changes to a data handler; its changed-values list is empty. |
| `watcher.HypixelThreadURLWatcher` | Reads a forum feed, establishes a GUID baseline, and processes newer threads. With no `handlerClass`, it uses the SkyBlock update handler. |
| `handler.firesale.FireSaleDataHandler` | Finds new fire sale items by item ID and sends an embed. Use with a JSON watcher. |
| `handler.status.StatusPageDataHandler` | Sends embeds for new or updated incidents and scheduled maintenance. Use with a JSON watcher. |
| `handler.update.SkyBlockUpdateDataHandler` | Sends links to new threads in SkyBlock Patch Notes or with SkyBlock in the title. It is wired to the thread watcher by `Main`, not configured as a `handlerClass`. |

## Configuration

Copy [config.example.json](config.example.json) and replace its generated example values. The example values are placeholders, not the defaults below. The default config path is `config.json`; use `--config` to select another file.

| Key | Type | Default | Meaning |
| --- | --- | --- | --- |
| `watchers` | array of objects | `null` | Watchers to start. |
| `statusPageConfig` | object | default settings below | Settings shared by the status page handler. |

Each object in `watchers` accepts:

| Key | Type | Default | Meaning |
| --- | --- | --- | --- |
| `enabled` | boolean | `true` | Start this watcher. |
| `className` | string | `null` | Fully qualified watcher class. |
| `url` | string | `null` | URL to poll. |
| `headers` | object of string values | `null` | HTTP request headers. |
| `interval` | integer | `1` | Polling interval. |
| `timeUnit` | string | `MINUTES` | Java `TimeUnit` for the interval, such as `SECONDS` or `MINUTES`. |
| `handlerClass` | string | `null` | Fully qualified data handler class; omit for the built-in thread handler. |
| `webhookUrl` | string | `null` | Discord webhook destination. |
| `alertRoleId` | string | `null` | Optional Discord role ID to mention. |

The fire sale and status handlers look up the first active watcher configuration with their handler class for the webhook and role. The thread watcher uses its own configuration. A watcher normally fetches initial content as a baseline; the thread watcher seeds its baseline from the highest feed GUID.

Fields in `statusPageConfig`:

| Key | Type | Default | Meaning |
| --- | --- | --- | --- |
| `operationalColor` | string | `00C851` | Hex color for resolved incidents and completed maintenance. |
| `degradedColor` | string | `FFBB33` | Hex color for minor incidents. |
| `partialOutageColor` | string | `FF4444` | Hex color for other incident impacts. |
| `majorOutageColor` | string | `8B0000` | Hex color for critical incidents. |
| `maintenanceColor` | string | `3498DB` | Hex color for maintenance that is not yet completed, including scheduled maintenance. |
| `maxDescriptionLength` | integer | `200` | Maximum length used for update text in embeds. |
| `includeResolvedIncidents` | boolean | `true` | Include resolved incidents in detected changes. |
| `includeCompletedMaintenances` | boolean | `true` | Include completed maintenance in detected changes. |
| `enableStatusAlerts` | boolean | `true` | Mention the configured role for incident changes. |
| `statusAlertRoleName` | string | `Status Alerts` | Stored setting; the handler uses `alertRoleId` instead. |
| `enableMaintenanceAlerts` | boolean | `false` | Mention the configured role for maintenance changes. |

The JVM system property `metrics.port` sets the metrics server port (default `9192`). `SENTRY_DSN` is an optional environment variable for Sentry error reporting. The Docker entrypoint accepts JVM options through `JAVA_OPTS`; its `BRANCH_NAME` build argument defaults to `unknown` and is passed as a JVM property.

## Running

Install Java 25 or later and Maven, then prepare a config file with real endpoints and webhook URLs.

```bash
mvn -q -DskipTests package
java -jar target/Scout.jar --config config.json
```

To run in Docker, replace the host path with the absolute path to your config:

```bash
docker build -t scout .
docker run --rm -p 9192:9192 -v /path/to/config.json:/app/config.json:ro scout
```

## Metrics

The metrics server defaults to port `9192`.

| Metric | Meaning |
| --- | --- |
| `scout_url_fetches_total` | HTTP fetch attempts by URL and status. |
| `scout_url_fetch_duration_seconds` | Histogram of fetch duration by URL. |
| `scout_webhooks_sent_total` | Webhook send outcomes by status. |
| `scout_data_changes_total` | Handler change detections by handler. |
| `scout_watchers_active` | Active scheduled watchers. |

The endpoint also serves the standard `jvm_*` and `process_*` metrics.

## Adding a watcher or handler

Extend `URLWatcher` and implement `computeChangedValues` for a new watcher, providing a constructor accepting `(String, Map)` or `(String)`. For a data handler, implement `URLWatcher.DataHandler` and provide a no-argument constructor. Put classes under the `net.hypixel.nerdbot.` prefix, then register their fully qualified names in a watcher entry in the JSON config. `Main` loads them reflectively; there is no separate registry. Special thread handling is wired in `Main`.

## Tests and formatting

```bash
mvn test
mvn -B -ntp org.ec4j.maven:editorconfig-maven-plugin:format
```

Formatting is checked during Maven `verify` and in CI.

## Deployment

Maintainers run the Publish workflow from `master` with `action` set to `deploy` or `rollback`. A deploy builds an image tagged with the commit; the server deploys that exact image and automatically restarts the old one if the new one is not healthy. Container settings and secrets live on the server. Rollback works once two deploys have gone through. Changes to `.github/` and the `Dockerfile` require an admin's review.
