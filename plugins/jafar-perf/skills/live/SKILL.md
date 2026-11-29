---
name: live
description: Watch a running JVM's JFR events as they happen with jfr_stream_open, jfr_stream_next and jfr_stream_close — by pid on the MCP server's machine or over JMX — and measure what it is doing now. Use when the user gives a pid or a host:port instead of a file, wants to watch a JVM while reproducing a problem, or asks what a live service is doing right now. For a .jfr file, use triage instead.
allowed-tools: mcp__plugin_jafar-perf_jafar__jfr_stream_open mcp__plugin_jafar-perf_jafar__jfr_stream_next mcp__plugin_jafar-perf_jafar__jfr_stream_close mcp__plugin_jafar-perf_jafar__jfr_help
---

# Live streams

A stream shows what a running JVM does from the moment it opens. It cannot show what happened
before, and its numbers cannot be re-run later. Decide first whether a live stream answers the
question at all.

## 0. Is a live stream the right tool?

- **The problem already happened.** A stream starts at about the moment it opens; earlier events
  are not delivered. Ask the user for a recording instead — `jcmd <pid> JFR.dump
  filename=<path>.jfr` on a JVM that is recording — and analyse that file with `triage`.
- **The problem happens now, or can be reproduced while watching.** Stream it.
- **The answer must be reproducible.** Stream to find where to look, then confirm from a
  recording (step 5).

## 1. Open the stream

Two ways to reach the JVM. Pass one of them, never both:

```
jfr_stream_open pid=<pid> filter="<filter>"
jfr_stream_open jmx=<host:port> filter="<filter>"
```

**`pid`** is a JVM on the machine the MCP server runs on, which is not necessarily the user's.
The target must record to disk (`-XX:StartFlightRecording=disk=true`), and the server must run
as the same OS user. If discovery does not find the target's JFR repository (one set with
`-XX:FlightRecorderOptions=repository=…`), pass its directory as `repository`. The stream
reads the target's repository and does not change the target. It carries only the events the
target's own recording enables, at that recording's settings.

**`jmx`** is the `host:port` of the target's JMX agent (`-Dcom.sun.management.jmxremote.port`).
The target needs no disk recording. The server starts a recording of its own on the target, with
no settings, and closes it when the stream closes; say so to the user before opening. That
recording carries the application's own event classes, which JFR enables unless they say
otherwise, but none of the JDK's events: those stream only when a recording of the target's own
(`-XX:StartFlightRecording`) enables them. When the agent needs credentials, pass `user`. The password is read from
the MCP server's `JFRSHELL_JMX_PASSWORD` environment variable: never ask the user to paste a
password into the conversation.

The result carries `streamId`, `target` and `aggregates`. Check that `aggregates` is what you
intended (step 2) before reading.

## 2. Aggregate, or take events one by one

A filter is a JfrPath `events/…` expression (see the `jfrpath` skill). Its pipeline decides the
kind of stream:

**Aggregating** — the filter has a row-set operator (`count()`, `groupBy(…)`, `top(…)`,
`stats(…)`, `sum(…)`, `quantiles(…)`, `stackprofile()`, …). Each read returns the aggregate over
every matching event since the open. Use this for every "how much", "how often" or "which"
question:

```
jfr_stream_open pid=<pid> filter="events/jdk.JavaMonitorEnter | select(monitorClass, duration) | groupBy(monitorClass, agg=sum, value=duration)"
jfr_stream_open pid=<pid> filter="events/jdk.ExecutionSample | select(sampledThread/javaName) | groupBy(javaName)"
jfr_stream_open pid=<pid> filter="events/jdk.GCPhasePause/duration | stats()"
```

- **Keep only the fields the aggregation needs.** The server keeps every matching row in
  memory, and a whole event with a stack trace takes tens of KB. Put a `select(…)` or a
  projection (`events/T/field`) before the row-set operator. A stream that keeps 100000 rows,
  or finds the server's heap 80% full, ends with the aggregate over what it kept.
- `stats()`, `sum()`, `quantiles()` and `sketch()` as the first row-set operator need a
  projection, a value path or a `select()` before them.
- `decorateByTime()`, `decorateByKey()`, `crossref()` and `flamegraph()` cannot run live; the
  open is refused. For hot code, use `stackprofile()` and keep the run short: it has to keep
  each sample's stack.

**Per-event** — no row-set operator. Each read returns the events that arrived since the
previous read. Use it only when you need individual events, such as each slow socket read and
its address:

```
jfr_stream_open pid=<pid> filter="events/jdk.SocketRead[duration>100ms] | select(address, duration)"
```

Between reads the server keeps only the newest 1024 events and counts the rest as `dropped`. A
per-event stream is therefore a sample of what happened, not a count of it. To count, aggregate.

## 3. Read

```
jfr_stream_next streamId=<id> waitMs=5000
```

- **Aggregating:** the read takes events in for `waitMs` (up to 30000; `0` returns what is
  queued), then returns `result`, at most `limit` rows. `resultCount` is the size of the whole
  result and `truncated` says it was cut. `eventsAggregated` is how many events it covers.
- **Per-event:** the read returns as soon as it has events and nothing more is queued, at
  `maxEvents` (up to 1000), or after `waitMs`. It returns `events` and `eventCount`.

Every read also returns three counts. Check them each time:

- `dropped` — events lost by the live session. A dropped event is in no result, aggregating or
  not. Report it next to every number, and do not call a result complete while it is above 0.
- `filtered` — the target's other events, which did not match the filter. A large `filtered`
  is normal: a JDK recording carries many event types.
- `ended` with `endReason` — the stream stopped: the target exited (`target stream closed`), the
  JMX connection was lost, or an aggregating stream hit the row or heap limit. The last result
  covers events up to that point.

An aggregate covers everything since the open, not since the last read. For a rate, note the
wall-clock time of the open and of each read, and divide the change in a count between two
reads by the time between them.

## 4. Close

```
jfr_stream_close streamId=<id>
```

Always close: the close returns the final aggregate, and the target's JMX recording ends with
the stream. A client may hold 8 streams and the server 32, and an ended stream counts until it
is closed.

## 5. Report

A live number cannot be re-run, which the `report` standard requires. Make it as checkable as
it can be:

- Give the target (`pid` or `jmx`), the exact filter, the wall-clock times of the open and the
  read, `eventsAggregated` and `dropped`.
- For any finding a recommendation rests on, ask the user for a recording of the same period
  (`jcmd <pid> JFR.dump filename=<path>.jfr`) and confirm it there with the file tools.
  Name the finding as unconfirmed until then.

## What not to conclude

- **An event type that never appears was not recorded, which does not mean it did not
  happen.** By `pid`, only what the target's recording enables streams. Over JMX, no JDK event
  streams unless a recording of the target's own enables it.
- **An empty result after a short read may only mean the event is rare.** Read longer before
  concluding anything.
- **A per-event stream's events are not a count.** With `dropped` above 0 they are not even a
  fair sample of the period: they are the newest ones.
- **Execution samples show running threads only.** As in a recording, threads that wait produce
  no `jdk.ExecutionSample`; for waiting, stream `jdk.JavaMonitorEnter`, `jdk.JavaMonitorWait`
  or `jdk.ThreadPark` (see the `latency` skill).
