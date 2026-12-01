# Changelog

## Unreleased

- Initial Claude Code, Codex, and Pi marketplace structure.
- Goal-first BTrace observability skill suite with cloud/SRE workflows.
- Provider-neutral eval corpus and repository validation gate.
- `btrace-legacy-libs-migration` skill for moving retired `libs`/profile packaging into an extension.
- Moved `btrace-extensions-and-permissions` into `btrace-development`; extension authoring is build-time work, not incident diagnosis.
- `btrace-extension-authoring` skill for designing a new extension against a target library.
- `jafar-perf` `compare` skill covers the `jfr_compare` significance rules and thin-data results that follow jafar `v0.29.0`.
- `btrace-observability` MCP server runs BTrace `3.0.0-RC1` from Maven Central instead of the 3.0.0 snapshot.
- `btrace-observability` MCP server runs BTrace `3.0.0-RC2` from Maven Central, up from `3.0.0-RC1`.
- `jafar-perf` and `jfr-analyzer` run jfr-mcp `0.30.0`. The `jafar-perf` skills describe its thread attribution, `jfr_use`/`jfr_tsa` time windows, `decorateByTime` thread defaults, all-`RUNNABLE` JDK sample states, `jfr_use` assessments and `profile_compare`.
- `jafar-perf` `live` skill: watching a running JVM with `jfr_stream_open`/`jfr_stream_next`/`jfr_stream_close`, by pid or JMX.
- `jfr-analyzer` reads jfr-mcp `0.30.0` output as it is: USE assessment values, `contention.count`, a contention p99, spike windows computed from the stack profile's sample span and profiled with `stackprofile()`, the all-`RUNNABLE` TSA `stateNote`, and the pinned start command.
