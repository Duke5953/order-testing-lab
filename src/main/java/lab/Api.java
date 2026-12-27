package lab;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api")
class Api {
    private final Products products; private final OrderService service;
    Api(Products products,OrderService service) { this.products=products; this.service=service; }
    @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token) {
        return Map.of("headerName",token.getHeaderName(),"token",token.getToken());
    }
    @GetMapping("/products") List<Product> products() { return products.findAll(); }
    record CreateOrder(@NotNull @Positive Long productId, @NotNull @Min(1) @Max(100) Integer quantity) {}
    @PostMapping("/orders") ResponseEntity<PurchaseOrder> create(Principal p,@Valid @RequestBody CreateOrder body) {
        PurchaseOrder order=service.create(p.getName(),body.productId(),body.quantity());
        return ResponseEntity.status(201).body(order);
    }
    @GetMapping("/orders") List<PurchaseOrder> list(Principal p) { return service.list(p.getName()); }
    @GetMapping("/orders/{id}") PurchaseOrder get(Principal p,@PathVariable long id) { return service.get(p.getName(),id); }
    @PostMapping("/orders/{id}/cancel") PurchaseOrder cancel(Principal p,@PathVariable long id) { return service.cancel(p.getName(),id); }
}
@RestControllerAdvice
class Errors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String,Object>> business(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("status",ex.getStatusCode().value(),"message",Objects.requireNonNullElse(ex.getReason(),"Request rejected")));
    }
    @ExceptionHandler({MethodArgumentNotValidException.class,HttpMessageNotReadableException.class})
    ResponseEntity<Map<String,Object>> invalid(Exception ex) {
        return ResponseEntity.badRequest().body(Map.of("status",400,"message","Invalid request body"));
    }
}
