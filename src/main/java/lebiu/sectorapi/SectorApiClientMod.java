package lebiu.sectorapi;

import lebiu.sectorapi.client.ClientSectorManager;
import lebiu.sectorapi.client.SelectionRenderer;
import lebiu.sectorapi.net.SectorDebugPayload;
import lebiu.sectorapi.net.SectorRemovePayload;
import lebiu.sectorapi.net.SectorSyncPayload;
import lebiu.sectorapi.net.SectorSyncRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public class SectorApiClientMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("sectorapi-client");

    @Override
    public void onInitializeClient() {
        LOGGER.info("Iniciando cliente de Sector API...");
        ClientSectorManager.getInstance().initialize();
        SelectionRenderer.register();

        ClientPlayNetworking.registerGlobalReceiver(SectorSyncPayload.ID, (payload, context) ->
                context.client().execute(() ->
                        ClientSectorManager.getInstance().handleSectorSync(
                                payload.id(),
                                payload.worldKey(),
                                payload.pos1(),
                                payload.pos2(),
                                payload.flags()
                        )
                )
        );

        ClientPlayNetworking.registerGlobalReceiver(SectorRemovePayload.ID, (payload, context) ->
                context.client().execute(() ->
                        ClientSectorManager.getInstance().handleSectorRemove(payload.id())
                )
        );

        ClientPlayNetworking.registerGlobalReceiver(SectorDebugPayload.ID, (payload, context) ->
                context.client().execute(() ->
                        ClientSectorManager.getInstance().setDebugEnabled(payload.enabled())
                )
        );

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                client.execute(() -> {
                    if (ClientPlayNetworking.canSend(SectorSyncRequestPayload.ID)) {
                        ClientPlayNetworking.send(new SectorSyncRequestPayload());
                    }
                })
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> ClientSectorManager.getInstance().clear())
        );
    }
}