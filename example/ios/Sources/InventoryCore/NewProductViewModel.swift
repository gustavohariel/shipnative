import Foundation
import Observation

public final class NewProductViewModel: ViewModel<
    NewProductViewModel.State, NewProductViewModel.Action, NewProductViewModel.Message
> {
    public enum Status: String, Sendable {
        case editing, creating, failed
    }

    @MainActor @Observable
    public final class State {
        public internal(set) var name = ""
        public internal(set) var status = Status.editing
    }

    public enum Action: Sendable {
        case setName(String)
        case create
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case created
        case createFailed
    }

    private let service: any InventoryService
    private let onCreated: (NewProductViewModel) -> Void

    /// `onCreated` is given this screen, so the caller closes this one and not whatever is on top.
    init(service: any InventoryService, onCreated: @escaping (NewProductViewModel) -> Void) {
        self.service = service
        self.onCreated = onCreated
        super.init(state: State())
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.setName(let name)):
            state.name = name
            if state.status == .failed { state.status = .editing }
        case .viewAction(.create) where !state.name.isEmpty && state.status != .creating:
            state.status = .creating
            let name = state.name
            Task {
                do {
                    try await service.create(name: name)
                    send(message: .created)
                } catch {
                    send(message: .createFailed)
                }
            }
        case .created:
            onCreated(self)
        case .createFailed:
            state.status = .failed
        default:
            break // Create with no name, or while a request is in flight
        }
    }
}
