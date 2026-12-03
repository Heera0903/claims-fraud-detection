package com.fraud.detection.client;

import com.fraud.detection.dto.flask.FlaskFullAnalysisResponse;
import com.fraud.detection.dto.flask.FlaskQuickAnalysisResponse;
import com.fraud.detection.exception.FlaskUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * HTTP client for the external Flask ML microservice.
 *
 * Responsibilities (see architecture):
 *   React -> Spring Boot -> Flask ML API -> Spring Boot -> MySQL -> React
 *
 * This class is the only component allowed to talk to Flask.
 */
@Component
public class FlaskMLClient {

    private static final Logger log = LoggerFactory.getLogger(FlaskMLClient.class);

    private final RestClient restClient;
    private final String baseUrl;

    public FlaskMLClient(@Value("${flask.base-url}") String baseUrl,
                         @Value("${flask.timeout-ms}") long timeoutMs) {
        this.baseUrl = baseUrl;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory(timeoutMs))
                .build();
    }

    private ClientHttpRequestFactory requestFactory(long timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofMillis(timeoutMs);
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return factory;
    }

    /**
     * Mode 1 - Full Analysis. Forwards the four datasets (as CSV bytes) to Flask /analyze.
     */
    public FlaskFullAnalysisResponse fullAnalysis(byte[] provider, byte[] beneficiary,
                                                  byte[] inpatient, byte[] outpatient) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("provider", new NamedByteArrayResource(provider, "provider.csv"));
        body.add("beneficiary", new NamedByteArrayResource(beneficiary, "beneficiary.csv"));
        body.add("inpatient", new NamedByteArrayResource(inpatient, "inpatient.csv"));
        body.add("outpatient", new NamedByteArrayResource(outpatient, "outpatient.csv"));

        return post("/analyze", body, FlaskFullAnalysisResponse.class);
    }

    /**
     * Mode 2 - Quick Analysis. Forwards the 43-feature data (as CSV bytes) to Flask /predict-csv.
     */
    public FlaskQuickAnalysisResponse quickAnalysis(byte[] file) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new NamedByteArrayResource(file, "features.csv"));
        return post("/predict-csv", body, FlaskQuickAnalysisResponse.class);
    }

    public boolean isHealthy() {
        try {
            restClient.get().uri("/health").retrieve().toBodilessEntity();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private <T> T post(String path, MultiValueMap<String, Object> body, Class<T> responseType) {
        try {
            return restClient.post()
                    .uri(path)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .onStatus(status -> status.isError(), (request, response) -> {
                        throw new FlaskUnavailableException(
                                "ML service returned HTTP " + response.getStatusCode().value()
                                        + " for " + path + ". " + readBody(response));
                    })
                    .body(responseType);
        } catch (ResourceAccessException ex) {
            log.error("Flask ML service unreachable at {}{}", baseUrl, path, ex);
            throw new FlaskUnavailableException(
                    "The ML analysis service is unavailable at " + baseUrl
                            + ". Please ensure the Flask API is running.", ex);
        }
    }

    private static String readBody(ClientHttpResponse response) {
        try {
            return new String(response.getBody().readAllBytes());
        } catch (Exception ex) {
            return "";
        }
    }

    /**
     * ByteArrayResource carrying a filename so Flask receives a sensible name.
     */
    private static final class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        NamedByteArrayResource(byte[] bytes, String filename) {
            super(bytes);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
