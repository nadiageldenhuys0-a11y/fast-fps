package com.example.fastfps;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class FastFpsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(PerformanceScaler::onClientTick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(PerformanceScaler::restore);
		ClientTickEvents.END_CLIENT_TICK.register(LagSpikeDetective::onClientTick);
		ClientTickEvents.END_CLIENT_TICK.register(ItemPiles::onClientTick);
	}
}
