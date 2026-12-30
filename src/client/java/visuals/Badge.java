package visuals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class Badge {
    private static final String LIST = "https://raw.githubusercontent.com/d6310277-svg/VISIALS/main/users.txt";
    private static volatile Set<String> users = Set.of();

    // downloads the nickname list at start and then every 5 minutes
    static void start() {
        Thread thread = new Thread(() -> {
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            while (true) {
                try {
                    HttpRequest request = HttpRequest.newBuilder(URI.create(LIST)).timeout(Duration.ofSeconds(10)).build();
                    HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                    if (response.statusCode() == 200)
                        users = response.body().lines().map(s -> s.trim().toLowerCase())
                                .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
                } catch (Exception ignored) {
                }
                try {
                    Thread.sleep(300_000);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "rotx-users");
        thread.setDaemon(true);
        thread.start();
    }

    public static Component add(String name, Component original) {
        boolean me = name.equalsIgnoreCase(Minecraft.getInstance().getUser().getName());
        if (!me && !users.contains(name.toLowerCase())) return original;
        return Component.empty()
                .append(Component.literal("RV ").withColor(Visuals.accent() & 0xFFFFFF))
                .append(original);
    }
}
