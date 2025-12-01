package aggregator;

import aggregator.model.TransactionDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class Controller {

    private final AggregatorService service;

    public Controller(AggregatorService service) {
        this.service = service;
    }

    @GetMapping("/aggregate")
    public ResponseEntity<List<TransactionDTO>> getTransactions(@RequestParam String account) {
        return ResponseEntity.ok(service.getTransactions(account));
    }
}