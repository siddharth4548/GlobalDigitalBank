package com.gdb.apis.integrations;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HttpAadharApiService
 * Implementation of IAadharApiService that calls the external Aadhar API.
 */
public class HttpAadharApiService implements IAadharApiService {
    private final HttpClient httpClient;
    private final String API_URL = "https://aadhar-service.vercel.app/api/v1/verify/";

    public HttpAadharApiService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public boolean checkIfAadharIsValid(String aadharNumber) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL + aadharNumber))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            // Assuming the API returns 200 OK for a valid Aadhar
            return response.statusCode() == 200;
        } catch (Exception e) {
            System.err.println("Error calling Aadhar API: " + e.getMessage());
            return false;
        }
    }
}
