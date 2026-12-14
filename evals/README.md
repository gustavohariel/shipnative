# Evals

Can a cheap model start a working app from the README's "Start an app" section? A fresh agent gets
one prompt and this repository; `grade.sh` then checks what it created and runs the app's full `bun run check` itself.

```bash
evals/run.sh haiku both        # iOS and Android
evals/run.sh haiku ios-only    # "I don't want Android"
```

Runs land in `evals/runs/` (ignored by git; each holds a full build, so delete them after).

| Date | Model | Scenario | Result | Time | Cost |
|---|---|---|---|---|---|
| 2026-12-14 | Haiku | both | pass, 15/15 | 182 s | $0.03 |
| 2026-12-14 | Haiku | ios-only | pass, 14/14 | 257 s | $0.04 |

Add a row when the steps or the example change. A failed check usually means the steps are unclear,
so fix the steps and run again.

About half of each run is the agent running `bun run check`.
