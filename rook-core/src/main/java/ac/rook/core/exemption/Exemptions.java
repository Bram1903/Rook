/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.exemption;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;
import ac.rook.core.request.Requests;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Exemptions {

    private final RookPlayer player;
    private final ViolationListener listener;
    private final Requests<Exemption> requests = new Requests<>();

    public Exemptions(RookPlayer player, ViolationListener listener) {
        this.player = player;
        this.listener = listener;
    }

    public boolean covers(CheckInfo check, Exempt kind, long nanos) {
        List<Exemption> all = requests.all();
        if (all.isEmpty()) {
            return false;
        }
        for (Exemption exemption : all) {
            if (exemption.active(nanos) && exemption.covers(check, kind)) {
                return true;
            }
        }
        return false;
    }

    public boolean covers(Limit limit, long nanos) {
        List<Exemption> all = requests.all();
        for (int index = 0; index < all.size(); index++) {
            Exemption exemption = all.get(index);
            if (exemption.active(nanos) && exemption.covers(limit)) {
                return true;
            }
        }
        return false;
    }

    public boolean preventsMitigation(CheckInfo check, boolean lasting, long nanos) {
        return covers(check, Exempt.CHECK, nanos)
                || covers(check, Exempt.MITIGATION, nanos)
                || (lasting && covers(check, Exempt.LASTING_MITIGATION, nanos));
    }

    public boolean coversEveryCheck(Exempt kind, long nanos) {
        for (Exemption exemption : requests.all()) {
            if (exemption.active(nanos)
                    && exemption.from().contains(kind)
                    && exemption.scope().equals(ExemptionScope.EVERY_CHECK)) {
                return true;
            }
        }
        return false;
    }

    public int coveredBits(List<CheckInfo> checks, Exempt kind, long nanos) {
        if (requests.all().isEmpty()) {
            return 0;
        }
        int covered = 0;
        for (int index = 0; index < checks.size(); index++) {
            if (covers(checks.get(index), kind, nanos)) {
                covered |= 1 << index;
            }
        }
        return covered;
    }

    public List<Exemption> active(long nanos) {
        return requests.active(nanos);
    }

    public @Nullable Exemption byId(int id) {
        return requests.byId(id);
    }

    public void start(Exemption exemption, long nanos) {
        endExpired(nanos);
        requests.start(exemption, nanos);
        player.recording().event(Exemption.START, exemption, nanos);
    }

    public void end(Exemption exemption, Ending end, long nanos) {
        if (exemption.active(nanos)) {
            endExpired(nanos);
            over(exemption, end, nanos);
            player.recording().event(Exemption.END, exemption, nanos);
        }
    }

    public void serverTickStart(long nanos) {
        endExpired(nanos);
    }

    public void quit(long nanos) {
        endExpired(nanos);
        requests.all().forEach(exemption -> over(exemption, Ending.QUIT, nanos));
    }

    private void endExpired(long nanos) {
        List<Exemption> all = requests.all();
        for (int index = 0; index < all.size(); index++) {
            Exemption exemption = all.get(index);
            if (!exemption.active(nanos)) {
                over(exemption, Ending.EXPIRED, nanos);
            }
        }
    }

    private void over(Exemption exemption, Ending end, long nanos) {
        if (!exemption.ended()) {
            requests.end(exemption, nanos);
            listener.exemptionEnded(player, exemption, end);
        }
    }
}
