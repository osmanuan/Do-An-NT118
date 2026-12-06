package com.doan.studyy.features.group;

import static org.junit.Assert.assertEquals;

import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.group.data.GroupState.Sort;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class GroupStateTest {

    private static GroupRemote g(long id, String name, long members) {
        return new Gson().fromJson("{\"id\":" + id + ",\"name\":\"" + name
                + "\",\"memberCount\":" + members + ",\"maxMembers\":10}", GroupRemote.class);
    }

    private final List<GroupRemote> all = Arrays.asList(
            g(1, "Toán", 5), g(2, "Java nâng cao", 9), g(3, "Anh văn", 2));

    @Test
    public void filtersByNameIgnoringCaseAndSpaces() {
        List<GroupRemote> r = GroupState.filter(all, "  JAVA ", Sort.AZ);
        assertEquals(1, r.size());
        assertEquals(2, r.get(0).getId());
    }

    @Test
    public void sortsByNameIdAndMembers() {
        assertEquals(3, GroupState.filter(all, null, Sort.AZ).get(0).getId());
        assertEquals(3, GroupState.filter(all, null, Sort.NEWEST).get(0).getId());
        assertEquals(1, GroupState.filter(all, null, Sort.OLDEST).get(0).getId());
        assertEquals(2, GroupState.filter(all, null, Sort.MOST).get(0).getId());
        assertEquals(3, GroupState.filter(all, null, Sort.LEAST).get(0).getId());
    }
}
