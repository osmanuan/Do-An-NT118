package com.doan.studyy.features.room;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.room.data.MeetingStagePlanner;
import com.doan.studyy.features.room.data.MeetingStagePlanner.Member;
import com.doan.studyy.features.room.data.MeetingStagePlanner.Mode;
import com.doan.studyy.features.room.data.MeetingStagePlanner.Plan;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MeetingStagePlannerTest {

    private static Member me() {
        return new Member("me", true, false);
    }

    private static Member p(String id) {
        return new Member(id, false, false);
    }

    private static Member sharer(String id) {
        return new Member(id, false, true);
    }

    private static List<Member> people(int remotes) {
        List<Member> list = new ArrayList<>();
        list.add(me());
        for (int i = 1; i <= remotes; i++) {
            list.add(p("u" + i));
        }
        return list;
    }

    @Test
    public void aloneIsSingleGridTile() {
        Plan plan = MeetingStagePlanner.plan(people(0), null, null);
        assertEquals(Mode.GRID, plan.mode);
        assertEquals(Arrays.asList("me"), plan.grid);
        assertEquals(0, plan.gridOverflow);
        assertNull(plan.mainId);
    }

    @Test
    public void oneRemoteIsFullScreenCallWithSelfPip() {
        Plan plan = MeetingStagePlanner.plan(people(1), null, null);
        assertEquals(Mode.CALL, plan.mode);
        assertEquals("u1", plan.mainId);
        assertEquals("me", plan.pipId);
        assertTrue(plan.strip.isEmpty());
        assertFalse(plan.mainShowsScreen);
    }

    @Test
    public void severalPeopleAreGrid() {
        Plan plan = MeetingStagePlanner.plan(people(3), null, null);
        assertEquals(Mode.GRID, plan.mode);
        assertEquals(Arrays.asList("me", "u1", "u2", "u3"), plan.grid);
        assertEquals(0, plan.gridOverflow);
        assertNull(plan.pipId);
    }

    @Test
    public void gridOverflowTakesLastSlot() {
        Plan plan = MeetingStagePlanner.plan(people(9), null, null); // 10 người
        assertEquals(MeetingStagePlanner.MAX_GRID - 1, plan.grid.size());
        assertEquals(10 - (MeetingStagePlanner.MAX_GRID - 1), plan.gridOverflow);
    }

    @Test
    public void exactlyMaxGridHasNoOverflow() {
        Plan plan = MeetingStagePlanner.plan(people(MeetingStagePlanner.MAX_GRID - 1), null, null);
        assertEquals(MeetingStagePlanner.MAX_GRID, plan.grid.size());
        assertEquals(0, plan.gridOverflow);
    }

    @Test
    public void gridColumns() {
        assertEquals(1, MeetingStagePlanner.gridColumns(1));
        assertEquals(1, MeetingStagePlanner.gridColumns(2));
        assertEquals(2, MeetingStagePlanner.gridColumns(3));
        assertEquals(2, MeetingStagePlanner.gridColumns(6));
    }

    @Test
    public void pinnedPersonBecomesMainAndOthersGoToStrip() {
        Plan plan = MeetingStagePlanner.plan(people(3), "u2", null);
        assertEquals(Mode.FOCUS, plan.mode);
        assertEquals("u2", plan.mainId);
        assertEquals(Arrays.asList("me", "u1", "u3"), plan.strip);
        assertEquals(0, plan.stripOverflow);
        assertTrue(plan.grid.isEmpty());
    }

    @Test
    public void stripOverflowShowsOthersCount() {
        Plan plan = MeetingStagePlanner.plan(people(9), "u2", null); // 10 người, 9 ở dải
        assertEquals(MeetingStagePlanner.MAX_STRIP - 1, plan.strip.size());
        assertEquals(9 - (MeetingStagePlanner.MAX_STRIP - 1), plan.stripOverflow);
    }

    @Test
    public void pinningSelfIsAllowed() {
        Plan plan = MeetingStagePlanner.plan(people(2), "me", null);
        assertEquals(Mode.FOCUS, plan.mode);
        assertEquals("me", plan.mainId);
        assertEquals(Arrays.asList("u1", "u2"), plan.strip);
    }

    @Test
    public void unknownPinIsIgnored() {
        Plan plan = MeetingStagePlanner.plan(people(3), "ghost", null);
        assertEquals(Mode.GRID, plan.mode);
    }

    @Test
    public void remoteSharerIsPresentedFullScreen() {
        List<Member> list = Arrays.asList(me(), p("u1"), sharer("u2"));
        Plan plan = MeetingStagePlanner.plan(list, null, null);
        assertEquals(Mode.PRESENT, plan.mode);
        assertEquals("u2#screen", plan.mainId);
        assertEquals("u2", plan.presenterId);
        assertTrue(plan.mainShowsScreen);
        // Người chia sẻ vẫn có ô riêng (camera/avatar) trong dải ô nhỏ.
        assertEquals(Arrays.asList("me", "u1", "u2"), plan.strip);
    }

    @Test
    public void presentationWithOnlyTwoPeopleStillPresents() {
        List<Member> list = Arrays.asList(me(), sharer("u1"));
        Plan plan = MeetingStagePlanner.plan(list, null, null);
        assertEquals(Mode.PRESENT, plan.mode);
        assertTrue(plan.mainShowsScreen);
        assertEquals(Arrays.asList("me", "u1"), plan.strip);
        assertNull(plan.pipId);
    }

    @Test
    public void screenTileIdHelpers() {
        assertEquals("u2#screen", MeetingStagePlanner.screenId("u2"));
        assertTrue(MeetingStagePlanner.isScreen("u2#screen"));
        assertFalse(MeetingStagePlanner.isScreen("u2"));
        assertEquals("u2", MeetingStagePlanner.personOf("u2#screen"));
        assertEquals("u2", MeetingStagePlanner.personOf("u2"));
    }

    @Test
    public void dismissedShareStaysAsOwnGridTile() {
        List<Member> list = Arrays.asList(me(), p("u1"), sharer("u2"));
        Plan plan = MeetingStagePlanner.plan(list, null, "u2");
        assertEquals(Mode.GRID, plan.mode);
        assertEquals(Arrays.asList("me", "u1", "u2", "u2#screen"), plan.grid);
    }

    @Test
    public void pinningScreenTileFocusesTheScreen() {
        List<Member> list = Arrays.asList(me(), p("u1"), sharer("u2"));
        Plan plan = MeetingStagePlanner.plan(list, "u2#screen", "u2");
        assertEquals(Mode.FOCUS, plan.mode);
        assertEquals("u2#screen", plan.mainId);
        assertTrue(plan.mainShowsScreen);
        assertEquals(Arrays.asList("me", "u1", "u2"), plan.strip);
    }

    @Test
    public void pinnedScreenDropsWhenShareStops() {
        List<Member> sharing = Arrays.asList(me(), sharer("u2"));
        List<Member> stopped = Arrays.asList(me(), p("u2"));
        assertEquals("u2#screen", MeetingStagePlanner.resolvePinned(sharing, "u2#screen"));
        assertNull(MeetingStagePlanner.resolvePinned(stopped, "u2#screen"));
    }

    @Test
    public void ownShareHasNoTileEvenWhenPinned() {
        List<Member> list = Arrays.asList(new Member("me", true, true), p("u1"), p("u2"));
        assertNull(MeetingStagePlanner.resolvePinned(list, "me#screen"));
    }

    @Test
    public void ownScreenShareIsNeverPresentedBackToMe() {
        List<Member> list = Arrays.asList(new Member("me", true, true), p("u1"), p("u2"));
        Plan plan = MeetingStagePlanner.plan(list, null, null);
        assertEquals(Mode.GRID, plan.mode);
        assertNull(plan.presenterId);
    }

    @Test
    public void dismissedShareFallsBackToNormalLayout() {
        List<Member> list = Arrays.asList(me(), p("u1"), sharer("u2"));
        Plan plan = MeetingStagePlanner.plan(list, null, "u2");
        assertEquals(Mode.GRID, plan.mode);
        assertNull(plan.presenterId);
        assertFalse(plan.mainShowsScreen);
    }

    @Test
    public void pinOverridesPresenterButScreenShowsOnlyForSharer() {
        List<Member> list = Arrays.asList(me(), p("u1"), sharer("u2"));
        Plan onOther = MeetingStagePlanner.plan(list, "u1", null);
        assertEquals(Mode.FOCUS, onOther.mode);
        assertEquals("u1", onOther.mainId);
        assertFalse(onOther.mainShowsScreen);
        assertEquals("u2", onOther.presenterId);

        Plan onScreen = MeetingStagePlanner.plan(list, "u2#screen", null);
        assertEquals("u2#screen", onScreen.mainId);
        assertTrue(onScreen.mainShowsScreen);

        Plan onSharerCamera = MeetingStagePlanner.plan(list, "u2", null);
        assertEquals("u2", onSharerCamera.mainId);
        assertFalse(onSharerCamera.mainShowsScreen);
    }

    @Test
    public void pinnedSharerWithDismissedShowsCamera() {
        List<Member> list = Arrays.asList(me(), p("u1"), sharer("u2"));
        Plan plan = MeetingStagePlanner.plan(list, "u2", "u2");
        assertEquals("u2", plan.mainId);
        assertFalse(plan.mainShowsScreen);
    }

    @Test
    public void resolveDismissedKeepsOnlyWhileStillSharing() {
        List<Member> sharing = Arrays.asList(me(), sharer("u2"));
        List<Member> stopped = Arrays.asList(me(), p("u2"));
        List<Member> left = Arrays.asList(me());
        assertEquals("u2", MeetingStagePlanner.resolveDismissed(sharing, "u2"));
        assertNull(MeetingStagePlanner.resolveDismissed(stopped, "u2"));
        assertNull(MeetingStagePlanner.resolveDismissed(left, "u2"));
        assertNull(MeetingStagePlanner.resolveDismissed(sharing, null));
    }

    @Test
    public void resolvePinnedDropsPeopleWhoLeft() {
        List<Member> list = people(2);
        assertEquals("u1", MeetingStagePlanner.resolvePinned(list, "u1"));
        assertNull(MeetingStagePlanner.resolvePinned(list, "u9"));
        assertNull(MeetingStagePlanner.resolvePinned(list, null));
    }

    @Test
    public void emptyRoomHasNothingToShow() {
        Plan plan = MeetingStagePlanner.plan(new ArrayList<>(), null, null);
        assertEquals(Mode.GRID, plan.mode);
        assertTrue(plan.grid.isEmpty());
    }

    @Test
    public void overlaysCanOnlyHideOnFullScreenModes() {
        assertFalse(MeetingStagePlanner.canHideOverlays(Mode.GRID));
        assertTrue(MeetingStagePlanner.canHideOverlays(Mode.FOCUS));
        assertTrue(MeetingStagePlanner.canHideOverlays(Mode.PRESENT));
        assertTrue(MeetingStagePlanner.canHideOverlays(Mode.CALL));
    }
}
