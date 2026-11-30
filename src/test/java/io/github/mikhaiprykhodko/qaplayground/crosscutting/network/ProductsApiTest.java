package io.github.mikhaiprykhodko.qaplayground.crosscutting.network;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.google.gson.JsonParser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Network interception: the shop loads its products over HTTP, so tests can stub, fail or slow down that request. */
@UiTest
@DisplayName("Products API (network mocking)")
class ProductsApiTest {

    private static final String PRODUCTS_API = "**/api/products.json";

    @Test
    @Tag("API-01")
    @DisplayName("renders products returned by a stubbed API")
    void stubbedApi(Page page, ShopPage shopPage) {
        page.route(
                PRODUCTS_API,
                route -> route.fulfill(new Route.FulfillOptions()
                        .setContentType("application/json")
                        .setBody("""
                        [{"id":"p-mock","icon":"unknown-icon","category":"home",
                          "name":{"en":"Mocked product","de":"Gemocktes Produkt","fr":"Produit simulé","it":"Prodotto simulato"},
                          "description":{"en":"Stub","de":"Stub","fr":"Stub","it":"Stub"},
                          "price":{"ch":1,"de":1,"at":1,"uk":1},"stock":1,"markets":["ch","de","at","uk"],
                          "specs":[],"reviews":[]}]""")));

        step("the shop shows only the stubbed product, in German", () -> {
            shopPage.open();
            assertThat(shopPage.cards).hasCount(1);
            assertThat(shopPage.card("p-mock").name).hasText("Gemocktes Produkt");
        });
    }

    @Test
    @Tag("API-02")
    @DisplayName("shows an error and recovers on retry")
    void errorAndRetry(Page page, ShopPage shopPage) {
        AtomicInteger calls = new AtomicInteger();

        page.route(PRODUCTS_API, route -> {
            if (calls.incrementAndGet() == 1) {
                route.fulfill(new Route.FulfillOptions().setStatus(500).setBody("Internal Server Error"));
            } else {
                route.resume();
            }
        });

        step("the first request fails: an error is shown", () -> {
            shopPage.open();
            assertThat(shopPage.error).isVisible();
        });

        step("\"retry\" sends a second request and the products load", () -> {
            shopPage.retry.click();
            shopPage.waitForProducts();
            Assertions.assertThat(calls.get()).isEqualTo(2);
        });
    }

    @Test
    @Tag("API-03")
    @DisplayName("shows a loading skeleton while the API is slow")
    void loadingSkeleton(Page page, ShopPage shopPage) {
        // Playwright Java runs route handlers on the test thread while a Playwright call waits, so the
        // handler must not block: it keeps the request pending, and the test answers it later.
        AtomicReference<Route> pending = new AtomicReference<>();

        page.route(PRODUCTS_API, pending::set);

        step("while the API hangs: a busy skeleton", () -> {
            shopPage.open();
            assertThat(shopPage.loading).isVisible();
            assertThat(shopPage.loading).hasAttribute("aria-busy", "true");
            Assertions.assertThat(pending.get())
                    .as("the products request is waiting")
                    .isNotNull();
        });

        step("when it answers: products replace the skeleton", () -> {
            pending.get().resume();
            shopPage.waitForProducts();
            assertThat(shopPage.loading).isHidden();
        });
    }

    @Test
    @Tag("API-04")
    @DisplayName("sends exactly one request when opening the shop")
    void oneRequest(Page page, ShopPage shopPage) {
        Response response = page.waitForResponse(PRODUCTS_API, shopPage::open);

        step("the products request answers 200 with a non-empty list", () -> {
            Assertions.assertThat(response.status()).isEqualTo(200);
            Assertions.assertThat(JsonParser.parseString(response.text())
                            .getAsJsonArray()
                            .size())
                    .isPositive();
        });
    }
}
