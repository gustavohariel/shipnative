import IntrospectionKit
import Testing

@MainActor
final class Counter {
    var count = 0
    var backs = 0
}

struct SetInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["value": .number]
    let value: Int
}

struct CounterNode: IntrospectionNode {
    let counter: Counter
    let name = "Counter"
    var state: [String: JSONValue] { ["count": .number(counter.count)] }
    var actions: [IntrospectionAction] {
        [
            IntrospectionAction(title: "Increment") { counter.count += 1 },
            IntrospectionAction(title: "Set", input: SetInput.self) { counter.count = $0.value },
        ]
    }
}

struct ContainerNode: IntrospectionNode {
    let counter: Counter
    let name = "Container"
    let state: [String: JSONValue] = [:]
    var actions: [IntrospectionAction] { [IntrospectionAction(title: "goBack") { counter.backs += 1 }] }
    var child: (any IntrospectionNode)? { CounterNode(counter: counter) }
}

@MainActor
struct IntrospectionSessionTests {
    let counter = Counter()
    var session: IntrospectionSession { IntrospectionSession(root: ContainerNode(counter: counter)) }

    let actions: JSONValue = .array([
        .object(["title": .string("Increment")]),
        .object(["title": .string("Set"), "input": .object(["value": .string("number")])]),
        .object(["title": .string("goBack")]),
    ])

    func request(_ cmd: String, _ action: String? = nil, _ payload: JSONValue? = nil) -> JSONValue {
        var fields: [String: JSONValue] = ["cmd": .string(cmd)]
        if let action { fields["action"] = .string(action) }
        if let payload { fields["payload"] = payload }
        return .object(fields)
    }

    @Test func lsFocusesTheDeepestNodeAndListsLentActionsLast() {
        #expect(session.handle(request("ls")) == [
            "ok": .bool(true),
            "name": .string("Counter"),
            "state": .object(["count": .number(0)]),
            "actions": actions,
        ])
    }

    @Test func doRunsTheActionAndRepliesWithFreshState() {
        #expect(session.handle(request("do", "Set", .object(["value": .number(40)])))["state"] == .object(["count": .number(40)]))
        #expect(session.handle(request("do", "Increment"))["state"] == .object(["count": .number(41)]))
        _ = session.handle(request("do", "goBack"))
        #expect(counter.backs == 1)
    }

    @Test func unknownActionIsRefusedWithTheAvailableOnes() {
        #expect(session.handle(request("do", "Fly")) == [
            "ok": .bool(false),
            "error": .string(#"Unknown action "Fly" on Counter"#),
            "actions": actions,
        ])
    }

    @Test(arguments: [
        JSONValue.object(["value": .string("40")]),
        .object(["value": .number(40.5)]),
        .object([:]),
        .object(["value": .number(40), "extra": .bool(true)]),
        .array([]),
    ])
    func malformedPayloadNeverReachesTheAction(payload: JSONValue) {
        let reply = session.handle(request("do", "Set", payload))
        #expect(reply["error"] == .string(#"Set expects {"value":"number"}, got \#(payload.json)"#))
        #expect(counter.count == 0)
    }

    @Test func actionWithoutInputRefusesAPayload() {
        let reply = session.handle(request("do", "Increment", .object(["by": .number(2)])))
        #expect(reply["error"] == .string(#"Increment takes no payload, got {"by":2}"#))
        #expect(counter.count == 0)
    }
}
