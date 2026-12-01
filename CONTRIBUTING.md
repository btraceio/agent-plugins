# Contributing

Keep each marketplace plugin self-contained and keep reusable skills under its `skills/` directory.
Do not replace embedded operational guidance with links to another repository.

Before opening a pull request:

```sh
scripts/install-git-hooks.sh
export BTRACE_SOURCE_DIR=/path/to/btrace
scripts/validate-marketplace.sh
```

For behavioral changes, add or update an eval case and include a captured response review. Use
conventional commit messages and do not change plugin versions until a release is being published.

Plugins that start the Jafar MCP server, `jafar-mcp` (`jafar-perf`, `jfr-analyzer`), name its tools
in their skills and agents, and the server lives in another repository. After changing those names,
or when a new `jafar-mcp` release lands, check that every referenced tool still exists:

```sh
node scripts/check-tool-references.js                    # latest published server, via jbang --fresh
node scripts/check-tool-references.js --pinned           # the release the plugins pin
node scripts/check-tool-references.js --jar path/to.jar  # a locally built shadow jar
```

It starts the server, asks it for `tools/list`, and fails naming each missing tool with its file and
line. It is not part of `validate-marketplace.sh`, because it needs the published server.

The plugins pin the server to an exact release so that a new upstream version cannot change an
install out from under the skills. The server was renamed from `jfr-mcp` to `jafar-mcp` after 0.30.0:
releases up to 0.30.0 are `io.btrace:jfr-mcp:<version>`, later ones `io.btrace:jafar-mcp:<version>`,
and the pin changes artifactId when it first moves past 0.30.0. Only the artifact, the jar, the
installed command and the catalog alias were renamed; the `jfr_*` tool names the skills use were
not. To move the pin, update `io.btrace:jfr-mcp:<version>` (or `io.btrace:jafar-mcp:<version>`) in
`plugins/jafar-perf/.mcp.json`, `plugins/jfr-analyzer/.mcp.json`, `extensions/mcp-servers.ts`, both
plugin READMEs, and the start commands in `plugins/jfr-analyzer` (its `perf-engineer` agent, the
`jfr-analyzer` skill and its `triage` subskill), then run the `--pinned` check.
`validate-repository.js` lists these files, and fails if they disagree, if a pin names an artifactId
that has no such release (`jafar-mcp` at or below 0.30.0, `jfr-mcp` above it), or if a catalog alias
(`jafar-mcp@btraceio`, or its former name `jfr-mcp@btraceio`) comes back.

