import Foundation

/// Answers `ls` and `do` against a tree of nodes. The focused node is the deepest one reached by
/// following `child` from the root; its ancestors lend it their actions.
@MainActor
public final class IntrospectionSession {
    private let root: any IntrospectionNode

    public init(root: any IntrospectionNode) {
        self.root = root
    }

    /// `{"cmd":"ls"}` or `{"cmd":"do","action":"SetQuantity","payload":{"quantity":40}}`.
    /// The reply describes the focused node as it is once the action has run.
    public func handle(_ request: JSONValue) -> [String: JSONValue] {
        do {
            switch request["cmd"] {
            case .string("ls"):
                break
            case .string("do"):
                guard case .string(let title)? = request["action"] else { throw Refusal("do needs an action") }
                try perform(title, payload: request["payload"] ?? .object([:]))
            default:
                throw Refusal("Unknown command \((request["cmd"] ?? .null).json)")
            }
            let focused = path().last!
            return [
                "ok": .bool(true),
                "name": .string(focused.name),
                "state": .object(focused.state),
                "actions": describe(actions()),
            ]
        } catch {
            return [
                "ok": .bool(false),
                "error": .string((error as? Refusal)?.message ?? "\(error)"),
                "actions": describe(actions()),
            ]
        }
    }

    private func path() -> [any IntrospectionNode] {
        var nodes: [any IntrospectionNode] = [root]
        while let child = nodes.last!.child { nodes.append(child) }
        return nodes
    }

    /// The focused node's actions first, then the ones each ancestor lends, nearest first.
    private func actions() -> [IntrospectionAction] {
        path().reversed().flatMap(\.actions)
    }

    private func perform(_ title: String, payload: JSONValue) throws {
        guard let action = actions().first(where: { $0.title == title }) else {
            throw Refusal("Unknown action \(JSONValue.string(title).json) on \(path().last!.name)")
        }
        guard let schema = action.input else {
            guard payload == .object([:]) || payload == .null else {
                throw Refusal("\(title) takes no payload, got \(payload.json)")
            }
            return try action.perform(payload)
        }
        let expected = Refusal("\(title) expects \(Self.describe(schema).json), got \(payload.json)")
        guard case .object(let fields) = payload,
              Set(fields.keys) == Set(schema.keys),
              fields.allSatisfy({ schema[$0.key] == $0.value.type })
        else { throw expected }
        do { try action.perform(payload) } catch { throw expected }
    }

    private func describe(_ actions: [IntrospectionAction]) -> JSONValue {
        .array(actions.map { action in
            var entry: [String: JSONValue] = ["title": .string(action.title)]
            if let input = action.input { entry["input"] = Self.describe(input) }
            return .object(entry)
        })
    }

    private static func describe(_ schema: [String: JSONType]) -> JSONValue {
        .object(schema.mapValues { .string($0.rawValue) })
    }
}

private struct Refusal: Error {
    let message: String
    init(_ message: String) { self.message = message }
}
