package dev.signoff;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ClientOnlyTest {
	private static JsonObject readJson(final String path) throws Exception {
		try (InputStream stream = ClientOnlyTest.class.getResourceAsStream(path)) {
			assertNotNull(stream, "Missing resource: " + path);
			return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	@Test
	void modMetadataHasNoServerEntrypoint() throws Exception {
		JsonObject metadata = readJson("/fabric.mod.json");
		assertEquals("client", metadata.get("environment").getAsString());
		JsonObject entrypoints = metadata.getAsJsonObject("entrypoints");
		assertFalse(entrypoints.has("main"), "The mod must not have a common entrypoint");
		assertFalse(entrypoints.has("server"), "The mod must not have a server entrypoint");
		assertTrue(entrypoints.has("client"), "The mod must have a client entrypoint");
	}

	@Test
	void mixinConfigHasOnlyClientMixins() throws Exception {
		JsonObject mixins = readJson("/signoff.mixins.json");
		assertFalse(mixins.has("mixins"), "The mod must not have common mixins");
		assertFalse(mixins.has("server"), "The mod must not have server mixins");
		assertTrue(mixins.has("client"), "The mod must have client mixins");
		JsonArray clientMixins = mixins.getAsJsonArray("client");
		assertTrue(clientMixins.size() > 0, "The client mixin list must not be empty");
	}
}
