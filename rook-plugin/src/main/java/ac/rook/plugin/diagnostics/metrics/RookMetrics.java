/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.metrics;

import org.bstats.bukkit.Metrics;
import org.bstats.charts.AdvancedPie;
import org.bstats.charts.DrilldownPie;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.Plugin;

public final class RookMetrics {

    private static final int PLUGIN_ID = 34439;

    private final Metrics metrics;

    private RookMetrics(Metrics metrics) {
        this.metrics = metrics;
    }

    // bStats sends nothing where enabled is false in its config.yml
    public static RookMetrics start(Plugin plugin, MetricValues values) {
        Metrics metrics = new Metrics(plugin, PLUGIN_ID);
        metrics.addCustomChart(new DrilldownPie("installation", values::installation));
        // bStats' own version chart shows the loader's where the loader runs Rook
        metrics.addCustomChart(new DrilldownPie("rook_build", values::build));
        metrics.addCustomChart(new SimplePie("enforcement", values::enforcement));
        metrics.addCustomChart(new SimplePie("simulation_engine", values::simulation));
        metrics.addCustomChart(new DrilldownPie("checks", values::checks));
        metrics.addCustomChart(new AdvancedPie("client_release", values::clientReleases));
        metrics.addCustomChart(new AdvancedPie("client_brand", values::clientBrands));
        return new RookMetrics(metrics);
    }

    public void stop() {
        metrics.shutdown();
    }
}
