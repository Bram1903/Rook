/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.metrics;

import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.ApiSession;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MetricValuesTest {

    private final ApiSession session = new ApiSession();
    private final MetricValues values = new MetricValues(
            new Installation("RookLoader", "1.0.0"),
            ApiSession.REGISTRY,
            session.config(),
            session.api().users());

    @Test
    void areOfTheConfigAndTheReleasesOnline() {
        session.join();

        assertThat(values.enforcement()).isEqualTo("Mitigates and punishes");
        assertThat(values.simulation()).isEqualTo("Strict");
        assertThat(values.checks()).containsExactly(Map.entry("Mitigates and punishes", Map.of("Cheat", 1)));
        assertThat(values.clientReleases())
                .containsExactly(Map.entry(session.user().clientVersion().name(), 1));

        session.config()
                .swap(RookConfig.of(
                        ApiSession.REGISTRY, Map.of("checks.mitigate", "false", "checks.cheat.enabled", "false")));

        assertThat(values.enforcement()).isEqualTo("Alerts only");
        assertThat(values.checks()).containsExactly(Map.entry("Disabled", Map.of("Cheat", 1)));
    }

    @Test
    void aCheckMitigatesOnlyWhereTheServerDoes() {
        session.config().swap(RookConfig.of(ApiSession.REGISTRY, Map.of("checks.cheat.mitigate", "false")));
        assertThat(values.enforcement()).isEqualTo("Mitigates only");
        assertThat(values.checks()).containsExactly(Map.entry("Alerts only", Map.of("Cheat", 1)));

        session.config().swap(RookConfig.of(ApiSession.REGISTRY, Map.of("checks.mitigate", "false")));
        assertThat(values.checks()).containsExactly(Map.entry("Alerts only", Map.of("Cheat", 1)));
    }

    @Test
    void nameTheVersionOfTheLoaderApartFromRooks() {
        assertThat(values.installation()).containsExactly(Map.entry("RookLoader", Map.of("1.0.0", 1)));
    }

    @Test
    void groupBuildsByTheLineTheyAreOf() {
        assertThat(MetricValues.build("1.0.412", false)).isEqualTo(Map.of("1.0", Map.of("1.0.412", 1)));
        assertThat(MetricValues.build("1.0.412-dev", true)).isEqualTo(Map.of("Development", Map.of("1.0.412-dev", 1)));
    }

    @Test
    void nameOnlyAKnownBrand() {
        session.join();
        assertThat(values.clientBrands()).isEmpty();

        session.sendBrand("lunarclient:2055f09/canary,fabric");
        assertThat(values.clientBrands()).containsExactly(Map.entry("Lunar Client", 1));

        session.sendBrand("Steve's client");
        assertThat(values.clientBrands()).containsExactly(Map.entry("Other", 1));
    }
}
