package com.dnpshuser.urlshortener;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class App {
    public static void main(String[] args) throws IOException {
        SchemaInitializer.ensureReady();
        int port = Helpers.resolvePort();
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0" , port), 0);
        server.setExecutor(Executors.newCachedThreadPool());

        UrlShortenerService service = new UrlShortenerService();

        server.createContext("/api/shorten", exchange -> 
                    RequestHandler.handleUrlShorteningRequest(exchange, service));
        server.createContext("/url/", exchange -> 
                    RequestHandler.handleUrlRedirectionRequest(exchange, service));
        
        server.start();
        Helpers.print("JSON API server running on http://localhost:" + port);
    }
}

