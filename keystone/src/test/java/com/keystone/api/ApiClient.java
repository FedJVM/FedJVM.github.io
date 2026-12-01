// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.api;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

final class ApiClient {
    record ApiResponse(int status, JsonNode body, byte[] rawBody, HttpResponse<byte[]> response) {
        String text(String field) {
            return body.path(field).asString();
        }
    }

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String baseUrl;

    ApiClient(int port) {
        this.baseUrl = "http://localhost:" + port;
    }

    ApiResponse get(String path, String... headers) {
        return send(request(path, headers).GET());
    }

    ApiResponse post(String path, Object body, String... headers) {
        return send(request(path, headers).POST(jsonBody(body)));
    }

    ApiResponse put(String path, Object body, String... headers) {
        return send(request(path, headers).PUT(jsonBody(body)));
    }

    ApiResponse delete(String path, String... headers) {
        return send(request(path, headers).DELETE());
    }

    static String[] bearer(String token) {
        return new String[]{"Authorization", "Bearer " + token};
    }

    static String[] header(String name, String value) {
        return new String[]{name, value};
    }

    static String[] withJson(String... headers) {
        List<String> combined = new ArrayList<>(List.of(headers));
        combined.add("Content-Type");
        combined.add("application/json");
        return combined.toArray(String[]::new);
    }

    static String toJson(Object value) {
        return JSON.writeValueAsString(value);
    }

    static JsonNode parse(String json) {
        return JSON.readTree(json);
    }

    private HttpRequest.Builder request(String path, String... headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path));
        String[] allHeaders = withJson(headers);
        for (int index = 0; index < allHeaders.length; index += 2) {
            builder.header(allHeaders[index], allHeaders[index + 1]);
        }
        return builder;
    }

    private static HttpRequest.BodyPublisher jsonBody(Object body) {
        return body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(toJson(body));
    }

    private ApiResponse send(HttpRequest.Builder builder) {
        try {
            HttpResponse<byte[]> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            byte[] raw = response.body();
            boolean isJson = response.headers().firstValue("Content-Type").map(type -> type.contains("json")).orElse(false);
            JsonNode body = isJson && raw.length > 0 ? JSON.readTree(raw) : JSON.nullNode();
            return new ApiResponse(response.statusCode(), body, raw, response);
        } catch (IOException | InterruptedException failure) {
            throw new IllegalStateException("request failed", failure);
        }
    }
}
