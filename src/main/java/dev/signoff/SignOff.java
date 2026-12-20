package dev.signoff;

import dev.signoff.config.SignOffConfig;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SignOff implements ClientModInitializer {
	public static final String MOD_ID = "signoff";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		SignOffConfig.load();
		LOGGER.info("SignOff is active. Client-side idle work will be skipped.");
	}
}
