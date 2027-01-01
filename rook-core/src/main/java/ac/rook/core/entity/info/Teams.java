/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.info;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;
import ac.rook.protocol.world.scores.team.CollisionRule;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Teams {

    private final Transactions transactions;
    private final Entities entities;
    private final String player;
    private final Map<String, Team> teams = new HashMap<>();
    private final Map<String, Team> teamsByMember = new HashMap<>();
    private final SplitState<Boolean> neverPushed;
    private int limited;

    public Teams(Transactions transactions, Entities entities, String player) {
        this.transactions = transactions;
        this.entities = entities;
        this.player = player;
        this.neverPushed = transactions.splitState(false);
    }

    public TriState neverPushed() {
        return neverPushed.is(true);
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            teams.clear();
            teamsByMember.clear();
            limited = 0;
            update();
        }
    }

    // ClientPacketListener.handleSetPlayerTeamPacket
    public void setPlayerTeam(SetPlayerTeam packet, AfterContext context) {
        if (context.cancelled() || packet.action() == null) {
            return;
        }
        int limitedBefore = limited;
        boolean changed = apply(packet, packet.action());
        if (changed && (limited > 0 || limitedBefore > 0)) {
            update();
        }
    }

    private boolean apply(SetPlayerTeam packet, SetPlayerTeam.Action action) {
        Team team = action == SetPlayerTeam.Action.ADD
                ? teams.computeIfAbsent(packet.name(), _ -> new Team())
                : teams.get(packet.name());
        if (team == null) {
            return false;
        }
        return switch (action) {
            case ADD -> updateRule(team, packet.collisionRule()) | join(team, packet.players());
            case CHANGE -> updateRule(team, packet.collisionRule());
            case JOIN -> join(team, packet.players());
            case LEAVE -> leave(team, packet.players());
            case REMOVE -> remove(packet.name(), team);
        };
    }

    private boolean updateRule(Team team, @Nullable CollisionRule rule) {
        if (rule == null || rule == team.rule) {
            return false;
        }
        limited += (rule == CollisionRule.ALWAYS ? 0 : 1) - (team.rule == CollisionRule.ALWAYS ? 0 : 1);
        team.rule = rule;
        return true;
    }

    private boolean join(Team team, @Nullable List<String> members) {
        boolean changed = false;
        for (String member : members == null ? List.<String>of() : members) {
            changed |= teamsByMember.put(member, team) != team;
        }
        return changed;
    }

    private boolean leave(Team team, @Nullable List<String> members) {
        boolean changed = false;
        for (String member : members == null ? List.<String>of() : members) {
            changed |= teamsByMember.remove(member, team);
        }
        return changed;
    }

    private boolean remove(String name, Team team) {
        teams.remove(name);
        limited -= team.rule == CollisionRule.ALWAYS ? 0 : 1;
        return teamsByMember.values().removeIf(each -> each == team);
    }

    public void added(TrackedEntity entity) {
        if (limited > 0) {
            entity.pushesPlayer(pushes(teamsByMember.get(entity.scoreboardName())), transactions);
        }
    }

    private void update() {
        Team own = teamsByMember.get(player);
        boolean never = own != null && own.rule == CollisionRule.NEVER;
        if (never != neverPushed.newest()) {
            neverPushed.set(never);
        }
        if (!never) {
            entities.forEach(
                    entity -> entity.pushesPlayer(pushes(teamsByMember.get(entity.scoreboardName())), transactions));
        }
    }

    // EntitySelector.pushableBy
    private boolean pushes(@Nullable Team team) {
        Team own = teamsByMember.get(player);
        CollisionRule rule = team == null ? CollisionRule.ALWAYS : team.rule;
        CollisionRule ownRule = own == null ? CollisionRule.ALWAYS : own.rule;
        if (rule == CollisionRule.NEVER || ownRule == CollisionRule.NEVER) {
            return false;
        }
        CollisionRule limiting =
                team != null && team == own ? CollisionRule.PUSH_OWN_TEAM : CollisionRule.PUSH_OTHER_TEAMS;
        return rule != limiting && ownRule != limiting;
    }

    private static final class Team {

        private CollisionRule rule = CollisionRule.ALWAYS;
    }
}
