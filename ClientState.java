package com.quickmine.client;

import com.quickmine.Settings;
import com.quickmine.SettingsPayload;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The player's current settings on the client. Sent to the server on join and whenever the menu closes. */
public final class ClientState {
    public static final Settings SETTINGS = new Settings();

    private ClientState() {
    }

    public static void sync() {
        ClientPacketDistributor.sendToServer(SettingsPayload.of(SETTINGS));
    }
}
