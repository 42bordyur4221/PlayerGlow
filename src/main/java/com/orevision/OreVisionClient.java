
            "key.orevision.open_menu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_HOME,
            "key.categories.orevision"
        );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_MENU);
    }

    @EventBusSubscriber(
        modid = OreVision.MOD_ID,
        value = Dist.CLIENT
    )
    public static class ClientEvents {

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (OPEN_MENU.consumeClick()) {
                Minecraft.getInstance().player.displayClientMessage(
                    Component.literal("OreVision: меню скоро появится!"),
                    true
                );
            }
        }
    }
}
