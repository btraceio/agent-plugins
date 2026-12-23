---
name: btrace-extensions-and-permissions
description: Use when a BTrace investigation needs extensions, metrics exporters, custom services, network/filesystem permissions, or a decision between a built-in probe and a packaged extension.
---

# Extensions and Permissions

Use built-in BTrace functionality for a one-off observation. Use an extension when a team needs a
reusable integration—such as metrics export, a domain-specific helper, or a supported application
library bridge.

- Build/install extension artifacts under `$BTRACE_HOME/extensions/` before the agent loads: it
  discovers extensions once, when it first loads into a JVM. Install with `btracex install`; the
  `btrace-observability` plugin's `btrace-extension-install` skill covers the source, verification,
  license and policy questions to put to the user first.
- Grant only the permission actually required by the extension; do not default to `grantAll=true`.
- Inspect failed extensions with `btrace -le <PID>` when a probe attaches but an extension-backed
  feature is unavailable.
- For long-lived distributed deployments, consider a fat agent with the required extensions bundled
  at build time. Treat that as a reviewed deployment artifact, not an incident-time shortcut.
- Provided-style Spark/Hadoop extensions use object hand-off and context-classloader patterns to
  link to application libraries without mutating the JVM class path. Prefer that design; the
  `btrace.system.appendJar` escape hatch is trusted-only and should be avoided for normal use.
- An extension that needs network, reflection, filesystem, threads, or system properties should
  declare that need explicitly and be reviewed as a deployed component.
- A probe never runs application code by default: `str` prints an application object as
  `class@identityHash`, and `btrace-utils` refuses application objects as map keys and lookups in
  the application's own maps. When the investigation needs an object's own `toString`, `hashCode`,
  `equals` or `compareTo`, or a lookup in an application map, use `AppAccessService` from
  `btrace-appaccess`, which needs the privileged `APPLICATION_ACCESS` permission. Ask before
  allowing it, and say what it means: application code then runs inside the probe, with its side
  effects, its locks, calls back into instrumented methods, and its exceptions. Prefer keying by
  `identityStr(o)`, or reading the fields that matter with `btrace-reflection`, when that answers
  the question. `btrace-reflection` is privileged too (`REFLECTION`: it reads private state), so
  allowing it is also the user's decision, asked the same way. The bytecode check cannot detect `APPLICATION_ACCESS`, so it rests on the extension's
  own declaration: allow only `btrace-appaccess` for it, not an unreviewed extension that claims
  it.
