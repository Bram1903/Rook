/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.bypass;

import ac.rook.api.exemption.RookExemption;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class BypassPermissionsTest {

    private static final EntityScheduler SCHEDULER = (EntityScheduler) Proxy.newProxyInstance(
            EntityScheduler.class.getClassLoader(), new Class<?>[] {EntityScheduler.class}, (_, _, arguments) -> {
                ((Consumer<?>) arguments[1]).accept(null);
                return null;
            });

    private final Set<String> cancelled = new HashSet<>();
    private final ApiSession session = new ApiSession();
    private final BypassPermissions bypass = new BypassPermissions(
            new TestPlugin("Rook").plugin(),
            session.config(),
            new BypassNodes(ApiSession.REGISTRY),
            (_, change) -> session.access().change(change),
            (_, exemption) -> !cancelled.contains(exemption.reason()));
    private final Player player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(), new Class<?>[] {Player.class}, (_, method, _) -> switch (method.getName()) {
                case "getEffectivePermissions" -> this.permissions;
                case "getScheduler" -> SCHEDULER;
                default -> null;
            });

    private Set<PermissionAttachmentInfo> permissions = Set.of();

    @Test
    void aPlayerIsExemptWhileTheSettingIsOnAndThePermissionStands() {
        permissions = Set.of(new PermissionAttachmentInfo(player, "rook.bypass.packet", null, true));
        session.join();

        joined();
        session.tickEnd();
        assertThat(session.sent()).hasSize(1);

        session.config().swap(RookConfig.of(ApiSession.REGISTRY, Map.of("checks.bypass-permissions", "true")));
        joined();
        session.tickEnd();
        assertThat(session.sent()).hasSize(1);
        assertThat(reasons()).containsExactly("rook.bypass.packet");

        permissions = Set.of();
        joined();
        session.tickEnd();
        assertThat(session.sent()).hasSize(2);
    }

    @Test
    void aBypassAnotherPluginCancelsExemptsFromNothing() {
        permissions = Set.of(new PermissionAttachmentInfo(player, "rook.bypass.packet", null, true));
        session.config().swap(RookConfig.of(ApiSession.REGISTRY, Map.of("checks.bypass-permissions", "true")));
        cancelled.add("rook.bypass.packet");
        session.join();

        joined();
        session.tickEnd();

        assertThat(session.sent()).hasSize(1);
    }

    @Test
    void anotherWorldOnFoliaMayGrantOthers() {
        session.config().swap(RookConfig.of(ApiSession.REGISTRY, Map.of("checks.bypass-permissions", "true")));
        session.join();
        joined();
        permissions = Set.of(new PermissionAttachmentInfo(player, "rook.bypass.packet", null, true));

        new FoliaWorldChanges(bypass).onAdded(new EntityAddToWorldEvent(player, null));
        session.tickEnd();

        assertThat(reasons()).containsExactly("rook.bypass.packet");
    }

    private void joined() {
        bypass.onJoin(new PlayerJoinEvent(player, (net.kyori.adventure.text.Component) null));
    }

    private List<String> reasons() {
        return session.api().users().online().stream()
                .flatMap(user -> user.exemptions().active().stream())
                .map(RookExemption::reason)
                .toList();
    }
}
