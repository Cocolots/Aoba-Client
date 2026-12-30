package net.aoba.module.modules.misc;

import net.aoba.utils.discord.RPCManager;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DiscordRPCModuleTest {
    @Test
    void incompatibleLibraryDoesNotCrashOnEnableOrRetry() {
        var module = new DiscordRPCModule() {
            int attempts;

            @Override
            RPCManager createManager() {
                if (++attempts == 1) throw new UnsatisfiedLinkError("incompatible architecture");
                throw new NoClassDefFoundError("failed native initialization");
            }
        };

        module.state.setValue(true);
        assertThat(module.state.getValue()).isFalse();
        module.state.setValue(true);
        assertThat(module.state.getValue()).isFalse();
        assertThat(module.attempts).isEqualTo(2);
    }
}
