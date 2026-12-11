package me.supcheg.advancedgui.resourcepack;

import com.sun.net.httpserver.HttpServer;
import me.supcheg.advancedgui.api.controller.ResourcePackConfiguration;

import java.io.Closeable;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ResourcePackHttpServer implements Closeable {
    private static final String PATH = "/resourcepack.zip";

    public static URI downloadUri(ResourcePackConfiguration configuration) {
        return URI.create("http://" + configuration.serverAddress() + ":" + configuration.serverPort() + PATH);
    }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        var thread = new Thread(runnable, "advancedgui-resourcepack");
        thread.setDaemon(true);
        return thread;
    });

    public ResourcePackHttpServer(ResourcePackConfiguration configuration, ResourcePackProvider packProvider) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(configuration.serverPort()), 0);
        this.server.setExecutor(executor);
        this.server.createContext(PATH, exchange -> {
            var contents = packProvider.resourcePack().zipBytes();

            exchange.getResponseHeaders().add("Content-Type", "application/zip");
            exchange.sendResponseHeaders(200, contents.length);

            try (var out = exchange.getResponseBody()) {
                out.write(contents);
            }
        });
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
