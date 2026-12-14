import Foundation

@MainActor
public protocol IntrospectionNode {
    var name: String { get }
    var state: [String: JSONValue] { get }
    var actions: [IntrospectionAction] { get }
    var child: (any IntrospectionNode)? { get }
}

extension IntrospectionNode {
    public var child: (any IntrospectionNode)? { nil }
}

@MainActor
public protocol IntrospectionProviding: AnyObject {
    var introspectionNode: any IntrospectionNode { get }
}

/// The payload type of an action. `schema` maps each field to its JSON type, written by hand.
public protocol IntrospectionInput: Decodable {
    static var schema: [String: JSONType] { get }
}

@MainActor
public struct IntrospectionAction {
    public let title: String
    public let input: [String: JSONType]?
    let perform: (JSONValue) throws -> Void

    public init(title: String, perform: @escaping @MainActor () -> Void) {
        self.title = title
        self.input = nil
        self.perform = { _ in perform() }
    }

    public init<Input: IntrospectionInput>(
        title: String,
        input: Input.Type,
        perform: @escaping @MainActor (Input) -> Void
    ) {
        self.title = title
        self.input = Input.schema
        self.perform = { payload in
            perform(try JSONDecoder().decode(Input.self, from: JSONEncoder().encode(payload)))
        }
    }
}
