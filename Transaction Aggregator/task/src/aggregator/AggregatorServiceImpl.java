package aggregator;

import aggregator.model.TransactionDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class AggregatorServiceImpl implements AggregatorService {

    private static final int MAX_RETRY = 5;

    @Value("${url1}")
    String url1;
    @Value("${url2}")
    String url2;

    @Override
    @Cacheable("transactions")
    public List<TransactionDTO> getTransactions(String account) {
        RestTemplate restTemplate = new RestTemplate();

        String uri1 = UriComponentsBuilder.fromHttpUrl(url1)
                .queryParam("account", account)
                .toUriString();

        String uri2 = UriComponentsBuilder.fromHttpUrl(url2)
                .queryParam("account", account)
                .toUriString();

        // Lancer les deux appels en parallèle
        CompletableFuture<List<TransactionDTO>> future1 =
                CompletableFuture.supplyAsync(() -> fetchWithRetry(restTemplate, uri1));

        CompletableFuture<List<TransactionDTO>> future2 =
                CompletableFuture.supplyAsync(() -> fetchWithRetry(restTemplate, uri2));

        // Attendre les deux résultats
        List<TransactionDTO> dataFromServer1 = future1.join();
        List<TransactionDTO> dataFromServer2 = future2.join();

        // Fusionner les deux listes
        List<TransactionDTO> combined = new ArrayList<>();
        if (dataFromServer1 != null) combined.addAll(dataFromServer1);
        if (dataFromServer2 != null) combined.addAll(dataFromServer2);

        // Trier par timestamp (du plus récent au plus ancien)
        combined.sort(Comparator.comparing(
                t -> LocalDateTime.parse(t.getTimestamp(), DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                Comparator.reverseOrder()
        ));

        return combined;
    }

    private List<TransactionDTO> fetchWithRetry(RestTemplate restTemplate, String uri) {
        int attempt = 0;
        while (attempt < MAX_RETRY) {
            try {
                ResponseEntity<List<TransactionDTO>> response = restTemplate.exchange(
                        uri,
                        HttpMethod.GET,
                        null,
                        new ParameterizedTypeReference<List<TransactionDTO>>() {}
                );

                if (response.getStatusCode().is2xxSuccessful()) {
                    return response.getBody();
                } else if (response.getStatusCode().value() == 529 || response.getStatusCode().value() == 503) {
                    attempt++;
                    Thread.sleep(200); // petite pause
                } else {
                    break;
                }
            } catch (Exception e) {
                attempt++;
            }
        }
        return null;
    }
}