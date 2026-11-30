package io.github.mikhaiprykhodko.qaplayground.crosscutting.analytics;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.github.mikhaiprykhodko.qaplayground.util.DataLayer.ecommerce;
import static io.github.mikhaiprykhodko.qaplayground.util.DataLayer.events;
import static io.github.mikhaiprykhodko.qaplayground.util.DataLayer.items;
import static io.github.mikhaiprykhodko.qaplayground.util.DataLayer.number;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.data.Address;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow.PlacedOrder;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.LoggedInAs;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.DataLayer;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Analytics: the app pushes GA4 ecommerce events to window.dataLayer. Expected values (ids, prices,
 * currency) are read from the live page, never hardcoded.
 */
@UiTest
@Tag("market")
@DisplayName("Ecommerce tracking (dataLayer)")
class EcommerceTrackingTest {

    @Nested
    @DisplayName("Events")
    class Events {

        @BeforeEach
        void openShop(ShopPage shopPage) {
            shopPage.open();
            shopPage.waitForProducts();
        }

        @Test
        @Tag("ANA-01")
        @DisplayName("view_item_list lists exactly the products shown, in the market currency")
        void viewItemList(ShopPage shopPage, Page page, MarketContext ctx) {
            List<Map<String, Object>> list = events(page, "view_item_list");

            step("view_item_list was pushed, in " + ctx.market().currency(), () -> {
                Assertions.assertThat(list).as("view_item_list was pushed").isNotEmpty();
                Assertions.assertThat(ecommerce(list.getFirst()).get("currency"))
                        .isEqualTo(ctx.market().currency());
            });

            step(
                    "its items are exactly the products shown, in order",
                    () -> Assertions.assertThat(items(list.getFirst()))
                            .extracting(i -> i.get("item_id"))
                            .containsExactlyElementsOf(shopPage.productIds()));
        }

        @Test
        @Tag("ANA-02")
        @DisplayName("opening a product sends select_item and view_item with the card price")
        void selectAndViewItem(ShopPage shopPage, Page page) {
            String id = shopPage.productIds().getFirst();
            ProductCard.Details card = shopPage.card(id).read();

            shopPage.card(id).open();
            page.waitForCondition(() -> events(page, "view_item").size() == 1);

            for (String name : List.of("select_item", "view_item")) {
                step(name + ": " + id + " with the card name and price", () -> {
                    Map<String, Object> item =
                            items(events(page, name).getFirst()).getFirst();

                    Assertions.assertThat(item.get("item_id")).isEqualTo(id);
                    Assertions.assertThat(item.get("item_name")).isEqualTo(card.name());
                    Assertions.assertThat(number(item.get("price"))).isEqualByComparingTo(card.price());
                    Assertions.assertThat(number(item.get("quantity"))).isEqualByComparingTo(BigDecimal.ONE);
                });
            }
        }

        @Test
        @Tag("ANA-03")
        @DisplayName("add_to_cart carries quantity, value and variant")
        void addToCart(ShopPage shopPage, ProductPage productPage, Page page, MarketContext ctx) {
            List<String> withOptions = shopPage.productIdsWithOptions();

            assumeFalse(withOptions.isEmpty(), "No product with options in " + ctx.market());
            String id = withOptions.getFirst();

            shopPage.card(id).chooseOptionsLink.click();
            BigDecimal price = productPage.priceAmount();
            ProductPage.Chosen chosen = productPage.chooseAvailableOptions();

            step("add 2 with the chosen options", () -> {
                productPage.quantity.set(2);
                productPage.addButton.click();
                page.waitForCondition(() -> events(page, "add_to_cart").size() == 1);
            });

            Map<String, Object> event = events(page, "add_to_cart").getFirst();
            Map<String, Object> item = items(event).getFirst();

            step("add_to_cart: value = 2 × price, in the market currency", () -> {
                Assertions.assertThat(ecommerce(event).get("currency"))
                        .isEqualTo(ctx.market().currency());
                Assertions.assertThat(number(ecommerce(event).get("value")))
                        .isEqualByComparingTo(Money.round2(price.multiply(BigDecimal.TWO)));
                Assertions.assertThat(item.get("item_id")).isEqualTo(id);
                Assertions.assertThat(number(item.get("price"))).isEqualByComparingTo(price);
                Assertions.assertThat(number(item.get("quantity"))).isEqualByComparingTo(BigDecimal.TWO);
            });

            step(
                    "the variant is \"size / colour\"",
                    () -> Assertions.assertThat(item.get("item_variant"))
                            .isEqualTo(Stream.of(chosen.size(), chosen.color())
                                    .flatMap(Optional::stream)
                                    .collect(Collectors.joining(" / "))));
        }

        @Test
        @Tag("ANA-04")
        @DisplayName("removing from the cart sends remove_from_cart")
        void removeFromCart(ShopPage shopPage, CartPage cartPage, Page page) {
            String id = shopPage.directlyAddableProductIds().getFirst();

            step("add " + id + ", then remove it in the cart", () -> {
                shopPage.addToCart(id);
                cartPage.open();
                cartPage.line(id).removeButton.click();
            });

            step("remove_from_cart names " + id + ", quantity 1", () -> {
                Map<String, Object> item =
                        items(events(page, "remove_from_cart").getFirst()).getFirst();

                Assertions.assertThat(item.get("item_id")).isEqualTo(id);
                Assertions.assertThat(number(item.get("quantity"))).isEqualByComparingTo(BigDecimal.ONE);
            });
        }

        @Test
        @Tag("ANA-06")
        @DisplayName("every page view is tracked exactly once")
        void pageViews(ShopPage shopPage, Page page) {
            long before = DataLayer.eventNames(page).stream()
                    .filter("page_view"::equals)
                    .count();

            step("navigate home and back to the shop", () -> {
                shopPage.header
                        .navLink(io.github.mikhaiprykhodko.qaplayground.components.Header.NavItem.HOME)
                        .click();
                shopPage.header
                        .navLink(io.github.mikhaiprykhodko.qaplayground.components.Header.NavItem.SHOP)
                        .click();
                shopPage.waitForProducts();
            });

            step(
                    "exactly two more page_view events",
                    () -> Assertions.assertThat(DataLayer.eventNames(page).stream()
                                    .filter("page_view"::equals)
                                    .count())
                            .isEqualTo(before + 2));
        }
    }

    @Nested
    @LoggedInAs(User.STANDARD)
    @DisplayName("purchase")
    class Purchase {

        @BeforeEach
        void openShop(ShopPage shopPage) {
            shopPage.open();
            shopPage.waitForProducts();
        }

        @Test
        @Tag("ANA-05")
        @DisplayName("purchase matches the order: id, total, shipping and tax")
        void purchase(ShopPage shopPage, CartPage cartPage, CheckoutPage checkoutPage, Page page, MarketContext ctx) {
            String id = shopPage.directlyAddableProductIds().getFirst();
            String payment = ctx.market().payments().getFirst();

            Map<String, BigDecimal> cart = step("note the cart amounts", () -> {
                shopPage.addToCart(id);
                cartPage.open();

                return Map.of(
                        "total", cartPage.amount(cartPage.total),
                        "shipping", cartPage.amount(cartPage.shipping),
                        "vat", cartPage.amount(cartPage.vat));
            });

            String orderNumber = step("check out and place the order", () -> {
                cartPage.checkoutButton.click();
                checkoutPage.placeOrder(Address.of(ctx.market()), payment);

                return checkoutPage.orderNumber.innerText().trim();
            });

            step("purchase matches order " + orderNumber + ": total, shipping, tax, payment", () -> {
                Map<String, Object> purchase =
                        ecommerce(events(page, "purchase").getFirst());

                Assertions.assertThat(purchase.get("transaction_id")).isEqualTo(orderNumber);
                Assertions.assertThat(purchase.get("currency"))
                        .isEqualTo(ctx.market().currency());
                Assertions.assertThat(number(purchase.get("value"))).isEqualByComparingTo(cart.get("total"));
                Assertions.assertThat(number(purchase.get("shipping"))).isEqualByComparingTo(cart.get("shipping"));
                Assertions.assertThat(number(purchase.get("tax"))).isEqualByComparingTo(cart.get("vat"));
                Assertions.assertThat(purchase.get("payment_type")).isEqualTo(payment);
            });

            step(
                    "begin_checkout was sent exactly once",
                    () -> Assertions.assertThat(
                                    DataLayer.eventNames(page).stream().filter("begin_checkout"::equals))
                            .hasSize(1));
        }
    }

    @Nested
    @LoggedInAs(User.STANDARD)
    @Tag("journey")
    @DisplayName("Ecommerce funnel")
    class Funnel {

        private static final List<String> FUNNEL = List.of(
                "view_item_list", "select_item", "view_item", "add_to_cart", "view_cart", "begin_checkout", "purchase");

        private List<Map<String, Object>> recorded;

        @BeforeEach
        void recordFromTheStart(Page page, ShoppingFlow shopping) {
            // a full page load (e.g. cartPage.open()) resets dataLayer: record pushes as they happen,
            // installed before the first navigation
            recorded = DataLayer.record(page);
            shopping.openShop();
        }

        @Test
        @Tag("ANA-07")
        @DisplayName("a purchase produces the full funnel, in order, with consistent values")
        void funnel(ShopPage shopPage, CartPage cartPage, CheckoutFlow checkout, Page page, MarketContext ctx) {
            String id = shopPage.directlyAddableProductIds().getFirst();
            BigDecimal price = shopPage.card(id).read().price();

            step("view the product, then go back (select_item, view_item)", () -> {
                shopPage.card(id).open();
                // view_item fires once the product has loaded
                assertThat(page.getByTestId("product-page")).isVisible();
                page.goBack();
                shopPage.waitForProducts();
            });

            BigDecimal total = step("add it and view the cart (add_to_cart, view_cart)", () -> {
                shopPage.addToCart(id);
                cartPage.open();

                return cartPage.amount(cartPage.total);
            });

            PlacedOrder order = step("check out and buy (begin_checkout, purchase)", () -> {
                checkout.startFromCart();

                return checkout.placeOrder();
            });

            page.waitForCondition(() -> recorded.stream().anyMatch(e -> "purchase".equals(e.get("event"))));

            step("every funnel event was sent, in funnel order", () -> {
                List<String> names = recorded.stream()
                        .map(e -> (String) e.get("event"))
                        // some pushes have no event name (GA4 clears "ecommerce" between events), and
                        // List.of(…).contains(null) throws instead of returning false
                        .filter(Objects::nonNull)
                        .filter(FUNNEL::contains)
                        .toList();
                // indexOf returns an int: mapToInt + boxed() keeps the boxing explicit (IntelliJ misreads
                // map(names::indexOf) as "cannot convert int to Integer"; javac accepts both)
                List<Integer> firstIndex =
                        FUNNEL.stream().mapToInt(names::indexOf).boxed().toList();

                Assertions.assertThat(firstIndex)
                        .as("all funnel steps present: " + String.join(" → ", names))
                        .doesNotContain(Integer.valueOf(-1))
                        .isSorted();
            });

            step("the same product, price and " + ctx.market().currency() + " all the way down", () -> {
                for (String name : FUNNEL.subList(1, FUNNEL.size())) {
                    Map<String, Object> event = first(name);
                    Map<String, Object> item = items(event).stream()
                            .filter(i -> id.equals(i.get("item_id")))
                            .findFirst()
                            .orElseThrow(() -> new AssertionError(name + " has no item " + id));

                    Assertions.assertThat(ecommerce(event).get("currency"))
                            .as(name)
                            .isEqualTo(ctx.market().currency());
                    Assertions.assertThat(number(item.get("price"))).as(name).isEqualByComparingTo(price);
                }
            });

            step("purchase carries order " + order.orderNumber() + " and the cart total", () -> {
                Map<String, Object> purchase = ecommerce(first("purchase"));

                Assertions.assertThat(purchase.get("transaction_id")).isEqualTo(order.orderNumber());
                Assertions.assertThat(number(purchase.get("value"))).isEqualByComparingTo(total);
            });
        }

        private Map<String, Object> first(String name) {
            return recorded.stream()
                    .filter(e -> name.equals(e.get("event")))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("no " + name + " event"));
        }
    }
}
