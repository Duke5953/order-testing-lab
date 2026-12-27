package lab;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderServiceTest {
    @Autowired OrderService service; @Autowired Products products; @Autowired Orders orders;
    long product;
    @BeforeEach void reset() { orders.deleteAll(); products.deleteAll(); product=products.save(new Product("Fixture",new BigDecimal("19.90"),10)).id; }
    @Test void exactMoneyAndStock() {
        PurchaseOrder o=service.create("alice",product,3);
        assertEquals(new BigDecimal("59.70"),o.total); assertEquals(7,stock()); assertEquals(1,orders.count());
    }
    @Test void exactStockBoundary() { service.create("alice",product,10); assertEquals(0,stock()); }
    @Test void insufficientStockRollsBack() {
        assertStatus(409,() -> service.create("alice",product,11)); assertEquals(10,stock()); assertEquals(0,orders.count());
    }
    @ParameterizedTest @ValueSource(ints={-1,0,101}) void quantityBoundary(int quantity) {
        assertStatus(400,() -> service.create("alice",product,quantity)); assertEquals(10,stock()); assertEquals(0,orders.count());
    }
    @Test void maximumQuantityAcceptedWhenStockAvailable() {
        Product p=products.findById(product).orElseThrow(); p.stock=100; products.save(p);
        assertEquals(100,service.create("alice",product,100).quantity); assertEquals(0,stock());
    }
    @Test void missingProductDoesNotCreateOrder() { assertStatus(404,() -> service.create("alice",Long.MAX_VALUE,1)); assertEquals(0,orders.count()); }
    @Test void cancelTwiceRestoresOnce() {
        long id=service.create("alice",product,2).id;
        assertEquals("CANCELLED",service.cancel("alice",id).status);
        service.cancel("alice",id); assertEquals(10,stock());
    }
    @Test void otherOwnerCannotReadOrCancel() {
        long id=service.create("alice",product,2).id;
        assertStatus(403,() -> service.get("bob",id)); assertStatus(403,() -> service.cancel("bob",id)); assertEquals(8,stock());
    }
    @Test void missingOrder() { assertStatus(404,() -> service.get("alice",Long.MAX_VALUE)); assertStatus(404,() -> service.cancel("alice",Long.MAX_VALUE)); }
    @Test void invalidStateCannotRestoreStock() {
        PurchaseOrder o=service.create("alice",product,2); o.status="SHIPPED"; orders.save(o);
        assertStatus(409,() -> service.cancel("alice",o.id)); assertEquals(8,stock());
    }
    @Test void simultaneousOrdersCannotOversell() throws Exception {
        try(ExecutorService pool=Executors.newFixedThreadPool(2)) {
            CountDownLatch start=new CountDownLatch(1);
            Callable<Integer> task=() -> { start.await(); try { service.create("alice",product,7); return 201; } catch(ResponseStatusException ex) { return ex.getStatusCode().value(); } };
            Future<Integer> a=pool.submit(task), b=pool.submit(task); start.countDown();
            assertEquals(java.util.Set.of(201,409),java.util.Set.of(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS)));
            assertEquals(3,stock()); assertEquals(1,orders.count());
        }
    }
    @Test void simultaneousCancellationRestoresOnce() throws Exception {
        long id=service.create("alice",product,2).id;
        try(ExecutorService pool=Executors.newFixedThreadPool(2)) {
            CountDownLatch start=new CountDownLatch(1);
            Callable<String> task=() -> { start.await(); return service.cancel("alice",id).status; };
            Future<String> a=pool.submit(task),b=pool.submit(task); start.countDown();
            assertEquals("CANCELLED",a.get(15,TimeUnit.SECONDS)); assertEquals("CANCELLED",b.get(15,TimeUnit.SECONDS)); assertEquals(10,stock());
        }
    }
    int stock() { return products.findById(product).orElseThrow().stock; }
    static void assertStatus(int code,org.junit.jupiter.api.function.Executable call) { assertEquals(code,assertThrows(ResponseStatusException.class,call).getStatusCode().value()); }
}
