package aggregator;

import aggregator.model.TransactionDTO;

import java.util.List;

public interface AggregatorService {
    List<TransactionDTO> getTransactions(String  account);
}
