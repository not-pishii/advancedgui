package me.supcheg.advancedgui.resourcepack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import me.supcheg.advancedgui.api.controller.ResourcePackConfiguration;

import java.io.Closeable;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ResourcePackHttpServer implements Closeable {
    private static final String PATH = "/resourcepack/";
    private static final String SUFFIX = ".zip";

    public static URI downloadUri(ResourcePackConfiguration configuration, String sha1Hex) {
        return URI.create("http://" + configuration.serverAddress() + ":" + configuration.serverPort() + PATH + sha1Hex + SUFFIX);
    }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ResourcePackHttpServer(ResourcePackConfiguration configuration, ResourcePackProvider packProvider) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(configuration.serverPort()), 0);
        this.server.setExecutor(executor);
        this.server.createContext(PATH, exchange -> {
            try {
                serve(exchange, packProvider);
            } catch (IllegalArgumentException e) {
                respond(exchange, 404);
            } catch (Exception e) {
                respond(exchange, 500);
            } finally {
                exchange.close();
            }
        });
    }

    private static void serve(HttpExchange exchange, ResourcePackProvider packProvider) throws IOException {
        String sha1Hex = sha1FromPath(exchange.getRequestURI().getPath());
        if (sha1Hex == null) {
            throw new IllegalArgumentException("Not a resource pack download path: " + exchange.getRequestURI());
        }

        var contents = packProvider.resourcePackBySha1(sha1Hex).zipBytes();

        exchange.getResponseHeaders().add("Content-Type", "application/zip");
        exchange.getResponseHeaders().add("Cache-Control", "public, max-age=31536000, immutable");
        exchange.sendResponseHeaders(200, contents.length);

        try (var out = exchange.getResponseBody()) {
            out.write(contents);
        }
    }

    private static String sha1FromPath(String path) {
        if (!path.startsWith(PATH) || !path.endsWith(SUFFIX)) {
            return null;
        }
        String sha1Hex = path.substring(PATH.length(), path.length() - SUFFIX.length());
        return sha1Hex.isEmpty() || sha1Hex.indexOf('/') >= 0 ? null : sha1Hex;
    }

    private static void respond(HttpExchange exchange, int status) {
        try {
            exchange.sendResponseHeaders(status, -1);
        } catch (IOException | IllegalStateException ignored) {
        }
    }

    public void start() {
        this.server.start();
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
