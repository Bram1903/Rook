/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.plugin.player.bypass.BypassPermissions;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import org.jspecify.annotations.Nullable;

final class LuckPermsIntegration implements Integration {

    private final BypassPermissions permissions;
    private @Nullable EventSubscription<UserDataRecalculateEvent> subscription;

    public LuckPermsIntegration(BypassPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public void start() {
        subscription = LuckPermsProvider.get()
                .getEventBus()
                .subscribe(
                        UserDataRecalculateEvent.class,
                        event -> permissions.refresh(event.getUser().getUniqueId()));
    }

    @Override
    public void stop() {
        if (subscription != null) {
            subscription.close();
            subscription = null;
        }
    }
}
