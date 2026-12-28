package com.harbourmaster.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.harbourmaster.ApiStub;
import com.harbourmaster.model.Port;
import com.harbourmaster.model.RouteLeg;
import com.harbourmaster.model.TravelMethod;
import com.harbourmaster.model.TravelStep;
import java.util.List;
import net.runelite.api.MenuEntry;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class CharterMenuSwapperTest {
    private static MenuEntry entry(String option) {
        return entry(option, "Trader Crewmember", false);
    }

    private static MenuEntry entry(String option, String target, boolean deprioritized) {
        return ApiStub.of(MenuEntry.class, (method, arguments) -> {
            switch (method) {
                case "getOption":
                    return option;
                case "getTarget":
                    return target;
                case "isDeprioritized":
                    return deprioritized;
                default:
                    throw new AssertionError(method);
            }
        });
    }

    @Test
    public void onlyCharterStepsExposeACharterDestination() {
        for (TravelMethod charter : CharterRoutes.getMethods()) {
            RouteLeg leg = charter.leg(charter.origin, charter.destination);
            assertEquals(charter.destination, leg.nextCharterDestination());
        }
        RouteLeg sail = new RouteLeg(Port.PORT_SARIM, Port.ALDARIN, 10, List.of());
        assertNull(sail.nextCharterDestination());
    }

    @Test
    public void matchesTraderCrewmemberWithTags() {
        assertTrue(CharterMenuSwapper.isTraderCrewmember("<col=ffff00>Trader Crewmember</col>"));
        assertTrue(CharterMenuSwapper.isTraderCrewmember("Trader Crewmember"));
        assertFalse(CharterMenuSwapper.isTraderCrewmember("Port Master"));
        assertFalse(CharterMenuSwapper.isTraderCrewmember(null));
    }

    @Test
    public void prioritizesMatchingHyphenatedCharterToDestinationOverGenericCharter() {
        MenuEntry direct = entry("Charter-to Prifddinas");
        MenuEntry[] entries = {direct, entry("Charter"), entry("Talk-to")};
        assertTrue(CharterMenuSwapper.promoteCharter(entries, Port.PRIFDDINAS));
        assertSame(direct, entries[2]);
    }

    @Test
    public void prioritizesMatchingCharterToDestinationOverGenericCharter() {
        MenuEntry direct = entry("Charter to Aldarin");
        MenuEntry[] entries = {entry("Charter"), direct, entry("Talk-to")};
        assertTrue(CharterMenuSwapper.promoteCharter(entries, Port.ALDARIN));
        assertSame(direct, entries[2]);
    }

    @Test
    public void fallsBackToGenericCharterWhenDirectOptionDoesNotMatchStep() {
        MenuEntry charter = entry("Charter");
        MenuEntry[] entries = {charter, entry("Charter-to Brimhaven"), entry("Talk-to")};
        assertTrue(CharterMenuSwapper.promoteCharter(entries, Port.ALDARIN));
        assertSame(charter, entries[2]);
    }

    @Test
    public void skipsDeprioritizedEntries() {
        MenuEntry direct = entry("Charter-to Prifddinas", "Trader Crewmember", true);
        MenuEntry walk = entry("Walk here", "", false);
        MenuEntry charter = entry("Charter");
        MenuEntry[] entries = {charter, direct, walk};
        assertTrue(CharterMenuSwapper.promoteCharter(entries, Port.PRIFDDINAS));
        assertSame(charter, entries[2]);

        MenuEntry[] ignored = {entry("Charter", "Trader Crewmember", true), direct, walk};
        assertFalse(CharterMenuSwapper.promoteCharter(ignored, Port.PRIFDDINAS));
        assertSame(walk, ignored[2]);
    }

    @Test
    public void matchesPandemoniumWithOrWithoutLeadingThe() {
        assertTrue(CharterMenuSwapper.matchesCharterDestination("Charter-to Pandemonium", Port.PANDEMONIUM));
        assertTrue(CharterMenuSwapper.matchesCharterDestination("Charter-to The Pandemonium", Port.PANDEMONIUM));
        assertTrue(CharterMenuSwapper.matchesCharterDestination("Charter to Pandemonium", Port.PANDEMONIUM));
        assertTrue(CharterMenuSwapper.matchesCharterDestination("Charter to The Pandemonium", Port.PANDEMONIUM));
    }

    @Test
    public void ignoresNonTraderCrewmemberEntries() {
        MenuEntry[] entries = {
            entry("Charter-to Aldarin", "Shopkeeper", false), entry("Charter", "Shopkeeper", false), entry("Talk-to")
        };
        assertFalse(CharterMenuSwapper.promoteCharter(entries, Port.ALDARIN));
    }

    @Test
    public void promotesSelectedEntryToLastSlotPreservingOrder() {
        MenuEntry charter = entry("Charter");
        MenuEntry direct = entry("Charter-to Aldarin");
        MenuEntry trade = entry("Trade");
        MenuEntry talk = entry("Talk-to");
        MenuEntry[] entries = {charter, direct, trade, talk};
        assertTrue(CharterMenuSwapper.promoteCharter(entries, Port.ALDARIN));
        assertArrayEquals(new MenuEntry[] {charter, trade, talk, direct}, entries);
    }

    @Test
    public void matchesCharterMapAndListWidgetLabels() {
        assertTrue(CharterMenuSwapper.matchesCharterWidgetText("1: Brimhaven", Port.BRIMHAVEN));
        assertTrue(CharterMenuSwapper.matchesCharterWidgetText(
                "<col=ff9040>D: Civitas illa Fortis</col>", Port.CIVITAS_ILLA_FORTIS));
        assertTrue(CharterMenuSwapper.matchesCharterWidgetText("Charter to Land's End", Port.LANDS_END));
        assertTrue(CharterMenuSwapper.matchesCharterWidgetText("The Pandemonium", Port.PANDEMONIUM));
        assertTrue(CharterMenuSwapper.matchesCharterWidgetText("Pandemonium", Port.PANDEMONIUM));
        assertFalse(CharterMenuSwapper.matchesCharterWidgetText("2: Catherby", Port.BRIMHAVEN));
    }

    @Test
    public void routeLegNextStepSkipsSinglePointSailPrefix() {
        TravelStep trivialSail =
                new TravelStep(TravelStep.Kind.SAIL, "Sail", 0, List.of(new WorldPoint(3000, 3000, 0)));
        TravelStep charter =
                new TravelStep(TravelStep.Kind.CHARTER, "Charter", 10, List.of(), Port.CIVITAS_ILLA_FORTIS);
        RouteLeg leg =
                new RouteLeg(Port.PORT_SARIM, Port.CIVITAS_ILLA_FORTIS, 0, List.of(), List.of(trivialSail, charter));
        assertEquals(1, leg.nextStepIndex());
        assertEquals(Port.CIVITAS_ILLA_FORTIS, leg.nextCharterDestination());
    }
}
