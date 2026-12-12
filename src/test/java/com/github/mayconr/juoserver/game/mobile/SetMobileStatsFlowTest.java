package com.github.mayconr.juoserver.game.mobile;

import com.github.mayconr.juoserver.game.GamePlaySettings;
import com.github.mayconr.juoserver.game.GamePlaySettings.Player;
import com.github.mayconr.juoserver.game.GamePlaySettings.Player.Limits;
import com.github.mayconr.juoserver.game.mobile.flow.setattribute.SetAttributeContext;
import com.github.mayconr.juoserver.game.mobile.flow.setattribute.SetAttributeFlowDefinition;
import com.github.mayconr.juoserver.game.mobile.flow.setvitals.SetVitalsContext;
import com.github.mayconr.juoserver.game.mobile.flow.setvitals.SetVitalsFlowDefinition;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOMobileData;
import com.github.mayconr.juoserver.game.model.UONpc;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.event.MobileVitalsSet;
import com.github.mayconr.juoserver.game.ui.UIModule;
import com.github.mayconr.juoserver.game.world.context.DefaultFlowFacade;
import com.github.mayconr.juoserver.game.world.context.DefaultFlowRegistry;
import com.github.mayconr.juoserver.game.world.context.DefaultModuleContext;
import com.github.mayconr.juoserver.infrastructure.eventbus.EventBus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SetMobileStatsFlowTest {
    @ParameterizedTest
    @CsvSource({
            "HITPOINTS, true, true, 200, 160, 120, 120", "STAMINA, true, true, 200, 160, 85, 85",
            "MANA, true, true, 200, 160, 95, 95", "MANA, true, true, 50, 60, 50, 50",
            "MANA, true, true, 50, -5, 50, 0", "MANA, true, true, -5, 50, 0, 0",
            "HITPOINTS, true, false, 200, 160, 100, 100", "STAMINA, true, false, 200, 160, 100, 100",
            "MANA, true, false, 200, 160, 100, 100",
            "HITPOINTS, false, false, 200, 160, 200, 160",
            "STAMINA, false, true, 200, 160, 200, 160", "MANA, false, true, 200, 250, 200, 200"
    })
    void clampsVitalsBeforeApplyingAndPublishing(
            VitalType type, boolean player, boolean customLimits, int requestedMax, int requestedValue,
            int max, int value) {
        var settings = new GamePlaySettings();
        if (customLimits) {
            settings = settings.withPlayer(new Player(new Limits(null, null, null, 120, 85, 95, null, null, null, null)));
        }
        var events = mock(EventBus.class);
        var registry = new DefaultFlowRegistry();
        registry.register("set-vitals", SetVitalsFlowDefinition.build(events), SetVitalsContext.class);
        var module = new MobileModuleImpl(null, events, null, settings);
        module.initialize(new DefaultModuleContext(new DefaultFlowFacade(registry)));
        var data = new UOMobileData();
        UOMobile mobile = player ? new UOPlayer(data) : new UONpc(data);

        module.setVitals(mobile, type, requestedMax, requestedValue);

        switch (type) {
            case HITPOINTS -> {
                assertEquals(max, mobile.getMaxHitpoints());
                assertEquals(value, mobile.getHitpoints());
            }
            case STAMINA -> {
                assertEquals(max, mobile.getMaxStamina());
                assertEquals(value, mobile.getStamina());
            }
            case MANA -> {
                assertEquals(max, mobile.getMaxMana());
                assertEquals(value, mobile.getMana());
            }
        }
        verify(events).publish(new MobileVitalsSet(mobile, type, max, value));
    }

    @ParameterizedTest
    @CsvSource({
            "STR, true, 75, 75", "DEX, true, 75, 75", "INT, true, 75, 75",
            "STR, true, 120, 75", "DEX, true, 120, 85", "INT, true, 120, 95",
            "STR, false, 120, 120", "DEX, false, 120, 120", "INT, false, 120, 120"
    })
    void setsAttributeBeforeNotifyingPlayer(MobileAttribute attribute, boolean player, int requested, int expected) {
        var data = new UOMobileData();
        data.setSerialId(42);
        data.setStrength(10);
        data.setDexterity(20);
        data.setIntelligence(30);
        UOMobile mobile = player ? new UOPlayer(data) : new UONpc(data);
        var ui = mock(UIModule.class);
        var registry = new DefaultFlowRegistry();
        registry.register("set-attribute", SetAttributeFlowDefinition.build(ui), SetAttributeContext.class);
        var defaults = new GamePlaySettings();
        var settings = defaults.withPlayer(new Player(new Limits(75, 85, 95, null, null, null, null, null, null, null)));
        var module = new MobileModuleImpl(null, null, null, settings);
        module.initialize(new DefaultModuleContext(new DefaultFlowFacade(registry)));
        if (player) {
            doAnswer(invocation -> {
                assertStats(mobile, attribute, expected);
                assertEquals(attribute == MobileAttribute.STR ? 65 : 26, module.calculateMaxWeight(mobile));
                return null;
            }).when(ui).sendStatusGump((UOPlayer) mobile, 42);
        }

        module.setAttribute(mobile, attribute, requested);

        assertStats(mobile, attribute, expected);
        if (player) verify(ui).sendStatusGump((UOPlayer) mobile, 42);
        else verifyNoInteractions(ui);
    }

    private void assertStats(UOMobile mobile, MobileAttribute attribute, int expected) {
        assertEquals(attribute == MobileAttribute.STR ? expected : 10, mobile.getStrength());
        assertEquals(attribute == MobileAttribute.DEX ? expected : 20, mobile.getDexterity());
        assertEquals(attribute == MobileAttribute.INT ? expected : 30, mobile.getIntelligence());
    }
}
