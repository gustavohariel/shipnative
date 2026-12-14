// bun run cli ios|android [--fixtures A,B] [--port N]
// Reads `ls` and `do Action [json]` lines from stdin. With --port it drives a running debug build
// on 127.0.0.1:N instead of a headless core.
import { Connection, formatActions, type Reply } from "./sdk";

const usage = "usage: bun run cli ios|android [--fixtures A,B] [--port N]";
const [platform, ...flags] = process.argv.slice(2);
const options: Record<string, string> = {};
for (let i = 0; i < flags.length; i += 2) {
  if (!["--fixtures", "--port"].includes(flags[i])) exit(usage);
  options[flags[i]] = flags[i + 1] ?? "";
}
if (platform !== "ios" && platform !== "android") exit(usage);

const port = options["--port"];
const connection = port ? await Connection.connect(`127.0.0.1:${port}`) : Connection.spawn(platform);
if (!port) {
  const fixtures = options["--fixtures"]?.split(",").filter(Boolean) ?? [];
  const reply = await connection.request({ cmd: "launch", fixtures });
  if (!reply.ok) exit(`error: ${reply.error}`);
}

process.stdout.write("> ");
for await (const input of console) {
  const line = input.trim();
  if (!process.stdin.isTTY) {
    if (!line) continue;
    console.log(line);
  }
  const [command, action, ...payload] = line.split(" ");
  if (command === "ls" && !action) {
    print(await connection.request({ cmd: "ls" }), true);
  } else if (command === "do" && action) {
    const json = payload.join(" ") || "{}";
    const parsed = parse(json);
    if (parsed === undefined) console.log(`error: ${json} is not JSON`);
    else print(await connection.request({ cmd: "do", action, payload: parsed }), false);
  } else if (line) {
    console.log("error: commands are ls and do Action [json]");
  }
  process.stdout.write("> ");
}
process.stdout.write("\n");
connection.close();

function print(reply: Reply, showNode: boolean) {
  if (!reply.ok) console.log(`error: ${reply.error}`);
  if (showNode && reply.ok) console.log(`${reply.name}\n  state   ${show(reply.state)}`);
  if (showNode || !reply.ok) console.log(`  actions ${formatActions(reply.actions ?? [])}`);
  if (reply.networkViolations) console.log(`  networkViolations ${reply.networkViolations} (see stderr)`);
}

/** JSON with a space after each colon and comma, as gist 1 prints it. */
function show(value: unknown): string {
  if (Array.isArray(value)) return `[${value.map(show).join(", ")}]`;
  if (value && typeof value === "object") {
    return `{${Object.entries(value).map(([key, item]) => `${JSON.stringify(key)}: ${show(item)}`).join(", ")}}`;
  }
  return JSON.stringify(value);
}

function parse(json: string): unknown {
  try {
    return JSON.parse(json);
  } catch {
    return undefined;
  }
}

function exit(message: string): never {
  console.error(message);
  process.exit(2);
}
