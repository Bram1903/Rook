/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api;

import ac.rook.api.check.RookCheckCategory;
import ac.rook.api.exemption.RookExemptionEndReason;
import ac.rook.api.exemption.RookExemptionType;
import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import ac.rook.api.mitigation.RookMitigationEndReason;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.recording.RookRecordingLabel;
import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.punishment.PunishmentTypes;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MirroredNamesTest {

    @Test
    void everyConstantOfRookCoreHasItsConstantInTheApi() {
        assertThat(names(RookCheckCategory.values()))
                .containsExactlyInAnyOrderElementsOf(names(CheckCategory.values()));
        assertThat(RookExemptionType.values()).hasSameSizeAs(Exempt.values());
        assertThat(names(RookLimit.values())).containsExactlyInAnyOrderElementsOf(names(Limit.values()));
        assertThat(Stream.of(PunishmentType.values()).map(PunishmentTypes::of))
                .containsExactlyInAnyOrder(RookPunishmentType.values());
        assertThat(names(RookMitigationType.values()))
                .containsExactlyInAnyOrderElementsOf(names(MitigationType.values()));
        assertThat(names(RookMitigationEndReason.values()))
                .containsExactlyInAnyOrderElementsOf(names(Ending.Reason.values()));
        assertThat(names(RookMitigationEndReason.values())).containsAll(names(RookExemptionEndReason.values()));
        assertThat(names(RookRecordingSaveReason.values()))
                .containsExactlyInAnyOrderElementsOf(names(SaveReason.values()));
        assertThat(names(RookRecordingLabel.values()))
                .containsExactlyInAnyOrderElementsOf(names(RecordingLabel.values()));
        assertThat(names(RookLimitAction.values())).containsExactlyInAnyOrderElementsOf(names(LimitAction.values()));
    }

    private static List<String> names(Enum<?>[] constants) {
        return Arrays.stream(constants).map(Enum::name).toList();
    }
}
