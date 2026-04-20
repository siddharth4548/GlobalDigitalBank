package com.gdb.apis.integrations;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * HttpAadharApiService
 * Implementation of IAadharApiService that calls the external Aadhar API.
 */
public class HttpAadharApiService implements IAadharApiService {

    private static final Logger logger = LogManager.getLogger(HttpAadharApiService.class);

    private final HttpClient httpClient;
    private final String API_URL = "https://aadhar-service.vercel.app/api/v1/verify/";

    public HttpAadharApiService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public boolean checkIfAadharIsValid(String aadharNumber) {
        logger.info("Calling external Aadhar API for number: {}", aadharNumber);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL + aadharNumber))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            logger.trace("Aadhar API response - Status: {}, Aadhar: {}", response.statusCode(), aadharNumber);

            // Assuming the API returns 200 OK for a valid Aadhar
            boolean isValid = response.statusCode() == 200;
            if (isValid) {
                logger.info("Aadhar API validated successfully: {}", aadharNumber);
            } else {
                logger.warn("Aadhar API returned non-200 for: {} | HTTP Status: {}", aadharNumber, response.statusCode());
            }
            return isValid;
        } catch (Exception e) {
            System.err.println("Error calling Aadhar API: " + e.getMessage());
            logger.error("Exception while calling Aadhar API for: {} | Error: {}", aadharNumber, e.getMessage(), e);
            return false;
        }
    }
}
