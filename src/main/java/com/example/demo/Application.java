package com.example.demo;

public class Application {

    public static void main(String[] args) throws Exception {

        int port = 8081;

        com.sun.net.httpserver.HttpServer server =
            com.sun.net.httpserver.HttpServer.create(
                new java.net.InetSocketAddress(port), 0);

        server.createContext("/", exchange -> {

            String response =
                "Hello! My CI/CD Pipeline Version 2 is Running Successfully.";

            exchange.sendResponseHeaders(200, response.length());

            try (var output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }
        });

        server.start();

        System.out.println("Application running on port " + port);
    }
}
