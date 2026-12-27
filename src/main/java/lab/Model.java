package lab;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.Optional;

@Entity
class Product {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    public String name;
    @Column(nullable=false, precision=12, scale=2) public BigDecimal price;
    @Column(nullable=false) public int stock;
    protected Product() {}
    Product(String name, BigDecimal price, int stock) { this.name=name; this.price=price; this.stock=stock; }
}
@Entity @Table(name="purchase_orders")
class PurchaseOrder {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public String owner;
    @Column(nullable=false) public Long productId;
    public int quantity;
    @Column(nullable=false, precision=12, scale=2) public BigDecimal total;
    @Column(nullable=false) public String status;
    protected PurchaseOrder() {}
    PurchaseOrder(String owner, Product p, int quantity) {
        this.owner=owner; this.productId=p.id; this.quantity=quantity;
        this.total=p.price.multiply(BigDecimal.valueOf(quantity)); this.status="CREATED";
    }
}
interface Products extends JpaRepository<Product,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id") Optional<Product> locked(Long id);
}
interface Orders extends JpaRepository<PurchaseOrder,Long> {
    java.util.List<PurchaseOrder> findByOwnerOrderByIdDesc(String owner);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id = :id") Optional<PurchaseOrder> locked(Long id);
}
