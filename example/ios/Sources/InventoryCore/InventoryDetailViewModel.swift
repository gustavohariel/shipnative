import Foundation
import Observation

public final class InventoryDetailViewModel: ViewModel<
    InventoryDetailViewModel.State, InventoryDetailViewModel.Action, InventoryDetailViewModel.Message
> {
    @MainActor @Observable
    public final class State {
        public let productId: String
        public internal(set) var stockCount: Int
        public internal(set) var isSaved = false
        public internal(set) var saveFailed = false

        init(productId: String, stockCount: Int) {
            self.productId = productId
            self.stockCount = stockCount
        }
    }

    public enum Action: Sendable {
        case increment, decrement, save
        case setQuantity(Int)
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case saved(stockCount: Int)
        case saveFailed
    }

    private let service: any InventoryService
    private let onSaved: () -> Void

    init(product: Product, service: any InventoryService, onSaved: @escaping () -> Void) {
        self.service = service
        self.onSaved = onSaved
        super.init(state: State(productId: product.id, stockCount: product.stockCount))
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.increment):
            state.stockCount += 1
            state.isSaved = false
            state.saveFailed = false
        case .viewAction(.decrement) where state.stockCount > 0:
            state.stockCount -= 1
            state.isSaved = false
            state.saveFailed = false
        case .viewAction(.setQuantity(let quantity)) where quantity >= 0:
            state.stockCount = quantity
            state.isSaved = false
            state.saveFailed = false
        case .viewAction(.save):
            let stockCount = state.stockCount
            state.saveFailed = false
            Task {
                do {
                    try await service.save(productId: state.productId, stockCount: stockCount)
                    send(message: .saved(stockCount: stockCount))
                } catch {
                    send(message: .saveFailed)
                }
            }
        case .saved(let stockCount):
            // The count may have changed while the request was in flight.
            state.isSaved = state.stockCount == stockCount
            onSaved()
        case .saveFailed:
            state.saveFailed = true
        default:
            break // decrementing at zero, a negative quantity: nothing changes
        }
    }
}
