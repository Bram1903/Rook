/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.StorageAlertText;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.upload.UploadListener;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

// to the console and to staff, once for each time the storage stops working
public final class StorageAlertSender implements UploadListener {

    private static final String PERMISSION = "rook.alerts.storage";

    private final ConfigHolder config;
    private final Supplier<Collection<? extends Player>> online;

    public StorageAlertSender(ConfigHolder config, Supplier<Collection<? extends Player>> online) {
        this.config = config;
        this.online = online;
    }

    @Override
    public void failing(StorageFailure failure, String cause) {
        StorageAlertText text = text();
        Message message = switch (failure) {
            case UNREACHABLE, NOT_ACCEPTED -> text.unreachable();
            case FULL -> text.full();
            case DENIED -> text.denied();
        };
        RookLogger.LOG.warn(
                "Failed to store recordings, they will stay on this server until the storage works: {}", cause);
        send(Placeholders.message(message, "cause", cause));
    }

    @Override
    public void working() {
        RookLogger.LOG.info("The recording storage works again");
        send(Placeholders.message(text().working()));
    }

    private void send(Component message) {
        for (Player player : List.copyOf(online.get())) {
            if (player.hasPermission(PERMISSION)) {
                player.sendMessage(message);
            }
        }
    }

    private StorageAlertText text() {
        return config.current().messages().alert().storage();
    }
}
