package dc.marcin0816.motdX.util;

import dc.marcin0816.chatInfoCommand.Main;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateChecker {

    private static final Pattern TAG_PATTERN = Pattern.compile("\"tag_name\":\\s*\"([^\"]+)\"");

    private final Main plugin;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public UpdateChecker(Main plugin) {
        this.plugin = plugin;
    }

    private static boolean isNewer(String remote, String local) {
        String[] r = remote.replaceFirst("^v", "").split("\\.");
        String[] l = local.replaceFirst("^v", "").split("\\.");
        for (int i = 0; i < Math.max(r.length, l.length); i++) {
            int rv = i < r.length && r[i].matches("\\d+") ? Integer.parseInt(r[i]) : 0;
            int lv = i < l.length && l[i].matches("\\d+") ? Integer.parseInt(l[i]) : 0;
            if (rv != lv) return rv > lv;
        }
        return false;
    }

    public void check() {
        String owner = plugin.getMotdConfig().getString("update-checker.github-owner", "");
        String repo = plugin.getMotdConfig().getString("update-checker.github-repo", "");
        if (owner.isEmpty() || repo.isEmpty()) return;

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                var request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.github.com/repos/" + owner + "/" + repo + "/releases"))
                        .header("Accept", "application/vnd.github+json")
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

                var response = http.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    plugin.getLogger().warning("Update check failed — GitHub API returned: " + response.statusCode());
                    return;
                }

                Matcher matcher = TAG_PATTERN.matcher(response.body());
                if (!matcher.find()) {
                    plugin.getLogger().info("No releases found on GitHub.");
                    return;
                }

                String latest = matcher.group(1).replaceFirst("^v", "");
                String current = plugin.getPluginMeta().getVersion();

                if (isNewer(latest, current)) {
                    plugin.getLogger().info("================================================");
                    plugin.getLogger().info("  New version available: " + latest);
                    plugin.getLogger().info("  Current version: " + current);
                    plugin.getLogger().info("  https://github.com/" + owner + "/" + repo + "/releases/latest");
                    plugin.getLogger().info("================================================");
                } else {
                    plugin.getLogger().info("Plugin is up to date: " + current);
                }
            } catch (IOException | InterruptedException e) {
                plugin.getLogger().warning("Update check failed: " + e.getMessage());
            }
        });
    }
}
