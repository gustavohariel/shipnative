package dev.shipnative.inventory.core

import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

private const val PRODUCTS = """[{"id": "1", "name": "Oat milk", "stockCount": 2}]"""

/**
 * A request can finish after the screen that sent it is gone. These hold each one until the test
 * answers it. The dispatcher is unconfined, so an answer is handled before `respond` returns.
 */
class HomeTest {
    private val transport = HeldTransport()
    private val core = InventoryCore(
        transport,
        MemoryStorage(),
        MemoryStorage(mapOf("session.token" to "token-ana", "session.email" to "ana@example.com")),
        Dispatchers.Unconfined,
    )

    @Test
    fun aSaveThatFinishesAfterSignOutChangesNothing() {
        transport.respond("GET /products", 200, PRODUCTS)
        val list = core.list()
        list.send(InventoryListViewModel.Action.SelectProduct("1"))
        val detail = core.detail()

        detail.send(InventoryDetailViewModel.Action.Save)
        core.settings().send(SettingsViewModel.Action.SignOut)
        transport.respond("PUT /products/1", 204)

        assertEquals(true, detail.state.value.isSaved)
        assertIs<InventoryCore.Screen.SignedOut>(core.state.value.screen)
        // the signed-out list did not reload
        assertEquals(InventoryListViewModel.Status.Loaded, list.state.value.status)
    }

    @Test
    fun aLinkWaitingForTheListOpensNothingAfterSignOut() {
        val inventory = core.home().modal.tabs.inventory
        core.send(InventoryCore.Action.OpenLink("inventory://products/1"))
        core.settings().send(SettingsViewModel.Action.SignOut)
        transport.respond("GET /products", 200, PRODUCTS)

        assertIs<InventoryCore.Screen.SignedOut>(core.state.value.screen)
        assertEquals(1, inventory.state.value.routes.size)
    }

    @Test
    fun aNewerLinkReplacesOneWaitingForTheList() {
        val inventory = core.home().modal.tabs.inventory
        core.send(InventoryCore.Action.OpenLink("inventory://products/1"))
        core.send(InventoryCore.Action.OpenLink("inventory://settings"))
        transport.respond("GET /products", 200, PRODUCTS)

        assertEquals(TabNavigator.Tab.Settings, core.home().modal.tabs.state.value.selected)
        assertEquals(1, inventory.state.value.routes.size)
    }

    @Test
    fun aCreateThatFinishesLateClosesOnlyItsOwnSheet() {
        transport.respond("GET /products", 200, PRODUCTS)
        val list = core.list()
        val modal = core.home().modal
        list.send(InventoryListViewModel.Action.AddProduct)
        val first = modal.newProduct()!!
        first.send(NewProductViewModel.Action.SetName("Chai syrup"))
        first.send(NewProductViewModel.Action.Create)
        modal.send(ModalNavigator.Action.Dismiss)
        list.send(InventoryListViewModel.Action.AddProduct)
        val second = modal.newProduct()

        transport.respond("POST /products", 201)
        transport.respond("GET /products", 200, PRODUCTS) // the list shows the new product

        assertSame(second, modal.newProduct())
    }
}

fun InventoryCore.home() = (state.value.screen as InventoryCore.Screen.SignedIn).home

fun InventoryCore.list() = (home().modal.tabs.inventory.state.value.routes.first() as Route.InventoryList).viewModel

fun InventoryCore.detail() = (home().modal.tabs.inventory.state.value.routes.last() as Route.InventoryDetail).viewModel

fun InventoryCore.settings() = (home().modal.tabs.settings.state.value.routes.first() as Route.Settings).viewModel

fun ModalNavigator.newProduct() = (state.value.routes.lastOrNull() as? ModalRoute.NewProduct)?.viewModel
