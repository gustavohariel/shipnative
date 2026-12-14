// Core must build without UI or platform modules, so it may import only what is allowed here.
import { Glob } from "bun";
import path from "node:path";

const root = path.resolve(import.meta.dir, "..");
const checks = [
  {
    dir: "ios/Sources/InventoryCore",
    files: "**/*.swift",
    imports: /^\s*(?:@\w+\s+)*import\s+(?:(?:struct|class|enum|protocol|func|var|let|typealias)\s+)?(\w+)/gm,
    allowed: (name: string, file: string) =>
      name === "Foundation" ||
      name === "Observation" ||
      (name === "IntrospectionKit" && file.endsWith("+Introspection.swift")),
  },
  {
    dir: "android/core/src/main",
    files: "**/*.kt",
    imports: /^\s*import\s+([\w.]+)/gm,
    allowed: (name: string) =>
      ["kotlin.", "kotlinx.coroutines.", "java.io.IOException", "dev.shipnative.introspection.", "dev.shipnative.inventory.core."]
        .some((prefix) => name.startsWith(prefix)),
  },
];

const violations: string[] = [];
for (const check of checks) {
  const before = violations.length;
  let scanned = 0;
  for await (const file of new Glob(check.files).scan({ cwd: path.join(root, check.dir) })) {
    scanned++;
    const text = await Bun.file(path.join(root, check.dir, file)).text();
    for (const [, name] of text.matchAll(check.imports)) {
      if (!check.allowed(name, file)) violations.push(`${check.dir}/${file}: import ${name}`);
    }
  }
  if (scanned === 0) violations.push(`${check.dir}: no sources found`);
  if (violations.length === before) console.log(`${check.dir}: ${scanned} files, imports allowed`);
}
if (violations.length) {
  console.error(`Core imports what it must not:\n  ${violations.join("\n  ")}`);
  process.exit(1);
}
