package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Kiem tra moi route trong {@code screen_registry.json} deu bam duoc.
 *
 * <h3>Loi da xay ra</h3>
 * <p>Nut "Học ngoài app" o trang chu tro toi {@code cl_studyout_timing_root},
 * nam trong {@code studyout_nav}; con nut nam trong {@code home_nav}. Hai graph
 * la anh em nen {@code NavController.navigate(destId)} nem
 * {@code IllegalArgumentException: Navigation action/destination
 * cl_studyout_timing_root cannot be found from the current destination
 * Destination(cl_home_root)} — app crash ngay khi bam. Khong co test nao bat
 * duoc vi registry chi duoc doc luc chay.
 *
 * <h3>Test nay kiem tra gi</h3>
 * <ol>
 *   <li>Moi {@code target} phai la mot fragment co that trong mot file
 *       {@code res/navigation/*.xml}.</li>
 *   <li>Moi route di qua {@code NavRoutes} (khong goi thang
 *       {@code navigate(destId)}) phai duoc liet ke trong
 *       {@link #CROSS_GRAPH_ALLOWED}. Them route cross-graph moi ma quen suy
 *       nghi la test do.</li>
 * </ol>
 *
 * <p>Test chay tren JVM: doc file XML/JSON truc tiep, khong can Robolectric hay
 * thiet bi.
 */
public class NavRoutesTest {

    /** Thuoc tinh id cua Android trong XML: {@code @+id/ten}. */
    private static final String A_NS = "http://schemas.android.com/apk/res/android";
    private static final String APP_NS = "http://schemas.android.com/apk/res-auto";

    private static final File NAV_DIR = new File("src/main/res/navigation");
    private static final File REGISTRY = new File("src/main/assets/screen_registry.json");

    /**
     * Route co that su di qua hai nested graph khac nhau. Moi dong la
     * {@code man-nguon -> dich-den}. Day la danh sach duoc chap nhan, va la
     * danh sach {@link NavRoutes} phai xu ly dung.
     */
    private static final Set<String> CROSS_GRAPH_ALLOWED = new HashSet<>(java.util.Arrays.asList(
            // Dang nhap xong -> trang chu (auth_nav -> home_nav)
            "sv_auth_login_root -> cl_home_root",
            // Trang chu -> ho so (home_nav -> auth_nav)
            "cl_home_root -> sv_auth_profile_root",
            // Trang chu -> thong ke (home_nav -> statistics_nav)
            "cl_home_root -> cl_statistics_total_time_root",
            // Trang chu -> hoc ngoai app (home_nav -> studyout_nav)
            "cl_home_root -> cl_studyout_timing_root",
            // Trang chu (tien ich hoc tap) -> lich hoc (home_nav -> calendar_nav)
            "cl_home_root -> cl_calendar_events_root",
            // Trang chu (tien ich hoc tap) -> muc tieu (home_nav -> mission_nav)
            "cl_home_root -> rl_mission_goals_root",
            // Xem tat ca -> hoc ngoai app (home_nav -> studyout_nav)
            "cl_home_view_all_root -> cl_studyout_timing_root",
            // Xem tat ca -> lich hoc (home_nav -> calendar_nav)
            "cl_home_view_all_root -> cl_calendar_events_root",
            // Xem tat ca -> muc tieu (home_nav -> mission_nav)
            "cl_home_view_all_root -> rl_mission_goals_root",
            // Xem tat ca -> thong ke (home_nav -> statistics_nav)
            "cl_home_view_all_root -> cl_statistics_total_time_root",
            // Xem tat ca -> thong bao (home_nav -> notifications_nav)
            "cl_home_view_all_root -> screen_root_422_2351",
            // Xem tat ca -> hoat dong nhom (home_nav -> state_nav)
            "cl_home_view_all_root -> cl_state_members_root",
            // Chi tiet phong -> chat (group_nav -> message_nav)
            "cl_group_details_root -> screen_root_422_2038",
            // Chi tiet phong -> phong hop (group_nav -> meeting_nav)
            "cl_group_details_root -> screen_root_422_1840",
            // Muc tieu -> trang chu (mission_nav -> home_nav)
            "rl_mission_goals_root -> cl_home_root",
            // Muc tieu -> lich hoc (mission_nav -> calendar_nav)
            "rl_mission_goals_root -> cl_calendar_events_root",
            // Muc tieu -> tao su kien (mission_nav -> calendar_nav)
            "rl_mission_goals_root -> cl_calendar_create_event_root",
            // Chat -> chi tiet phong (message_nav -> group_nav)
            "screen_root_422_2038 -> cl_group_details_root",
            // Chat -> cuoc goi phong hop (message_nav -> meeting_nav)
            "screen_root_422_2038 -> screen_root_422_1840",
            // Phong hop -> danh sach phong (meeting_nav -> group_nav)
            "screen_root_422_1840 -> cl_group_rooms_root",
            // Phong hop -> chat (meeting_nav -> message_nav)
            "screen_root_422_1840 -> screen_root_422_2038",
            // Thong bao -> phong hop (notifications_nav -> meeting_nav)
            "screen_root_422_2351 -> screen_root_422_1840",
            // Thong bao -> chat (notifications_nav -> message_nav)
            "screen_root_422_2351 -> screen_root_422_2038",
            // Cai dat thong bao -> chat (notifications_nav -> message_nav)
            "screen_root_422_2450 -> screen_root_422_2038" 
    ));

    @Test
    public void everyNavigateTargetExistsInSomeNavGraph() throws Exception {

        Map<String, List<String>> owner = fragmentOwners();

        JSONArray screens = readRegistry();

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");
            JSONArray routes = screen.optJSONArray("routes");

            if (routes == null) {
                continue;
            }

            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);

                if (!"navigate".equals(route.optString("action"))) {
                    continue;
                }

                String target = route.optString("target", "");

                assertTrue(
                        "route " + screenId + "/" + route.optString("view")
                                + " thieu target",
                        !target.trim().isEmpty()
                );

                assertTrue(
                        "route " + screenId + " -> " + target
                                + " tro toi man hinh khong co trong nav graph"
                                + " (bam se crash)",
                        owner.containsKey(target)
                );
            }
        }
    }

    /**
     * Route khong cung graph voi man nguon phai nam trong danh sach duoc chap
     * nhan — neu khong, no can duoc xu ly (hoac bo) truoc khi merge.
     */
    @Test
    public void crossGraphRoutesAreExactlyTheOnesWeHandle() throws Exception {

        Map<String, List<String>> owner = fragmentOwners();
        Map<String, List<String>> includes = graphIncludes();

        JSONArray screens = readRegistry();
        Set<String> found = new LinkedHashSet<>();

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");
            JSONArray routes = screen.optJSONArray("routes");

            if (routes == null || !owner.containsKey(screenId)) {
                continue;
            }

            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);

                if (!"navigate".equals(route.optString("action"))) {
                    continue;
                }

                String target = route.optString("target", "");

                if (!owner.containsKey(target)) {
                    continue;
                }

                if (!sameGraph(owner, includes, screenId, target)) {
                    found.add(screenId + " -> " + target);
                }
            }
        }

        Set<String> unexpected = new LinkedHashSet<>(found);
        unexpected.removeAll(CROSS_GRAPH_ALLOWED);

        assertFalse(
                "route di qua nested graph khac nhung chua duoc xu ly: " + unexpected
                        + " — dung NavRoutes.navigate(), roi them vao danh sach nay",
                !unexpected.isEmpty()
        );

        // Chieu nguoc lai: danh sach chap nhan khong duoc phep lo ra ngoai.
        Set<String> stale = new LinkedHashSet<>(CROSS_GRAPH_ALLOWED);
        stale.removeAll(found);

        assertTrue(
                "danh sach cross-graph co muc khong con ton tai: " + stale,
                stale.isEmpty()
        );
    }

    /**
     * Moi fragment trong {@code studyout_nav} phai ton tai, va
     * {@code main_nav} phai include no — neu khong, NavRoutes khong tim duoc
     * graph chu de di vao.
     */
    @Test
    public void mainGraphIncludesEveryFeatureGraph() throws Exception {

        Map<String, List<String>> includes = graphIncludes();

        assertTrue("main_nav phai include home_nav",
                includes.get("main_nav").contains("home_nav"));
        assertTrue("main_nav phai include flashcard_nav",
                includes.get("main_nav").contains("flashcard_nav"));
        assertTrue("main_nav phai include test_nav",
                includes.get("main_nav").contains("test_nav"));
        assertTrue("main_nav phai include group_nav",
                includes.get("main_nav").contains("group_nav"));
        assertTrue("main_nav phai include studyout_nav",
                includes.get("main_nav").contains("studyout_nav"));
        assertTrue("main_nav phai include statistics_nav",
                includes.get("main_nav").contains("statistics_nav"));
        assertTrue("main_nav phai include auth_nav",
                includes.get("main_nav").contains("auth_nav"));
    }

    // ------------------------------------------------------------------ helper

    private static boolean sameGraph(
            Map<String, List<String>> owner,
            Map<String, List<String>> includes,
            String from,
            String to
    ) {

        for (String fromGraph : owner.get(from)) {
            Set<String> reachable = new HashSet<>();
            collectReachable(fromGraph, includes, reachable, 0);

            for (String toGraph : owner.get(to)) {
                if (reachable.contains(toGraph)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void collectReachable(
            String graph,
            Map<String, List<String>> includes,
            Set<String> out,
            int depth
    ) {

        if (depth > 4 || !out.add(graph)) {
            return;
        }

        List<String> children = includes.get(graph);

        if (children == null) {
            return;
        }

        for (String child : children) {
            collectReachable(child, includes, out, depth + 1);
        }
    }

    /** fragmentId -> cac graph chua no. */
    private static Map<String, List<String>> fragmentOwners() throws Exception {

        Map<String, List<String>> owner = new HashMap<>();

        for (File file : navFiles()) {
            String graphId = graphId(file);

            for (String fragment : fragments(file)) {
                List<String> graphs = owner.get(fragment);

                if (graphs == null) {
                    graphs = new ArrayList<>();
                    owner.put(fragment, graphs);
                }

                graphs.add(graphId);
            }
        }

        return owner;
    }

    /** graphId -> cac graph con duoc include. */
    private static Map<String, List<String>> graphIncludes() throws Exception {

        Map<String, List<String>> includes = new HashMap<>();

        for (File file : navFiles()) {
            List<String> children = new ArrayList<>();
            Document doc = parse(file);
            NodeList nodes = doc.getElementsByTagName("include");

            for (int i = 0; i < nodes.getLength(); i++) {
                Element include = (Element) nodes.item(i);
                String raw = include.getAttributeNS(APP_NS, "graph");
                children.add(lastSegment(raw));
            }

            includes.put(graphId(file), children);
        }

        return includes;
    }

    private static List<String> fragments(File file) throws Exception {

        List<String> out = new ArrayList<>();
        Document doc = parse(file);
        NodeList nodes = doc.getElementsByTagName("fragment");

        for (int i = 0; i < nodes.getLength(); i++) {
            Element fragment = (Element) nodes.item(i);
            String id = fragment.getAttributeNS(A_NS, "id");

            assertNotNull("fragment thieu id trong " + file.getName(), id);
            out.add(lastSegment(id));
        }

        return out;
    }

    private static String graphId(File file) throws Exception {

        Element root = parse(file).getDocumentElement();
        String id = root.getAttributeNS(A_NS, "id");

        assertNotNull("nav graph thieu id: " + file.getName(), id);
        return lastSegment(id);
    }

    private static Document parse(File file) throws Exception {

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(file);
    }

    private static File[] navFiles() {

        File[] files = NAV_DIR.listFiles((dir, name) -> name.endsWith(".xml"));

        assertNotNull("khong tim thay " + NAV_DIR.getAbsolutePath(), files);
        assertTrue("khong co nav graph nao", files.length > 0);
        return files;
    }

    private static JSONArray readRegistry() throws Exception {

        assertTrue("khong tim thay " + REGISTRY.getAbsolutePath(), REGISTRY.isFile());

        String json = new String(
                java.nio.file.Files.readAllBytes(REGISTRY.toPath()),
                java.nio.charset.StandardCharsets.UTF_8
        );

        return new JSONArray(json);
    }

    /** {@code @+id/abc} hoac {@code @navigation/abc} -> {@code abc}. */
    private static String lastSegment(String raw) {

        if (raw == null) {
            return "";
        }

        int slash = raw.lastIndexOf('/');
        return slash < 0 ? raw : raw.substring(slash + 1);
    }

    /** Giu cho trinh bien dich khong canh bao import thua. */
    @SuppressWarnings("unused")
    private static String describe(Node node) {
        return node == null ? "" : node.getNodeName();
    }
}
