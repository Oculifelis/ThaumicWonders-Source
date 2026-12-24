package com.thaumicwonders.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only setup: each content group keeps its own client class, loaded only while the group is on. */
public final class TWClient {
    private TWClient() {
    }

    public static void init(IEventBus modBus) {
        if (com.thaumicwonders.TWConfig.Group.ALCHEMY.on()) {
            com.thaumicwonders.alchemy.client.AlchemyClient.init(modBus);
        }
        if (com.thaumicwonders.TWConfig.Group.DEVICES.on()) {
            com.thaumicwonders.devices.client.DevicesClient.init(modBus);
        }
        if (com.thaumicwonders.TWConfig.Group.PRIMORDIAL.on()) {
            com.thaumicwonders.primordial.client.PrimordialClient.init(modBus);
        }
        if (com.thaumicwonders.TWConfig.Group.GEAR.on()) {
            com.thaumicwonders.gear.client.GearClient.init(modBus);
        }
        if (com.thaumicwonders.TWConfig.Group.ELDRITCH.on()) {
            com.thaumicwonders.eldritch.client.EldritchClient.init(modBus);
        }
        TWItemProperties.init(modBus);
    }
}
