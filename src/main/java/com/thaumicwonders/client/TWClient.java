package com.thaumicwonders.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

/** Client-only setup: each content group keeps its own client class, loaded only while the group is on. */
public final class TWClient {
    private TWClient() {
    }

    public static void init(IEventBus modBus) {
        // The Bow of Bone's pull property is registered whatever the gear switch says, so its item model (always in the
        // assets) still parses with the group off. It only reads a stack that is being drawn, so it never runs then.
        modBus.addListener(TWClient::itemProperties);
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
    }

    private static void itemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(com.thaumicwonders.ThaumicWonders.id("pull"), com.thaumicwonders.gear.client.BowPullProperty.CODEC);
    }
}
