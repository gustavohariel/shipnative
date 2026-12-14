// The behavior test SDK. It speaks the CLI's NDJSON protocol and has no dependencies.
//   PLATFORM=ios|android   which headless CLI to run (default ios)
//   TARGET=host:port       talk to a running debug build instead; fixtures and relaunch are unavailable
import { existsSync } from "node:fs";
import path from "node:path";

const root = path.resolve(import.meta.dir, "..");
const fixturesDir = path.join(root, "fixtures");
const commands: Record<string, string> = {
  ios: path.join(root, "ios/.build/debug/InventoryCLI"),
  android: path.join(root, "android/cli/build/install/InventoryCLI/bin/InventoryCLI"),
};

export type ActionInfo = { title: string; input?: Record<string, string> };
export type Node = { name: string; state: any; actions: ActionInfo[] };
export type Reply = Node & { ok: boolean; error?: string; networkViolations?: number };
export type Expectation = (node: Node) => void;

/** `Increment, SetQuantity {quantity}, goBack` */
export function formatActions(actions: ActionInfo[]): string {
  return actions
    .map(({ title, input }) => (input ? `${title} {${Object.keys(input).join(", ")}}` : title))
    .join(", ");
}

/** One JSON line out, one JSON line back, to a CLI process or a debug build's socket. */
export class Connection {
  private constructor(
    private readonly write: (line: string) => void,
    private readonly lines: AsyncIterator<string>,
    readonly close: () => void,
    private readonly label: string,
  ) {}

  static spawn(platform: string): Connection {
    const command = commands[platform];
    if (!command) throw new Error(`PLATFORM must be ios or android, got ${platform}`);
    if (!existsSync(command)) throw new Error(`${command} is missing; run bun run build:cli`);
    const proc = Bun.spawn([command], {
      stdin: "pipe",
      stdout: "pipe",
      stderr: "inherit",
      env: { ...process.env, FIXTURES_DIR: fixturesDir },
    });
    proc.unref();
    process.on("exit", () => proc.kill());
    const write = (line: string) => {
      proc.stdin.write(line);
      proc.stdin.flush();
    };
    return new Connection(write, readLines(proc.stdout), () => proc.kill(), `the ${platform} CLI`);
  }

  static async connect(address: string): Promise<Connection> {
    const [hostname, port] = address.split(":");
    const { readable, writable } = new TransformStream<Uint8Array>();
    const writer = writable.getWriter();
    const socket = await Bun.connect({
      hostname,
      port: Number(port),
      socket: { data: (_, data) => void writer.write(data), close: () => void writer.close() },
    });
    return new Connection((line) => socket.write(line), readLines(readable), () => socket.end(), address);
  }

  async request(body: object): Promise<Reply> {
    this.write(JSON.stringify(body) + "\n");
    const { value, done } = await this.lines.next();
    if (done) throw new Error(`${this.label} closed the connection`);
    return JSON.parse(value);
  }
}

async function* readLines(stream: ReadableStream<Uint8Array>) {
  const decoder = new TextDecoder();
  let buffer = "";
  for await (const chunk of stream) {
    buffer += decoder.decode(chunk, { stream: true });
    for (let i = buffer.indexOf("\n"); i >= 0; i = buffer.indexOf("\n")) {
      yield buffer.slice(0, i);
      buffer = buffer.slice(i + 1);
    }
  }
}

export function fixture(name: string): string {
  if (!existsSync(path.join(fixturesDir, `${name}.json`))) {
    throw new Error(`No fixture named ${name} in ${fixturesDir}`);
  }
  return name;
}

const platform = process.env.PLATFORM ?? "ios";
const target = process.env.TARGET;
// A JVM is slow to start, so every session in this process shares one CLI and relaunches its core.
let cli: Connection | undefined;

/** Boots a headless core with the fixtures' canned responses. Use with `await using`. */
export function createBehaviorSession({ fixtures = [] }: { fixtures?: string[] } = {}) {
  return new BehaviorSession(fixtures);
}

export class BehaviorSession {
  private readonly ready: Promise<Connection>;

  constructor(fixtures: string[]) {
    this.ready = target
      ? Connection.connect(target)
      : this.send((cli ??= Connection.spawn(platform)), "launch", { cmd: "launch", fixtures }).then(() => cli!);
  }

  /** Waits until the focused node is `name` and the expectation, if any, passes. */
  async precondition(name: string, expectation: Expectation = () => {}) {
    await this.poll(`precondition ${name}`, { cmd: "ls" }, (node) => {
      if (node.name !== name) throw new Error(`expected the focused node to be ${name}`);
      expectation(node);
    });
  }

  /** Runs an action as a user would, then waits until the expectation passes on the fresh state. */
  async do({ action, payload, expectation = () => {} }: { action: string; payload?: object; expectation?: Expectation }) {
    const step = payload ? `do ${action} ${JSON.stringify(payload)}` : `do ${action}`;
    await this.poll(step, { cmd: "do", action, payload }, expectation);
  }

  /** Rebuilds the core and keeps storage, as when the user quits and reopens the app. */
  async relaunch() {
    if (target) throw new Error("relaunch needs the headless CLI; unset TARGET");
    await this.send(await this.ready, "relaunch", { cmd: "relaunch" });
  }

  async [Symbol.asyncDispose]() {
    if (target) (await this.ready).close();
  }

  private async poll(step: string, request: object, expectation: Expectation) {
    const connection = await this.ready;
    const deadline = performance.now() + 2000;
    let node = await this.send(connection, step, request);
    for (;;) {
      try {
        return expectation(node);
      } catch (error) {
        if (performance.now() > deadline) {
          throw new Error(
            `${step}: expectation still failing after 2s\n` +
              `  last seen ${node.name} ${JSON.stringify(node.state)}\n` +
              `  ${(error as Error).message}`,
          );
        }
      }
      node = await this.send(connection, step, { cmd: "ls" });
    }
  }

  private async send(connection: Connection, step: string, request: object): Promise<Node> {
    const reply = await connection.request(request);
    if (reply.networkViolations) {
      throw new Error(
        `${step}: the app tried to reach the network ${reply.networkViolations} time(s); ` +
          `every request needs a matching fixture (the CLI's stderr names what differed)`,
      );
    }
    if (!reply.ok) throw new Error(`${step}: ${reply.error}. Available: ${formatActions(reply.actions ?? [])}`);
    return reply;
  }
}
