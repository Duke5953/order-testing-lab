package lab;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class OrderService {
    private final Products products;
    private final Orders orders;
    public OrderService(Products products, Orders orders) { this.products=products; this.orders=orders; }
    public PurchaseOrder create(String owner, long productId, int quantity) {
        if(quantity<1 || quantity>100) throw error(HttpStatus.BAD_REQUEST,"Quantity must be 1..100");
        Product p=products.locked(productId).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Product not found"));
        if(p.stock<quantity) throw error(HttpStatus.CONFLICT,"Insufficient stock");
        p.stock-=quantity;
        return orders.save(new PurchaseOrder(owner,p,quantity));
    }
    @Transactional(readOnly=true)
    public PurchaseOrder get(String owner, long id) {
        return owned(owner,orders.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Order not found")));
    }
    @Transactional(readOnly=true)
    public java.util.List<PurchaseOrder> list(String owner) {
        return orders.findByOwnerOrderByIdDesc(owner);
    }
    public PurchaseOrder cancel(String owner, long id) {
        PurchaseOrder order=owned(owner,orders.locked(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Order not found")));
        if(order.status.equals("CANCELLED")) return order;
        if(!order.status.equals("CREATED")) throw error(HttpStatus.CONFLICT,"Order cannot be cancelled");
        Product p=products.locked(order.productId).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Product not found"));
        p.stock+=order.quantity;
        order.status="CANCELLED";
        return order;
    }
    private PurchaseOrder owned(String owner, PurchaseOrder order) {
        if(!order.owner.equals(owner)) throw error(HttpStatus.FORBIDDEN,"Access denied");
        return order;
    }
    static ResponseStatusException error(HttpStatus status,String message) { return new ResponseStatusException(status,message); }
}
