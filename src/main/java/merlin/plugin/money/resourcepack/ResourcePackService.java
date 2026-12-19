package merlin.plugin.money.resourcepack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import merlin.plugin.money.Money;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

/**
 * Offers the plugin's resource pack (the coin icon) to players when they join and serves it over HTTP itself,
 * so that it needs no hosting elsewhere. Remembers who loaded it, so that dialogs show the coin only to them.
 */
public class ResourcePackService implements Listener {
    private static final String SECTION = "resource-pack";
    private static final String PACK_RESOURCE = "resourcepack.zip";
    private static final String PATH = "/money-resourcepack.zip";
    /** Identifies this pack on the client, beside other server packs. Stays the same, so a new version replaces the old. */
    private static final UUID PACK_ID = UUID.fromString("6f1d2a7e-4c1b-4a8e-9a53-2f6a0c9b7d41");
    private static final int DEFAULT_PORT = 8174;

    private final Money plugin;
    private final Map<UUID, String> joinHosts = new HashMap<>();
    private final Set<UUID> loaded = new HashSet<>();
    private HttpServer server;
    /** HttpServer.stop() doesn't end the threads of its executor, so the service ends them itself. */
    private ExecutorService executor;
    private byte[] pack;
    private byte[] sha1;
    private String host;
    private int port;
    private boolean required;
    private String prompt;

    public ResourcePackService(final Money plugin) {
        this.plugin = plugin;
    }

    /**
     * Reads the settings and starts serving the pack, unless config.yml turns it off.
     */
    public void start() {
        final ConfigurationSection section = plugin.getConfig().getConfigurationSection(SECTION);
        final boolean enabled = section == null || section.getBoolean("enabled", true);

        port = section == null ? DEFAULT_PORT : section.getInt("port", DEFAULT_PORT);
        host = section == null ? "" : section.getString("host", "").trim();
        required = section != null && section.getBoolean("required", false);
        prompt = section == null ? "" : section.getString("prompt", "");

        if (!enabled) {
            plugin.getLogger().info("The resource pack is turned off in config.yml; shops show a gold nugget instead of the coin.");
            return;
        }

        try (InputStream input = plugin.getResource(PACK_RESOURCE)) {
            if (input == null) {
                plugin.getLogger().warning("The plugin jar has no " + PACK_RESOURCE + ", so no resource pack is offered.");
                return;
            }

            pack = input.readAllBytes();
            sha1 = MessageDigest.getInstance("SHA-1").digest(pack);
            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", this::serve);
            // A daemon thread doesn't keep the Java process alive when the server shuts down.
            executor = Executors.newSingleThreadExecutor(runnable -> {
                final Thread thread = new Thread(runnable, "Money resource pack");
                thread.setDaemon(true);
                return thread;
            });
            server.setExecutor(executor);
            server.start();
            plugin.getLogger().info("Serving the resource pack on port " + port + ".");
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "The resource pack can't be served on port " + port
                    + " (is it in use?), so no resource pack is offered: " + exception.getMessage());
            stop();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Java has no SHA-1", exception);
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    /**
     * @return whether the player loaded the pack, so that they see its icons
     */
    public boolean hasPack(final Player player) {
        return loaded.contains(player.getUniqueId());
    }

    @EventHandler
    public void onLogin(final PlayerLoginEvent loginEvent) {
        joinHosts.put(loginEvent.getPlayer().getUniqueId(), withoutPort(loginEvent.getHostname()));
    }

    @EventHandler
    public void onJoin(final PlayerJoinEvent joinEvent) {
        final Player player = joinEvent.getPlayer();
        final String joinHost = joinHosts.remove(player.getUniqueId());

        if (server == null) return;

        final String address = host.isEmpty() ? joinHost : host;

        if (address == null || address.isEmpty()) {
            plugin.getLogger().warning("No address to offer the resource pack to " + player.getName() + "; set resource-pack.host in config.yml.");
            return;
        }

        // The hash in the address makes clients download a changed pack instead of using a cached one.
        final String url = "http://" + address + ":" + port + PATH + "?v=" + HexFormat.of().formatHex(sha1);
        player.addResourcePack(PACK_ID, url, sha1, prompt.isEmpty() ? null : prompt, required);
    }

    @EventHandler
    public void onStatus(final PlayerResourcePackStatusEvent statusEvent) {
        if (!PACK_ID.equals(statusEvent.getID())) return;

        final UUID player = statusEvent.getPlayer().getUniqueId();

        switch (statusEvent.getStatus()) {
            case SUCCESSFULLY_LOADED -> loaded.add(player);
            case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> loaded.remove(player);
            default -> {
            }
        }
    }

    @EventHandler
    public void onQuit(final PlayerQuitEvent quitEvent) {
        loaded.remove(quitEvent.getPlayer().getUniqueId());
        joinHosts.remove(quitEvent.getPlayer().getUniqueId());
    }

    /**
     * Answers only requests for the pack, with the pack; anything else gets 404.
     */
    private void serve(final HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!exchange.getRequestURI().getPath().equals(PATH) || !exchange.getRequestMethod().equals("GET")) {
                final byte[] notFound = "Not found".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(404, notFound.length);
                exchange.getResponseBody().write(notFound);
                return;
            }

            exchange.getResponseHeaders().set("Content-Type", "application/zip");
            exchange.sendResponseHeaders(200, pack.length);

            try (OutputStream body = exchange.getResponseBody()) {
                body.write(pack);
            }
        }
    }

    /**
     * @param hostname what the client connected to, such as "example.org:25565" or "[::1]:25565"
     * @return the host without the port, with IPv6 addresses kept in brackets
     */
    private static String withoutPort(final String hostname) {
        if (hostname == null) return "";

        // Some clients append data after a NUL character, such as modded clients.
        final int nul = hostname.indexOf('\0');
        final String plain = nul < 0 ? hostname : hostname.substring(0, nul);
        final int colon = plain.lastIndexOf(':');
        final boolean portAfterColon = colon > plain.lastIndexOf(']');
        return portAfterColon ? plain.substring(0, colon) : plain;
    }
}
