package lab;

import io.restassured.RestAssured;
import io.restassured.filter.session.SessionFilter;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.math.BigDecimal;
import java.util.Map;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrderApiIT {
    @LocalServerPort int port;
    @Autowired Products products; @Autowired Orders orders;
    long product;
    @BeforeEach void reset() {
        RestAssured.baseURI="http://127.0.0.1"; RestAssured.port=port;
        orders.deleteAll(); products.deleteAll(); product=products.save(new Product("Fixture",new BigDecimal("19.90"),10)).id;
    }
    static class Client {
        SessionFilter session=new SessionFilter(); String csrf;
        Client() { refresh(); }
        void refresh() { csrf=given().filter(session).get("/api/csrf").then().statusCode(200).extract().path("token"); }
        Client login(String user,String password,int status) {
            given().filter(session).header("X-CSRF-TOKEN",csrf).formParam("username",user).formParam("password",password)
                .post("/api/login").then().statusCode(status); refresh(); return this;
        }
        Response create(Object body) { return given().filter(session).header("X-CSRF-TOKEN",csrf).contentType("application/json").body(body).post("/api/orders"); }
        Response cancel(long id) { return given().filter(session).header("X-CSRF-TOKEN",csrf).post("/api/orders/"+id+"/cancel"); }
    }
    Client alice() { return new Client().login("alice","alice-demo",204); }
    @Test void homepageAndAssetsArePublic() {
        given().get("/").then().statusCode(200).contentType(containsString("text/html")).body(containsString("我的订单"));
        given().get("/shop.css").then().statusCode(200);
        given().get("/shop.js").then().statusCode(200);
    }
    @Test void anonymousCannotListOrders() { given().get("/api/orders").then().statusCode(401); }
    @Test void ownOrderListIsFilteredAndNewestFirst() {
        Client a=alice();
        long first=a.create(Map.of("productId",product,"quantity",1)).then().statusCode(201).extract().jsonPath().getLong("id");
        long second=a.create(Map.of("productId",product,"quantity",2)).then().statusCode(201).extract().jsonPath().getLong("id");
        Client b=new Client().login("bob","bob-demo",204);
        given().filter(b.session).get("/api/orders").then().statusCode(200).body("size()",equalTo(0));
        b.create(Map.of("productId",product,"quantity",1)).then().statusCode(201);
        a.cancel(first).then().statusCode(200);
        given().filter(a.session).queryParam("owner","bob").get("/api/orders").then().statusCode(200)
            .body("size()",equalTo(2)).body("[0].id",equalTo((int)second)).body("[1].id",equalTo((int)first))
            .body("owner",everyItem(equalTo("alice"))).body("[1].status",equalTo("CANCELLED"));
    }
    @Test void csrfStillRequiredForLoginAndLogout() {
        // Anonymous sendError dispatch is protected too: rejection is exposed as 401.
        Client anonymous=new Client();
        given().filter(anonymous.session).formParam("username","alice").formParam("password","alice-demo").post("/api/login").then().statusCode(401);
        given().filter(anonymous.session).get("/api/orders").then().statusCode(401);
        Client c=alice(); given().filter(c.session).post("/api/logout").then().statusCode(403);
        given().filter(c.session).get("/api/orders").then().statusCode(200);
    }
    @Test void publicProducts() { given().get("/api/products").then().statusCode(200).body("[0].stock",equalTo(10)); }
    @Test void loginRejectsWrongPassword() { new Client().login("alice","wrong",401); }
    @Test void anonymousCannotReadOrders() { given().get("/api/orders/1").then().statusCode(401); }
    @Test void anonymousWithCsrfCannotCreate() { new Client().create(Map.of("productId",product,"quantity",1)).then().statusCode(401); assertEquals(0,orders.count()); }
    @Test void csrfRequiredEvenAfterLogin() {
        Client c=alice(); given().filter(c.session).contentType("application/json").body(Map.of("productId",product,"quantity",1)).post("/api/orders").then().statusCode(403);
        assertEquals(0,orders.count());
    }
    @Test void completeLifecycle() {
        Client c=alice(); long id=c.create(Map.of("productId",product,"quantity",3)).then().statusCode(201).body("total",equalTo(59.7f)).body("status",equalTo("CREATED")).extract().jsonPath().getLong("id");
        given().filter(c.session).get("/api/orders/"+id).then().statusCode(200).body("owner",equalTo("alice"));
        given().get("/api/products").then().body("[0].stock",equalTo(7));
        c.cancel(id).then().statusCode(200).body("status",equalTo("CANCELLED")); c.cancel(id).then().statusCode(200);
        assertEquals(10,products.findById(product).orElseThrow().stock); assertEquals(1,orders.count());
    }
    @ParameterizedTest @ValueSource(strings={"0","-1","101","null","1.5","\"abc\""}) void invalidQuantity(String quantity) {
        alice().create("{\"productId\":"+product+",\"quantity\":"+quantity+"}").then().statusCode(400); assertEquals(0,orders.count());
    }
    @Test void missingFieldsAndMalformedJson() {
        Client c=alice(); c.create("{}").then().statusCode(400); c.create("{").then().statusCode(400);
    }
    @Test void insufficientStockIsAtomic() {
        alice().create(Map.of("productId",product,"quantity",11)).then().statusCode(409).body("message",equalTo("Insufficient stock"));
        assertEquals(0,orders.count()); assertEquals(10,products.findById(product).orElseThrow().stock);
    }
    @Test void anotherUserCannotAccessOrCancel() {
        long id=alice().create(Map.of("productId",product,"quantity",2)).then().statusCode(201).extract().jsonPath().getLong("id");
        Client bob=new Client().login("bob","bob-demo",204);
        given().filter(bob.session).get("/api/orders/"+id).then().statusCode(403); bob.cancel(id).then().statusCode(403);
        assertEquals(8,products.findById(product).orElseThrow().stock);
    }
    @Test void nonexistentResources() {
        Client c=alice(); c.create(Map.of("productId",Long.MAX_VALUE,"quantity",1)).then().statusCode(404);
        given().filter(c.session).get("/api/orders/"+Long.MAX_VALUE).then().statusCode(404); c.cancel(Long.MAX_VALUE).then().statusCode(404);
    }
    @Test void logoutInvalidatesSession() {
        Client c=alice(); given().filter(c.session).header("X-CSRF-TOKEN",c.csrf).post("/api/logout").then().statusCode(204);
        given().filter(c.session).get("/api/orders/1").then().statusCode(401);
    }
}
